#!/usr/bin/env python3
"""Merge content/ sources into app/src/main/assets and validate them.

Usage:
  python3 scripts/build_content.py          # build + validate
  python3 scripts/build_content.py --check  # validate only, fail if assets are stale
"""
import json
import os
import sys

ROOT = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
CONTENT = os.path.join(ROOT, "content")
ASSETS = os.path.join(ROOT, "app", "src", "main", "assets")


def load(path):
    with open(path, encoding="utf-8") as f:
        return json.load(f)


def build():
    theory_dir = os.path.join(CONTENT, "theory")
    categories = [load(os.path.join(theory_dir, n)) for n in sorted(os.listdir(theory_dir)) if n.endswith(".json")]
    questions = []
    for c in categories:
        qpath = os.path.join(CONTENT, "questions", c["id"] + ".json")
        if not os.path.exists(qpath):
            continue
        for i, q in enumerate(load(qpath), start=1):
            item = {"id": q.get("id", f"{c['id']}-{i}"), "cat": c["id"], **{k: q[k] for k in ("q", "options", "answer", "expl")}}
            if "ver" in q:
                item["ver"] = q["ver"]
            questions.append(item)
    labs = load(os.path.join(CONTENT, "labs.json"))
    return {"theory.json": {"categories": categories}, "questions.json": {"questions": questions}, "labs.json": labs}


class PromptSim:
    """Python mirror of PromptSim.kt, used to check lab prompts are consistent."""

    def __init__(self, prompt):
        self.reset(prompt)

    def reset(self, p):
        p = p.strip()
        if "(" in p:
            self.host, self.mode = p[: p.index("(")], p[p.index("(") + 1 : p.index(")")]
        elif p.endswith("$"):
            self.host, self.mode = p[:-1], "shell"
        elif p.endswith(">"):
            self.host, self.mode = p[:-1], "user"
        else:
            self.host, self.mode = p.rstrip("#"), "priv"

    @property
    def prompt(self):
        return {"user": f"{self.host}>", "priv": f"{self.host}#", "shell": f"{self.host}$"}.get(self.mode, f"{self.host}({self.mode})#")

    def apply(self, c):
        c = c.strip()
        lc = c.lower()
        in_cfg = self.mode.startswith("config") or self.mode == "dhcp-config"
        if self.mode == "shell": pass
        elif lc == "enable": self.mode = "priv"
        elif lc == "disable": self.mode = "user"
        elif lc == "configure terminal": self.mode = "config"
        elif lc == "end": self.mode = "priv"
        elif lc == "exit":
            if self.mode == "config": self.mode = "priv"
            elif in_cfg: self.mode = "config"
        elif not in_cfg: pass
        elif lc.startswith("hostname "): self.host = c.split(" ", 1)[1].strip()
        elif lc.startswith("interface range "): self.mode = "config-if-range"
        elif lc.startswith("interface "): self.mode = "config-subif" if "." in lc else "config-if"
        elif lc.startswith("router "): self.mode = "config-router"
        elif lc.startswith("ipv6 router "): self.mode = "config-rtr"
        elif lc.startswith("ipv6 nd raguard policy "): self.mode = "config-nd-raguard"
        elif lc.startswith("line "): self.mode = "config-line"
        elif lc.startswith("vlan ") and self.mode == "config": self.mode = "config-vlan"
        elif lc.startswith("ip access-list standard "): self.mode = "config-std-nacl"
        elif lc.startswith("ip access-list extended "): self.mode = "config-ext-nacl"
        elif lc.startswith("ip dhcp pool "): self.mode = "dhcp-config"
        elif lc.startswith("ipv6 access-list "): self.mode = "config-ipv6-acl"


def validate(files):
    errors = []
    cats = files["theory.json"]["categories"]
    cat_ids = [c["id"] for c in cats]
    for key in ("weight", "weight2"):
        if sum(c.get(key, 0) for c in cats) != 100:
            errors.append(f"category {key} values do not sum to 100")
    vers = (None, "v1", "v2")
    for c in cats:
        for key in ("id", "title", "icon", "weight", "description", "topics"):
            if key not in c: errors.append(f"category {c.get('id')} missing {key}")
        tids = [t["id"] for t in c["topics"]]
        if len(set(tids)) != len(tids): errors.append(f"duplicate topic ids in {c['id']}")
        for t in c["topics"]:
            if t.get("ver") not in vers: errors.append(f"topic {c['id']}/{t['id']}: bad ver")
            if not t["cards"]: errors.append(f"topic {c['id']}/{t['id']} has no cards")
            for card in t["cards"]:
                if not card.get("title") or not (card.get("points") or card.get("code")):
                    errors.append(f"empty card in {c['id']}/{t['id']}")
    qs = files["questions.json"]["questions"]
    if len({q["id"] for q in qs}) != len(qs): errors.append("duplicate question ids")
    for q in qs:
        n = len(q["options"])
        if q["cat"] not in cat_ids: errors.append(f"{q['id']}: unknown category")
        if q.get("ver") not in vers: errors.append(f"{q['id']}: bad ver")
        if n < 2 or len(set(q["options"])) != n: errors.append(f"{q['id']}: bad options")
        if not q["answer"] or any(a < 0 or a >= n for a in q["answer"]) or len(set(q["answer"])) != len(q["answer"]):
            errors.append(f"{q['id']}: bad answer indexes")
        if len(q["answer"]) > 1 and "Επίλεξε" not in q["q"]:
            errors.append(f"{q['id']}: multi-answer question should say how many to pick")
    labs = files["labs.json"]["labs"]
    if len({l["id"] for l in labs}) != len(labs): errors.append("duplicate lab ids")
    for lab in labs:
        if lab["cat"] not in cat_ids: errors.append(f"lab {lab['id']}: unknown category")
        if lab.get("ver") not in vers: errors.append(f"lab {lab['id']}: bad ver")
        sim = PromptSim(lab["steps"][0]["prompt"])
        for i, step in enumerate(lab["steps"], start=1):
            if not step["commands"]: errors.append(f"lab {lab['id']} step {i}: no commands")
            if "output" in step and not (isinstance(step["output"], str) and step["output"].strip()):
                errors.append(f"lab {lab['id']} step {i}: empty output")
            expected = step["prompt"]
            if expected != sim.prompt and PromptSim(expected).host == sim.host:
                errors.append(f"lab {lab['id']} step {i}: prompt {expected!r} but simulator is at {sim.prompt!r}")
            sim.reset(expected)
            for cmd in step["commands"]:
                sim.apply(cmd)
    return errors


def main():
    files = build()
    errors = validate(files)
    if errors:
        print("Content errors:\n  " + "\n  ".join(errors))
        sys.exit(1)
    check = "--check" in sys.argv
    os.makedirs(ASSETS, exist_ok=True)
    stale = []
    for name, data in files.items():
        text = json.dumps(data, ensure_ascii=False, indent=1) + "\n"
        path = os.path.join(ASSETS, name)
        if check:
            current = open(path, encoding="utf-8").read() if os.path.exists(path) else None
            if current != text: stale.append(name)
        else:
            with open(path, "w", encoding="utf-8") as f: f.write(text)
    if stale:
        print("Assets are stale, run scripts/build_content.py: " + ", ".join(stale))
        sys.exit(1)
    cats = files["theory.json"]["categories"]
    print(f"OK: {len(cats)} categories, {sum(len(c['topics']) for c in cats)} topics, "
          f"{sum(len(t['cards']) for c in cats for t in c['topics'])} cards, "
          f"{len(files['questions.json']['questions'])} questions, {len(files['labs.json']['labs'])} labs")


if __name__ == "__main__":
    main()
