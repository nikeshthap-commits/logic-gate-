package com.example.data.model

import kotlin.math.roundToInt

/**
 * Pure Kotlin domain models for GateLab.
 * Zero Android/Compose dependencies so the simulation engine stays 100% portable and unit-testable.
 */
enum class ComponentCategory(val label: String) {
    GATES("Gates"),
    INPUTS("Inputs"),
    OUTPUTS("Outputs"),
    BLOCKS("Blocks"),
    FLIP_FLOPS("Flip-Flops")
}

enum class ComponentType(
    val displayName: String,
    val shortName: String,
    val category: ComponentCategory,
    val inputLabels: List<String>,
    val outputLabels: List<String>,
    val width: Float = 96f,
    val height: Float = 60f,
    val isCombinational: Boolean = true
) {
    // Inputs
    TOGGLE_SWITCH(
        displayName = "Toggle Switch",
        shortName = "SW",
        category = ComponentCategory.INPUTS,
        inputLabels = emptyList(),
        outputLabels = listOf("Q"),
        width = 72f,
        height = 48f
    ),
    PUSH_BUTTON(
        displayName = "Push Button",
        shortName = "BTN",
        category = ComponentCategory.INPUTS,
        inputLabels = emptyList(),
        outputLabels = listOf("Q"),
        width = 72f,
        height = 48f
    ),
    CLOCK(
        displayName = "Clock",
        shortName = "CLK",
        category = ComponentCategory.INPUTS,
        inputLabels = emptyList(),
        outputLabels = listOf("CLK"),
        width = 72f,
        height = 48f,
        isCombinational = false
    ),
    CONST_ZERO(
        displayName = "Constant 0",
        shortName = "0",
        category = ComponentCategory.INPUTS,
        inputLabels = emptyList(),
        outputLabels = listOf("0"),
        width = 56f,
        height = 44f
    ),
    CONST_ONE(
        displayName = "Constant 1",
        shortName = "1",
        category = ComponentCategory.INPUTS,
        inputLabels = emptyList(),
        outputLabels = listOf("1"),
        width = 56f,
        height = 44f
    ),

    // Standard ANSI/IEEE Gates
    AND(
        displayName = "AND Gate",
        shortName = "AND",
        category = ComponentCategory.GATES,
        inputLabels = listOf("A", "B"),
        outputLabels = listOf("Y"),
        width = 92f,
        height = 56f
    ),
    OR(
        displayName = "OR Gate",
        shortName = "OR",
        category = ComponentCategory.GATES,
        inputLabels = listOf("A", "B"),
        outputLabels = listOf("Y"),
        width = 92f,
        height = 56f
    ),
    NOT(
        displayName = "NOT Gate",
        shortName = "NOT",
        category = ComponentCategory.GATES,
        inputLabels = listOf("A"),
        outputLabels = listOf("Y"),
        width = 88f,
        height = 52f
    ),
    NAND(
        displayName = "NAND Gate",
        shortName = "NAND",
        category = ComponentCategory.GATES,
        inputLabels = listOf("A", "B"),
        outputLabels = listOf("Y"),
        width = 96f,
        height = 56f
    ),
    NOR(
        displayName = "NOR Gate",
        shortName = "NOR",
        category = ComponentCategory.GATES,
        inputLabels = listOf("A", "B"),
        outputLabels = listOf("Y"),
        width = 96f,
        height = 56f
    ),
    XOR(
        displayName = "XOR Gate",
        shortName = "XOR",
        category = ComponentCategory.GATES,
        inputLabels = listOf("A", "B"),
        outputLabels = listOf("Y"),
        width = 96f,
        height = 56f
    ),
    XNOR(
        displayName = "XNOR Gate",
        shortName = "XNOR",
        category = ComponentCategory.GATES,
        inputLabels = listOf("A", "B"),
        outputLabels = listOf("Y"),
        width = 100f,
        height = 56f
    ),
    BUFFER(
        displayName = "Buffer",
        shortName = "BUF",
        category = ComponentCategory.GATES,
        inputLabels = listOf("A"),
        outputLabels = listOf("Y"),
        width = 84f,
        height = 52f
    ),

    // Outputs
    LED(
        displayName = "LED",
        shortName = "LED",
        category = ComponentCategory.OUTPUTS,
        inputLabels = listOf("IN"),
        outputLabels = emptyList(),
        width = 64f,
        height = 52f
    ),
    PROBE(
        displayName = "Logic Probe",
        shortName = "PRB",
        category = ComponentCategory.OUTPUTS,
        inputLabels = listOf("IN"),
        outputLabels = emptyList(),
        width = 64f,
        height = 48f
    ),
    SEVEN_SEGMENT(
        displayName = "7-Segment",
        shortName = "7SEG",
        category = ComponentCategory.OUTPUTS,
        inputLabels = listOf("D3", "D2", "D1", "D0"),
        outputLabels = emptyList(),
        width = 96f,
        height = 112f
    ),

    // Combinational Building Blocks
    HALF_ADDER(
        displayName = "Half Adder",
        shortName = "HA",
        category = ComponentCategory.BLOCKS,
        inputLabels = listOf("A", "B"),
        outputLabels = listOf("S", "C"),
        width = 108f,
        height = 76f
    ),
    FULL_ADDER(
        displayName = "Full Adder",
        shortName = "FA",
        category = ComponentCategory.BLOCKS,
        inputLabels = listOf("A", "B", "Cin"),
        outputLabels = listOf("S", "Cout"),
        width = 114f,
        height = 96f
    ),
    MUX_2TO1(
        displayName = "2:1 MUX",
        shortName = "MUX",
        category = ComponentCategory.BLOCKS,
        inputLabels = listOf("D0", "D1", "S"),
        outputLabels = listOf("Y"),
        width = 104f,
        height = 92f
    ),
    DECODER_2TO4(
        displayName = "2:4 Decoder",
        shortName = "DEC",
        category = ComponentCategory.BLOCKS,
        inputLabels = listOf("A1", "A0"),
        outputLabels = listOf("Y0", "Y1", "Y2", "Y3"),
        width = 114f,
        height = 112f
    ),

    // Sequential Flip-Flops
    SR_FF(
        displayName = "SR Latch",
        shortName = "SR",
        category = ComponentCategory.FLIP_FLOPS,
        inputLabels = listOf("S", "R"),
        outputLabels = listOf("Q", "Q̅"),
        width = 104f,
        height = 80f,
        isCombinational = false
    ),
    D_FF(
        displayName = "D Flip-Flop",
        shortName = "D-FF",
        category = ComponentCategory.FLIP_FLOPS,
        inputLabels = listOf("D", "CLK"),
        outputLabels = listOf("Q", "Q̅"),
        width = 108f,
        height = 84f,
        isCombinational = false
    ),
    JK_FF(
        displayName = "JK Flip-Flop",
        shortName = "JK-FF",
        category = ComponentCategory.FLIP_FLOPS,
        inputLabels = listOf("J", "CLK", "K"),
        outputLabels = listOf("Q", "Q̅"),
        width = 112f,
        height = 96f,
        isCombinational = false
    ),
    T_FF(
        displayName = "T Flip-Flop",
        shortName = "T-FF",
        category = ComponentCategory.FLIP_FLOPS,
        inputLabels = listOf("T", "CLK"),
        outputLabels = listOf("Q", "Q̅"),
        width = 108f,
        height = 84f,
        isCombinational = false
    );

    val isInput: Boolean get() = category == ComponentCategory.INPUTS
    val isOutput: Boolean get() = category == ComponentCategory.OUTPUTS
    val isFlipFlop: Boolean get() = category == ComponentCategory.FLIP_FLOPS
    val isBasicGate: Boolean get() = category == ComponentCategory.GATES
}

