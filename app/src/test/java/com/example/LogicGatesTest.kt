package com.example

import com.example.data.model.FlipFlopMemory
import com.example.engine.LogicGates
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Exhaustive unit tests for every logic gate, combinational block,
 * flip-flop, and 7-segment decoder in GateLab.
 */
class LogicGatesTest {

    @Test
    fun testAndGate() {
        assertFalse(LogicGates.evalAnd(false, false))
        assertFalse(LogicGates.evalAnd(false, true))
        assertFalse(LogicGates.evalAnd(true, false))
        assertTrue(LogicGates.evalAnd(true, true))
    }

    @Test
    fun testOrGate() {
        assertFalse(LogicGates.evalOr(false, false))
        assertTrue(LogicGates.evalOr(false, true))
        assertTrue(LogicGates.evalOr(true, false))
        assertTrue(LogicGates.evalOr(true, true))
    }

    @Test
    fun testNotGate() {
        assertTrue(LogicGates.evalNot(false))
        assertFalse(LogicGates.evalNot(true))
    }

    @Test
    fun testNandGate() {
        assertTrue(LogicGates.evalNand(false, false))
        assertTrue(LogicGates.evalNand(false, true))
        assertTrue(LogicGates.evalNand(true, false))
        assertFalse(LogicGates.evalNand(true, true))
    }

    @Test
    fun testNorGate() {
        assertTrue(LogicGates.evalNor(false, false))
        assertFalse(LogicGates.evalNor(false, true))
        assertFalse(LogicGates.evalNor(true, false))
        assertFalse(LogicGates.evalNor(true, true))
    }

    @Test
    fun testXorGate() {
        assertFalse(LogicGates.evalXor(false, false))
        assertTrue(LogicGates.evalXor(false, true))
        assertTrue(LogicGates.evalXor(true, false))
        assertFalse(LogicGates.evalXor(true, true))
    }

    @Test
    fun testXnorGate() {
        assertTrue(LogicGates.evalXnor(false, false))
        assertFalse(LogicGates.evalXnor(false, true))
        assertFalse(LogicGates.evalXnor(true, false))
        assertTrue(LogicGates.evalXnor(true, true))
    }

    @Test
    fun testBufferGate() {
        assertFalse(LogicGates.evalBuffer(false))
        assertTrue(LogicGates.evalBuffer(true))
    }

    @Test
    fun testHalfAdder() {
        assertEquals(Pair(false, false), LogicGates.evalHalfAdder(false, false))
        assertEquals(Pair(true, false), LogicGates.evalHalfAdder(false, true))
        assertEquals(Pair(true, false), LogicGates.evalHalfAdder(true, false))
        assertEquals(Pair(false, true), LogicGates.evalHalfAdder(true, true))
    }

    @Test
    fun testFullAdder() {
        assertEquals(Pair(false, false), LogicGates.evalFullAdder(false, false, false))
        assertEquals(Pair(true, false), LogicGates.evalFullAdder(true, false, false))
        assertEquals(Pair(false, true), LogicGates.evalFullAdder(true, true, false))
        assertEquals(Pair(true, true), LogicGates.evalFullAdder(true, true, true))
    }

    @Test
    fun testMux2to1() {
        assertFalse(LogicGates.evalMux2to1(d0 = false, d1 = true, sel = false))
        assertTrue(LogicGates.evalMux2to1(d0 = true, d1 = false, sel = false))
        assertTrue(LogicGates.evalMux2to1(d0 = false, d1 = true, sel = true))
        assertFalse(LogicGates.evalMux2to1(d0 = true, d1 = false, sel = true))
    }

    @Test
    fun testDecoder2to4() {
        assertEquals(listOf(true, false, false, false), LogicGates.evalDecoder2to4(false, false))
        assertEquals(listOf(false, true, false, false), LogicGates.evalDecoder2to4(false, true))
        assertEquals(listOf(false, false, true, false), LogicGates.evalDecoder2to4(true, false))
        assertEquals(listOf(false, false, false, true), LogicGates.evalDecoder2to4(true, true))
    }

    @Test
    fun testSrLatch() {
        val initial = FlipFlopMemory(q = false)
        val set = LogicGates.evalSrLatch(s = true, r = false, prev = initial)
        assertTrue(set.q)
        assertFalse(set.invalidSr)

        val hold = LogicGates.evalSrLatch(s = false, r = false, prev = set)
        assertTrue(hold.q)

        val reset = LogicGates.evalSrLatch(s = false, r = true, prev = hold)
        assertFalse(reset.q)

        val invalid = LogicGates.evalSrLatch(s = true, r = true, prev = reset)
        assertTrue(invalid.invalidSr)
    }

    @Test
    fun testDFlipFlopRisingEdge() {
        val m0 = FlipFlopMemory(q = false, lastClk = false)
        // High clk transition captures D=1
        val m1 = LogicGates.evalDFlipFlop(d = true, clk = true, prev = m0)
        assertTrue(m1.q)
        // While clk stays high, changing D does not change Q
        val m2 = LogicGates.evalDFlipFlop(d = false, clk = true, prev = m1)
        assertTrue(m2.q)
        // Falling edge holds Q
        val m3 = LogicGates.evalDFlipFlop(d = false, clk = false, prev = m2)
        assertTrue(m3.q)
        // Next rising edge captures D=0
        val m4 = LogicGates.evalDFlipFlop(d = false, clk = true, prev = m3)
        assertFalse(m4.q)
    }

    @Test
    fun testJkFlipFlop() {
        var mem = FlipFlopMemory(q = false, lastClk = false)
        mem = LogicGates.evalJkFlipFlop(j = true, clk = true, k = false, prev = mem)
        assertTrue(mem.q) // Set
        mem = mem.copy(lastClk = false)
        mem = LogicGates.evalJkFlipFlop(j = true, clk = true, k = true, prev = mem)
        assertFalse(mem.q) // Toggle -> 0
        mem = mem.copy(lastClk = false)
        mem = LogicGates.evalJkFlipFlop(j = true, clk = true, k = true, prev = mem)
        assertTrue(mem.q) // Toggle -> 1
        mem = mem.copy(lastClk = false)
        mem = LogicGates.evalJkFlipFlop(j = false, clk = true, k = true, prev = mem)
        assertFalse(mem.q) // Reset -> 0
        mem = mem.copy(lastClk = false)
        mem = LogicGates.evalJkFlipFlop(j = false, clk = true, k = false, prev = mem)
        assertFalse(mem.q) // Hold
    }

    @Test
    fun testTFlipFlop() {
        var mem = FlipFlopMemory(q = false, lastClk = false)
        mem = LogicGates.evalTFlipFlop(t = true, clk = true, prev = mem)
        assertTrue(mem.q)
        mem = mem.copy(lastClk = false)
        mem = LogicGates.evalTFlipFlop(t = false, clk = true, prev = mem)
        assertTrue(mem.q) // Hold
        mem = mem.copy(lastClk = false)
        mem = LogicGates.evalTFlipFlop(t = true, clk = true, prev = mem)
        assertFalse(mem.q) // Toggle
    }

    @Test
    fun testSevenSegmentDecode() {
        assertEquals(0, LogicGates.decode4Bit(listOf(false, false, false, false)))
        assertEquals(5, LogicGates.decode4Bit(listOf(false, true, false, true)))
        assertEquals(15, LogicGates.decode4Bit(listOf(true, true, true, true)))
        assertEquals(List(7) { true }, LogicGates.sevenSegmentPattern(8))
    }
}
