package com.example.engine

import com.example.data.model.CircuitDocument
import com.example.data.model.CircuitNode
import com.example.data.model.ComponentType
import com.example.data.model.Wire

/**
 * Curated offline example circuits for bachelor-level digital logic labs.
 */
object CircuitExamples {

    val all: List<CircuitDocument> by lazy {
        listOf(
            halfAdderFromGates(),
            fullAdderDemo(),
            srLatchFromNorGates(),
            dFlipFlopDemo(),
            jkFlipFlopCounterDemo(),
            muxAndDecoderDemo(),
            sevenSegmentDemo(),
            ringOscillatorWarningDemo()
        )
    }

    fun defaultWorkspace(): CircuitDocument = halfAdderFromGates()

    fun halfAdderFromGates(): CircuitDocument = CircuitDocument(
        id = "ex_half_adder",
        name = "Half Adder (XOR + AND)",
        description = "Adds two 1-bit inputs A and B using discrete ANSI gates to output Sum and Carry.",
        nodes = listOf(
            CircuitNode("sw_a", ComponentType.TOGGLE_SWITCH, 48f, 96f, "A", false),
            CircuitNode("sw_b", ComponentType.TOGGLE_SWITCH, 48f, 216f, "B", true),
            CircuitNode("g_xor", ComponentType.XOR, 216f, 96f, "XOR"),
            CircuitNode("g_and", ComponentType.AND, 216f, 216f, "AND"),
            CircuitNode("led_s", ComponentType.LED, 384f, 96f, "SUM"),
            CircuitNode("led_c", ComponentType.LED, 384f, 216f, "CARRY")
        ),
        wires = listOf(
            Wire("w1", "sw_a", 0, "g_xor", 0),
            Wire("w2", "sw_b", 0, "g_xor", 1),
            Wire("w3", "sw_a", 0, "g_and", 0),
            Wire("w4", "sw_b", 0, "g_and", 1),
            Wire("w5", "g_xor", 0, "led_s", 0),
            Wire("w6", "g_and", 0, "led_c", 0)
        )
    )

    fun fullAdderDemo(): CircuitDocument = CircuitDocument(
        id = "ex_full_adder",
        name = "Full Adder Block",
        description = "Adds three bits (A, B, Cin) using the Full Adder IC block with Sum and Cout LEDs.",
        nodes = listOf(
            CircuitNode("fa_a", ComponentType.TOGGLE_SWITCH, 48f, 72f, "A", true),
            CircuitNode("fa_b", ComponentType.TOGGLE_SWITCH, 48f, 168f, "B", true),
            CircuitNode("fa_cin", ComponentType.TOGGLE_SWITCH, 48f, 264f, "Cin", false),
            CircuitNode("fa_ic", ComponentType.FULL_ADDER, 216f, 144f, "FA"),
            CircuitNode("fa_sum", ComponentType.LED, 384f, 120f, "S"),
            CircuitNode("fa_cout", ComponentType.LED, 384f, 216f, "Cout")
        ),
        wires = listOf(
            Wire("wf1", "fa_a", 0, "fa_ic", 0),
            Wire("wf2", "fa_b", 0, "fa_ic", 1),
            Wire("wf3", "fa_cin", 0, "fa_ic", 2),
            Wire("wf4", "fa_ic", 0, "fa_sum", 0),
            Wire("wf5", "fa_ic", 1, "fa_cout", 0)
        )
    )

    fun srLatchFromNorGates(): CircuitDocument = CircuitDocument(
        id = "ex_sr_latch",
        name = "SR Latch (Cross-Coupled NOR)",
        description = "Classic 1-bit memory built from two cross-coupled NOR gates with feedback.",
        nodes = listOf(
            CircuitNode("sr_r", ComponentType.TOGGLE_SWITCH, 48f, 96f, "R", false),
            CircuitNode("sr_s", ComponentType.TOGGLE_SWITCH, 48f, 240f, "S", true),
            CircuitNode("sr_n1", ComponentType.NOR, 216f, 96f, "NOR1"),
            CircuitNode("sr_n2", ComponentType.NOR, 216f, 240f, "NOR2"),
            CircuitNode("sr_q", ComponentType.LED, 384f, 96f, "Q"),
            CircuitNode("sr_qn", ComponentType.PROBE, 384f, 240f, "Q̅")
        ),
        wires = listOf(
            Wire("ws1", "sr_r", 0, "sr_n1", 0),
            Wire("ws2", "sr_s", 0, "sr_n2", 1),
            Wire("ws3", "sr_n2", 0, "sr_n1", 1),
            Wire("ws4", "sr_n1", 0, "sr_n2", 0),
            Wire("ws5", "sr_n1", 0, "sr_q", 0),
            Wire("ws6", "sr_n2", 0, "sr_qn", 0)
        )
    )

