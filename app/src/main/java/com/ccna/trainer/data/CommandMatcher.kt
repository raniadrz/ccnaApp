package com.ccna.trainer.data

/**
 * Compares a command typed by the user with the expected IOS command,
 * accepting IOS-style abbreviations, e.g. "conf t" == "configure terminal",
 * "int g0/1" == "interface GigabitEthernet0/1", "sh ip int br" == "show ip interface brief".
 */
object CommandMatcher {

    fun matches(input: String, expected: String): Boolean {
        val a = tokens(input)
        val b = tokens(expected)
        if (a.size != b.size) return false
        return a.zip(b).all { (u, e) -> tokenMatches(u, e) }
    }

    private fun tokens(s: String) = s.trim().lowercase().split(Regex("\\s+")).filter { it.isNotEmpty() }

    private fun tokenMatches(user: String, expected: String): Boolean {
        if (user == expected) return true
        // Split alphabetic prefix from the rest (e.g. "gigabitethernet" + "0/1").
        val (ua, ur) = split(user)
        val (ea, er) = split(expected)
        if (ua.isEmpty() || ur != er) return false
        return ea.startsWith(ua)
    }

    private fun split(t: String): Pair<String, String> {
        val idx = t.indexOfFirst { !it.isLetter() && it != '-' }
        return if (idx < 0) t to "" else t.substring(0, idx) to t.substring(idx)
    }
}
