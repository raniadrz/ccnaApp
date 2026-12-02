package com.ccna.trainer.data

/** Tracks the IOS CLI mode so the lab terminal shows a realistic prompt. */
class PromptSim(initialPrompt: String) {
    var host: String = "Router"
        private set
    /** "user", "priv", "config", a sub-mode such as "config-if", or "shell" for a Linux prompt. */
    var mode: String = "priv"
        private set

    init { reset(initialPrompt) }

    fun reset(prompt: String) {
        val p = prompt.trim()
        val paren = p.indexOf('(')
        when {
            paren > 0 -> { host = p.substring(0, paren); mode = p.substring(paren + 1, p.indexOf(')').coerceAtLeast(paren + 1)) }
            p.endsWith("$") -> { host = p.dropLast(1); mode = "shell" }
            p.endsWith(">") -> { host = p.dropLast(1); mode = "user" }
            p.endsWith("#") -> { host = p.dropLast(1); mode = "priv" }
            else -> { host = p; mode = "priv" }
        }
    }

    val prompt: String
        get() = when (mode) {
            "user" -> "$host>"
            "priv" -> "$host#"
            "shell" -> "$host$"
            else -> "$host($mode)#"
        }

    /** Applies the (canonical, full-length) command that was just accepted. */
    fun apply(command: String) {
        val c = command.trim()
        val lc = c.lowercase()
        val inConfig = mode.startsWith("config") || mode == "dhcp-config"
        when {
            mode == "shell" -> Unit
            lc == "enable" -> mode = "priv"
            lc == "disable" -> mode = "user"
            lc == "configure terminal" -> mode = "config"
            lc == "end" -> mode = "priv"
            lc == "exit" -> mode = when {
                mode == "config" -> "priv"
                inConfig -> "config"
                else -> mode
            }
            !inConfig -> Unit
            lc.startsWith("hostname ") -> host = c.substringAfter(' ').trim()
            lc.startsWith("interface range ") -> mode = "config-if-range"
            lc.startsWith("interface ") -> mode = if (lc.contains('.')) "config-subif" else "config-if"
            lc.startsWith("router ") -> mode = "config-router"
            lc.startsWith("ipv6 router ") -> mode = "config-rtr"
            lc.startsWith("ipv6 nd raguard policy ") -> mode = "config-nd-raguard"
            lc.startsWith("line ") -> mode = "config-line"
            lc.startsWith("vlan ") && mode == "config" -> mode = "config-vlan"
            lc.startsWith("ip access-list standard ") -> mode = "config-std-nacl"
            lc.startsWith("ip access-list extended ") -> mode = "config-ext-nacl"
            lc.startsWith("ip dhcp pool ") -> mode = "dhcp-config"
            lc.startsWith("ipv6 access-list ") -> mode = "config-ipv6-acl"
        }
    }
}