data class PinRef(
    val nodeId: String,
    val pinIndex: Int,
    val isOutput: Boolean
)

data class Vec2(val x: Float, val y: Float)

data class CircuitNode(
    val id: String,
    val type: ComponentType,
    val x: Float,
    val y: Float,
    val label: String = type.shortName,
    val stateValue: Boolean = false
) {
    val width: Float get() = type.width
    val height: Float get() = type.height

    fun inputPinPosition(index: Int): Vec2 {
        val count = type.inputLabels.size
        val step = height / (count + 1)
        return Vec2(x, y + step * (index + 1))
    }

    fun outputPinPosition(index: Int): Vec2 {
        val count = type.outputLabels.size
        val step = height / (count + 1)
        return Vec2(x + width, y + step * (index + 1))
    }

    fun snapped(gridSize: Float = GRID_SIZE): CircuitNode = copy(
        x = (x / gridSize).roundToInt() * gridSize,
        y = (y / gridSize).roundToInt() * gridSize
    )
}

data class Wire(
    val id: String,
    val fromNodeId: String,
    val fromPin: Int,
    val toNodeId: String,
    val toPin: Int
)

data class CircuitDocument(
    val id: String = "unsaved",
    val name: String = "Untitled Circuit",
    val description: String = "",
    val nodes: List<CircuitNode> = emptyList(),
    val wires: List<Wire> = emptyList(),
    val updatedAt: Long = System.currentTimeMillis()
)

data class FlipFlopMemory(
    val q: Boolean = false,
    val lastClk: Boolean = false,
    val invalidSr: Boolean = false
)

data class SimulationResult(
    val nodeOutputs: Map<String, List<Boolean>> = emptyMap(),
    val nodeInputs: Map<String, List<Boolean>> = emptyMap(),
    val wireValues: Map<String, Boolean> = emptyMap(),
    val flipFlopMemory: Map<String, FlipFlopMemory> = emptyMap(),
    val isOscillating: Boolean = false,
    val oscillatingNodeIds: Set<String> = emptySet(),
    val hasFeedbackLoop: Boolean = false,
    val warningMessage: String? = null
)

data class TruthTableResult(
    val inputLabels: List<String>,
    val outputLabels: List<String>,
    val rows: List<TruthTableRow>,
    val hasCycleOrSequential: Boolean = false,
    val errorMessage: String? = null
)

data class TruthTableRow(
    val inputs: List<Boolean>,
    val outputs: List<Boolean>
)

data class KMapGroup(
    val cells: Set<Pair<Int, Int>>,
    val term: String,
    val colorIndex: Int
)

data class KMapResult(
    val variableCount: Int,
    val variables: List<String>,
    val rowLabels: List<String>,
    val colLabels: List<String>,
    val gridValues: List<List<Int>>, // 0 or 1
    val minterms: Set<Int>,
    val groups: List<KMapGroup>,
    val simplifiedExpression: String
)

const val GRID_SIZE = 24f
const val MAX_TRUTH_TABLE_INPUTS = 6
