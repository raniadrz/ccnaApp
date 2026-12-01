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
}