    fun dFlipFlopDemo(): CircuitDocument = CircuitDocument(
        id = "ex_d_ff",
        name = "D Flip-Flop with Clock",
        description = "Stores the D input on every rising clock edge. Start simulation to watch Q track D.",
        nodes = listOf(
            CircuitNode("d_in", ComponentType.TOGGLE_SWITCH, 48f, 96f, "D", true),
            CircuitNode("d_clk", ComponentType.CLOCK, 48f, 216f, "CLK"),
            CircuitNode("d_ff", ComponentType.D_FF, 216f, 144f, "D-FF"),
            CircuitNode("d_q", ComponentType.LED, 384f, 120f, "Q"),
            CircuitNode("d_qn", ComponentType.PROBE, 384f, 216f, "Q̅")
        ),
        wires = listOf(
            Wire("wd1", "d_in", 0, "d_ff", 0),
            Wire("wd2", "d_clk", 0, "d_ff", 1),
            Wire("wd3", "d_ff", 0, "d_q", 0),
            Wire("wd4", "d_ff", 1, "d_qn", 0)
        )
    )

    fun jkFlipFlopCounterDemo(): CircuitDocument = CircuitDocument(
        id = "ex_jk_ff",
        name = "JK Toggle Divider",
        description = "With J=1 and K=1, the JK Flip-Flop toggles on every rising clock edge (divide by 2).",
        nodes = listOf(
            CircuitNode("jk_one", ComponentType.CONST_ONE, 48f, 72f, "1"),
            CircuitNode("jk_clk", ComponentType.CLOCK, 48f, 168f, "CLK"),
            CircuitNode("jk_ff", ComponentType.JK_FF, 216f, 120f, "JK-FF"),
            CircuitNode("jk_q", ComponentType.LED, 384f, 96f, "Q"),
            CircuitNode("jk_qn", ComponentType.PROBE, 384f, 192f, "Q̅")
        ),
        wires = listOf(
            Wire("wj1", "jk_one", 0, "jk_ff", 0),
            Wire("wj2", "jk_clk", 0, "jk_ff", 1),
            Wire("wj3", "jk_one", 0, "jk_ff", 2),
            Wire("wj4", "jk_ff", 0, "jk_q", 0),
            Wire("wj5", "jk_ff", 1, "jk_qn", 0)
        )
    )

    fun muxAndDecoderDemo(): CircuitDocument = CircuitDocument(
        id = "ex_mux_dec",
        name = "2:1 MUX Selector",
        description = "Selects between data inputs D0 and D1 using the select switch S.",
        nodes = listOf(
            CircuitNode("mx_d0", ComponentType.TOGGLE_SWITCH, 48f, 72f, "D0", false),
            CircuitNode("mx_d1", ComponentType.TOGGLE_SWITCH, 48f, 168f, "D1", true),
            CircuitNode("mx_s", ComponentType.TOGGLE_SWITCH, 48f, 264f, "S", true),
            CircuitNode("mx_ic", ComponentType.MUX_2TO1, 216f, 144f, "MUX"),
            CircuitNode("mx_out", ComponentType.LED, 384f, 168f, "Y")
        ),
        wires = listOf(
            Wire("wm1", "mx_d0", 0, "mx_ic", 0),
            Wire("wm2", "mx_d1", 0, "mx_ic", 1),
            Wire("wm3", "mx_s", 0, "mx_ic", 2),
            Wire("wm4", "mx_ic", 0, "mx_out", 0)
        )
    )

    fun sevenSegmentDemo(): CircuitDocument = CircuitDocument(
        id = "ex_7seg",
        name = "7-Segment Hex Display",
        description = "Toggle binary bits D3..D0 to drive the 4-bit hexadecimal 7-segment display.",
        nodes = listOf(
            CircuitNode("s_d3", ComponentType.TOGGLE_SWITCH, 48f, 48f, "D3", false),
            CircuitNode("s_d2", ComponentType.TOGGLE_SWITCH, 48f, 120f, "D2", true),
            CircuitNode("s_d1", ComponentType.TOGGLE_SWITCH, 48f, 192f, "D1", false),
            CircuitNode("s_d0", ComponentType.TOGGLE_SWITCH, 48f, 264f, "D0", true),
            CircuitNode("s_disp", ComponentType.SEVEN_SEGMENT, 240f, 120f, "HEX")
        ),
        wires = listOf(
            Wire("w71", "s_d3", 0, "s_disp", 0),
            Wire("w72", "s_d2", 0, "s_disp", 1),
            Wire("w73", "s_d1", 0, "s_disp", 2),
            Wire("w74", "s_d0", 0, "s_disp", 3)
        )
    )

    fun ringOscillatorWarningDemo(): CircuitDocument = CircuitDocument(
        id = "ex_oscillator",
        name = "Ring Oscillator (Warning Demo)",
        description = "Demonstrates safe feedback oscillation detection using three NOT gates in a loop.",
        nodes = listOf(
            CircuitNode("ro_1", ComponentType.NOT, 72f, 144f, "NOT1"),
            CircuitNode("ro_2", ComponentType.NOT, 216f, 144f, "NOT2"),
            CircuitNode("ro_3", ComponentType.NOT, 360f, 144f, "NOT3"),
            CircuitNode("ro_led", ComponentType.LED, 360f, 264f, "OUT")
        ),
        wires = listOf(
            Wire("wr1", "ro_1", 0, "ro_2", 0),
            Wire("wr2", "ro_2", 0, "ro_3", 0),
            Wire("wr3", "ro_3", 0, "ro_1", 0),
            Wire("wr4", "ro_3", 0, "ro_led", 0)
        )
    )
}
