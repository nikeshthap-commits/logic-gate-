package com.example.engine

import com.example.data.model.ComponentType
import com.example.data.model.FlipFlopMemory

/**
 * Pure combinational & sequential truth functions for every GateLab component.
 * Completely independent from Android/UI.
 */
object LogicGates {

    fun evalAnd(a: Boolean, b: Boolean): Boolean = a && b
    fun evalOr(a: Boolean, b: Boolean): Boolean = a || b
    fun evalNot(a: Boolean): Boolean = !a
    fun evalNand(a: Boolean, b: Boolean): Boolean = !(a && b)
    fun evalNor(a: Boolean, b: Boolean): Boolean = !(a || b)
    fun evalXor(a: Boolean, b: Boolean): Boolean = a != b
    fun evalXnor(a: Boolean, b: Boolean): Boolean = a == b
    fun evalBuffer(a: Boolean): Boolean = a

    /** Half Adder returns (sum, carry) */
    fun evalHalfAdder(a: Boolean, b: Boolean): Pair<Boolean, Boolean> =
        Pair(a != b, a && b)

    /** Full Adder returns (sum, carryOut) */
    fun evalFullAdder(a: Boolean, b: Boolean, cin: Boolean): Pair<Boolean, Boolean> {
        val sum = a xor b xor cin
        val cout = (a && b) || (cin && (a xor b))
        return Pair(sum, cout)
    }

    /** 2:1 Multiplexer: sel == false -> d0, sel == true -> d1 */
    fun evalMux2to1(d0: Boolean, d1: Boolean, sel: Boolean): Boolean =
        if (sel) d1 else d0

    /** 2:4 Decoder: inputs (a1, a0) -> one-hot [y0, y1, y2, y3] */
    fun evalDecoder2to4(a1: Boolean, a0: Boolean): List<Boolean> {
        val idx = (if (a1) 2 else 0) + (if (a0) 1 else 0)
        return List(4) { it == idx }
    }

    /**
     * Active-HIGH SR Latch / Flip-Flop.
     * S=1, R=0 -> Set (Q=1)
     * S=0, R=1 -> Reset (Q=0)
     * S=0, R=0 -> Hold
     * S=1, R=1 -> Invalid (flagged in memory.invalidSr)
     */
    fun evalSrLatch(s: Boolean, r: Boolean, prev: FlipFlopMemory): FlipFlopMemory {
        return when {
            s && r -> prev.copy(q = false, invalidSr = true)
            s && !r -> prev.copy(q = true, invalidSr = false)
            !s && r -> prev.copy(q = false, invalidSr = false)
            else -> prev.copy(invalidSr = false)
        }
    }

    /** Positive-edge triggered D Flip-Flop */
    fun evalDFlipFlop(d: Boolean, clk: Boolean, prev: FlipFlopMemory): FlipFlopMemory {
        val risingEdge = !prev.lastClk && clk
        val nextQ = if (risingEdge) d else prev.q
        return FlipFlopMemory(q = nextQ, lastClk = clk)
    }

    /** Positive-edge triggered JK Flip-Flop */
    fun evalJkFlipFlop(j: Boolean, clk: Boolean, k: Boolean, prev: FlipFlopMemory): FlipFlopMemory {
        val risingEdge = !prev.lastClk && clk
        val nextQ = if (risingEdge) {
            when {
                !j && !k -> prev.q
                !j && k -> false
                j && !k -> true
                else -> !prev.q
            }
        } else {
            prev.q
        }
        return FlipFlopMemory(q = nextQ, lastClk = clk)
    }

    /** Positive-edge triggered T Flip-Flop */
    fun evalTFlipFlop(t: Boolean, clk: Boolean, prev: FlipFlopMemory): FlipFlopMemory {
        val risingEdge = !prev.lastClk && clk
        val nextQ = if (risingEdge && t) !prev.q else prev.q
        return FlipFlopMemory(q = nextQ, lastClk = clk)
    }

    /** Decode 4-bit binary (D3, D2, D1, D0) to integer 0..15 for 7-segment display */
    fun decode4Bit(inputs: List<Boolean>): Int {
        val d3 = if (inputs.getOrElse(0) { false }) 8 else 0
        val d2 = if (inputs.getOrElse(1) { false }) 4 else 0
        val d1 = if (inputs.getOrElse(2) { false }) 2 else 0
        val d0 = if (inputs.getOrElse(3) { false }) 1 else 0
        return d3 + d2 + d1 + d0
    }

    /** Return 7-segment active flags [a, b, c, d, e, f, g] for hex digit 0..15 */
    fun sevenSegmentPattern(value: Int): List<Boolean> {
        val mask = when (value and 0xF) {
            0 -> "1111110"
            1 -> "0110000"
            2 -> "1101101"
            3 -> "1111001"
            4 -> "0110011"
            5 -> "1011011"
            6 -> "1011111"
            7 -> "1110000"
            8 -> "1111111"
            9 -> "1111011"
            10 -> "1110111" // A
            11 -> "0011111" // b
            12 -> "1001110" // C
            13 -> "0111101" // d
            14 -> "1001111" // E
            else -> "1000111" // F
        }
        return mask.map { it == '1' }
    }

    /**
     * Evaluate a single combinational node given its input values.
     * For flip-flops, caller uses the dedicated eval*FlipFlop helpers with memory.
     */
    fun evaluateCombinational(
        type: ComponentType,
        inputs: List<Boolean>,
        nodeStateValue: Boolean,
        clockHigh: Boolean
    ): List<Boolean> {
        val a = inputs.getOrElse(0) { false }
        val b = inputs.getOrElse(1) { false }
        val c = inputs.getOrElse(2) { false }
        return when (type) {
            ComponentType.TOGGLE_SWITCH, ComponentType.PUSH_BUTTON -> listOf(nodeStateValue)
            ComponentType.CLOCK -> listOf(clockHigh)
            ComponentType.CONST_ZERO -> listOf(false)
            ComponentType.CONST_ONE -> listOf(true)
            ComponentType.AND -> listOf(evalAnd(a, b))
            ComponentType.OR -> listOf(evalOr(a, b))
            ComponentType.NOT -> listOf(evalNot(a))
            ComponentType.NAND -> listOf(evalNand(a, b))
            ComponentType.NOR -> listOf(evalNor(a, b))
            ComponentType.XOR -> listOf(evalXor(a, b))
            ComponentType.XNOR -> listOf(evalXnor(a, b))
            ComponentType.BUFFER -> listOf(evalBuffer(a))
            ComponentType.LED, ComponentType.PROBE, ComponentType.SEVEN_SEGMENT -> emptyList()
            ComponentType.HALF_ADDER -> {
                val (s, carry) = evalHalfAdder(a, b)
                listOf(s, carry)
            }
            ComponentType.FULL_ADDER -> {
                val (s, cout) = evalFullAdder(a, b, c)
                listOf(s, cout)
            }
            ComponentType.MUX_2TO1 -> listOf(evalMux2to1(a, b, c))
            ComponentType.DECODER_2TO4 -> evalDecoder2to4(a, b)
            ComponentType.SR_FF, ComponentType.D_FF, ComponentType.JK_FF, ComponentType.T_FF ->
                listOf(false, true)
        }
    }
}
