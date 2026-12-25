package com.example.engine

import com.example.data.model.ComponentType

data class LearnEntry(
    val type: ComponentType,
    val formula: String,
    val summary: String,
    val realWorldUse: String,
    val icChip: String,
    val tableHeaders: List<String>,
    val tableRows: List<List<String>>
)

/**
 * Concise, accurate reference cards for every gate and building block.
 */
object LearnCatalog {

    val entries: List<LearnEntry> = listOf(
        LearnEntry(
            type = ComponentType.AND,
            formula = "Y = A · B",
            summary = "Outputs HIGH (1) only when ALL inputs are HIGH (1). Acts like two switches wired in series.",
            realWorldUse = "Safety interlocks, enable gating, address decoding.",
            icChip = "74HC08 (Quad 2-Input AND)",
            tableHeaders = listOf("A", "B", "Y"),
            tableRows = listOf(
                listOf("0", "0", "0"),
                listOf("0", "1", "0"),
                listOf("1", "0", "0"),
                listOf("1", "1", "1")
            )
        ),
        LearnEntry(
            type = ComponentType.OR,
            formula = "Y = A + B",
            summary = "Outputs HIGH (1) if AT LEAST ONE input is HIGH (1). Acts like switches wired in parallel.",
            realWorldUse = "Alarm triggers, interrupt combining, event detection.",
            icChip = "74HC32 (Quad 2-Input OR)",
            tableHeaders = listOf("A", "B", "Y"),
            tableRows = listOf(
                listOf("0", "0", "0"),
                listOf("0", "1", "1"),
                listOf("1", "0", "1"),
                listOf("1", "1", "1")
            )
        ),
        LearnEntry(
            type = ComponentType.NOT,
            formula = "Y = A'",
            summary = "Inverts the input signal: 0 becomes 1 and 1 becomes 0. Also called an inverter.",
            realWorldUse = "Active-low control signals, oscillators, complement arithmetic.",
            icChip = "74HC04 (Hex Inverter)",
            tableHeaders = listOf("A", "Y"),
            tableRows = listOf(
                listOf("0", "1"),
                listOf("1", "0")
            )
        ),
        LearnEntry(
            type = ComponentType.NAND,
            formula = "Y = (A · B)'",
            summary = "Universal gate: outputs LOW (0) only when all inputs are HIGH (1). Any logic circuit can be built from NAND gates alone.",
            realWorldUse = "Flash memory cells, universal logic synthesis, SR latches.",
            icChip = "74HC00 (Quad 2-Input NAND)",
            tableHeaders = listOf("A", "B", "Y"),
            tableRows = listOf(
                listOf("0", "0", "1"),
                listOf("0", "1", "1"),
                listOf("1", "0", "1"),
                listOf("1", "1", "0")
            )
        ),
        LearnEntry(
            type = ComponentType.NOR,
            formula = "Y = (A + B)'",
            summary = "Universal gate: outputs HIGH (1) only when ALL inputs are LOW (0). Foundation of cross-coupled SR latches.",
            realWorldUse = "Set-Reset memory latches, universal gate arrays.",
            icChip = "74HC02 (Quad 2-Input NOR)",
            tableHeaders = listOf("A", "B", "Y"),
            tableRows = listOf(
                listOf("0", "0", "1"),
                listOf("0", "1", "0"),
                listOf("1", "0", "0"),
                listOf("1", "1", "0")
            )
        ),
        LearnEntry(
            type = ComponentType.XOR,
            formula = "Y = A ⊕ B",
            summary = "Exclusive-OR outputs HIGH (1) when inputs are DIFFERENT. Essential for binary addition and parity checking.",
            realWorldUse = "Half/full adders, CRC/parity generators, encryption mixers.",
            icChip = "74HC86 (Quad 2-Input XOR)",
            tableHeaders = listOf("A", "B", "Y"),
            tableRows = listOf(
                listOf("0", "0", "0"),
                listOf("0", "1", "1"),
                listOf("1", "0", "1"),
                listOf("1", "1", "0")
            )
        ),
        LearnEntry(
            type = ComponentType.XNOR,
            formula = "Y = (A ⊕ B)'",
            summary = "Equivalence gate: outputs HIGH (1) when both inputs MATCH (both 0 or both 1).",
            realWorldUse = "Magnitude comparators, equality checks, even parity.",
            icChip = "74HC266 (Quad 2-Input XNOR)",
            tableHeaders = listOf("A", "B", "Y"),
            tableRows = listOf(
                listOf("0", "0", "1"),
                listOf("0", "1", "0"),
                listOf("1", "0", "0"),
                listOf("1", "1", "1")
            )
        ),
        LearnEntry(
            type = ComponentType.BUFFER,
            formula = "Y = A",
            summary = "Passes the logic level unchanged while boosting drive strength and isolating circuit stages.",
            realWorldUse = "Fan-out amplification, signal shaping, controlled bus isolation.",
            icChip = "74HC125 / 74HC34",
            tableHeaders = listOf("A", "Y"),
            tableRows = listOf(
                listOf("0", "0"),
                listOf("1", "1")
            )
        ),
        LearnEntry(
            type = ComponentType.HALF_ADDER,
            formula = "S = A ⊕ B,  C = A · B",
            summary = "Adds two single binary bits, producing a Sum bit (S) and a Carry-out bit (C).",
            realWorldUse = "Least-significant bit addition and building full adders.",
            icChip = "Built from 1 XOR + 1 AND",
            tableHeaders = listOf("A", "B", "S", "C"),
            tableRows = listOf(
                listOf("0", "0", "0", "0"),
                listOf("0", "1", "1", "0"),
                listOf("1", "0", "1", "0"),
                listOf("1", "1", "0", "1")
            )
        ),
        LearnEntry(
            type = ComponentType.FULL_ADDER,
            formula = "S = A ⊕ B ⊕ Cin,  Cout = AB + Cin(A⊕B)",
            summary = "Adds three bits including Carry-in (Cin) so multiple stages can chain into N-bit ripple-carry ALUs.",
            realWorldUse = "CPU arithmetic logic units (ALUs) and multi-bit adders.",
            icChip = "74HC283 (4-bit Binary Adder)",
            tableHeaders = listOf("A", "B", "Cin", "S", "Cout"),
            tableRows = listOf(
                listOf("0", "0", "0", "0", "0"),
                listOf("0", "1", "0", "1", "0"),
                listOf("1", "1", "0", "0", "1"),
                listOf("1", "1", "1", "1", "1")
            )
        ),
        LearnEntry(
            type = ComponentType.MUX_2TO1,
            formula = "Y = S'·D0 + S·D1",
            summary = "Data selector that routes D0 to output Y when S=0, or routes D1 when S=1.",
            realWorldUse = "Bus routing, selectable register inputs, FPGA lookup tables.",
            icChip = "74HC157 (Quad 2:1 MUX)",
            tableHeaders = listOf("S", "D0", "D1", "Y"),
            tableRows = listOf(
                listOf("0", "0", "X", "0"),
                listOf("0", "1", "X", "1"),
                listOf("1", "X", "0", "0"),
                listOf("1", "X", "1", "1")
            )
        ),
        LearnEntry(
            type = ComponentType.DECODER_2TO4,
            formula = "Yi = 1 when (A1A0)₂ = i",
            summary = "Converts a 2-bit binary address into a single active-HIGH one-hot output line (Y0–Y3).",
            realWorldUse = "Memory chip selection, instruction decoding, LED multiplexing.",
            icChip = "74HC139 (Dual 2-to-4 Decoder)",
            tableHeaders = listOf("A1", "A0", "Y0", "Y1", "Y2", "Y3"),
            tableRows = listOf(
                listOf("0", "0", "1", "0", "0", "0"),
                listOf("0", "1", "0", "1", "0", "0"),
                listOf("1", "0", "0", "0", "1", "0"),
                listOf("1", "1", "0", "0", "0", "1")
            )
        ),
        LearnEntry(
            type = ComponentType.SR_FF,
            formula = "Q⁺ = S + R'Q  (S·R = 0)",
            summary = "Fundamental 1-bit memory latch: S sets Q=1, R resets Q=0, S=R=0 holds state, and S=R=1 is forbidden.",
            realWorldUse = "Switch debouncing, simple memory flags.",
            icChip = "Cross-coupled NOR / 74HC279",
            tableHeaders = listOf("S", "R", "Q⁺"),
            tableRows = listOf(
                listOf("0", "0", "Hold"),
                listOf("0", "1", "0"),
                listOf("1", "0", "1"),
                listOf("1", "1", "Invalid")
            )
        ),
        LearnEntry(
            type = ComponentType.D_FF,
            formula = "Q⁺ = D  (on ↑CLK)",
            summary = "Captures and stores input D on every rising clock edge, preventing glitches between ticks.",
            realWorldUse = "CPU registers, shift registers, pipeline stages.",
            icChip = "74HC74 (Dual D Flip-Flop)",
            tableHeaders = listOf("CLK", "D", "Q⁺"),
            tableRows = listOf(
                listOf("↑", "0", "0"),
                listOf("↑", "1", "1"),
                listOf("0 / 1", "X", "Hold")
            )
        ),
        LearnEntry(
            type = ComponentType.JK_FF,
            formula = "Q⁺ = J·Q' + K'·Q  (on ↑CLK)",
            summary = "Universal edge-triggered flip-flop eliminating the invalid SR state. When J=K=1, Q toggles each clock.",
            realWorldUse = "Binary ripple counters, frequency dividers, state machines.",
            icChip = "74HC76 / 74HC109",
            tableHeaders = listOf("J", "K", "Q⁺ (↑CLK)"),
            tableRows = listOf(
                listOf("0", "0", "Hold"),
                listOf("0", "1", "0"),
                listOf("1", "0", "1"),
                listOf("1", "1", "Toggle")
            )
        ),
        LearnEntry(
            type = ComponentType.T_FF,
            formula = "Q⁺ = T ⊕ Q  (on ↑CLK)",
            summary = "Toggle flip-flop: flips Q when T=1 on a rising clock edge, and holds Q when T=0.",
            realWorldUse = "Frequency division by 2ⁿ, synchronous binary counters.",
            icChip = "Derived from JK (J=K=T)",
            tableHeaders = listOf("T", "Q⁺ (↑CLK)"),
            tableRows = listOf(
                listOf("0", "Hold"),
                listOf("1", "Q'")
            )
        )
    )
}
