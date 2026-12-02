package com.ccna.trainer.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class CliTest {
    @Test
    fun acceptsAbbreviations() {
        assertTrue(CommandMatcher.matches("conf t", "configure terminal"))
        assertTrue(CommandMatcher.matches("int g0/1", "interface GigabitEthernet0/1"))
        assertTrue(CommandMatcher.matches("sh ip int br", "show ip interface brief"))
        assertTrue(CommandMatcher.matches("int g0/0.10", "interface GigabitEthernet0/0.10"))
        assertTrue(CommandMatcher.matches("  NO   SHUT ", "no shutdown"))
        assertTrue(CommandMatcher.matches("int range g0/1 - 4", "interface range GigabitEthernet0/1 - 4"))
        assertTrue(CommandMatcher.matches("ip add 10.0.0.1 255.255.255.0", "ip address 10.0.0.1 255.255.255.0"))
    }

    @Test
    fun rejectsWrongCommands() {
        assertFalse(CommandMatcher.matches("int g0/2", "interface GigabitEthernet0/1"))
        assertFalse(CommandMatcher.matches("ip add 10.0.0.2 255.255.255.0", "ip address 10.0.0.1 255.255.255.0"))
        assertFalse(CommandMatcher.matches("ip route", "ipv6 route"))
        assertFalse(CommandMatcher.matches("show", "show ip route"))
        assertFalse(CommandMatcher.matches("", "enable"))
    }

    @Test
    fun promptFollowsModes() {
        val sim = PromptSim("Router>")
        sim.apply("enable"); assertEquals("Router#", sim.prompt)
        sim.apply("configure terminal"); assertEquals("Router(config)#", sim.prompt)
        sim.apply("hostname R1"); assertEquals("R1(config)#", sim.prompt)
        sim.apply("interface GigabitEthernet0/0.10"); assertEquals("R1(config-subif)#", sim.prompt)
        sim.apply("exit"); assertEquals("R1(config)#", sim.prompt)
        sim.apply("router ospf 1"); assertEquals("R1(config-router)#", sim.prompt)
        sim.apply("end"); assertEquals("R1#", sim.prompt)
        sim.reset("SW1(config-if-range)#"); assertEquals("SW1(config-if-range)#", sim.prompt)
    }

    @Test
    fun shellAndOspfv3Prompts() {
        val sh = PromptSim("netops@ansible$")
        assertEquals("netops@ansible$", sh.prompt)
        sh.apply("configure terminal"); assertEquals("netops@ansible$", sh.prompt)
        val sim = PromptSim("R1(config)#")
        sim.apply("ipv6 router ospf 1"); assertEquals("R1(config-rtr)#", sim.prompt)
        sim.apply("exit"); assertEquals("R1(config)#", sim.prompt)
        sim.apply("ipv6 nd raguard policy HOSTS"); assertEquals("R1(config-nd-raguard)#", sim.prompt)
    }

    @Test
    fun defaultExamVersionFollowsDate() {
        fun cal(y: Int, m: Int, d: Int) = java.util.Calendar.getInstance().apply { set(y, m - 1, d) }
        assertEquals(ExamVersion.V1, ProgressStore.defaultExamVersion(cal(2027, 2, 2)))
        assertEquals(ExamVersion.V2, ProgressStore.defaultExamVersion(cal(2027, 2, 3)))
    }

    @Test
    fun versionFilteringUsesWeightsAndTags() {
        val dir = listOf(java.io.File("src/main/assets"), java.io.File("app/src/main/assets")).first { it.exists() }
        val all = ContentRepository(
            java.io.File(dir, "theory.json").readText(),
            java.io.File(dir, "questions.json").readText(),
            java.io.File(dir, "labs.json").readText(),
        )
        for (v in ExamVersion.entries) {
            val r = all.filtered(v)
            assertEquals(100, r.categories.sumOf { it.weight })
            val other = ExamVersion.entries.first { it != v }.tag
            assertFalse(r.questions.any { it.ver == other })
            assertFalse(r.labs.any { it.ver == other })
            assertFalse(r.categories.any { c -> c.topics.any { it.ver == other } })
        }
        val v2 = all.filtered(ExamVersion.V2)
        assertEquals(5, v2.categories.size)
        val domainIds = v2.categories.map { it.id }.toSet()
        assertTrue(v2.questions.all { it.categoryId in domainIds })
        assertTrue(v2.labs.all { it.categoryId in domainIds })
        assertTrue(v2.categories.all { c -> c.topics.all { t -> t.cards.isNotEmpty() && t.cards.none { it.ver == "v1" } } })
        assertTrue(v2.labs.any { it.id == "ospfv3" })
        assertEquals(6, all.filtered(ExamVersion.V1).categories.size)
        assertFalse(all.filtered(ExamVersion.V1).labs.any { it.id == "ospfv3" })
    }
}
