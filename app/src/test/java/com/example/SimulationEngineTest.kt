package com.example

import com.example.data.model.CircuitDocument
import com.example.data.model.CircuitNode
import com.example.data.model.ComponentType
import com.example.data.model.Wire
import com.example.engine.BooleanExpressionEngine
import com.example.engine.CircuitExamples
import com.example.engine.KarnaughMapEngine
import com.example.engine.SimulationEngine
import com.example.engine.TruthTableGenerator
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Unit tests for SimulationEngine, feedback oscillation detection,
 * TruthTableGenerator, BooleanExpressionEngine, and KarnaughMapEngine.
 */
class SimulationEngineTest {

    @Test
    fun testHalfAdderSimulation() {
        val doc = CircuitExamples.halfAdderFromGates()
        // Default example has A=0, B=1 -> SUM=1, CARRY=0
        val res = SimulationEngine.simulate(doc)
        assertFalse(res.isOscillating)
        assertEquals(listOf(true), res.nodeInputs["led_s"])
        assertEquals(listOf(false), res.nodeInputs["led_c"])
    }

    @Test
    fun testRingOscillatorDetectsOscillationWithoutFreezing() {
        val doc = CircuitExamples.ringOscillatorWarningDemo()
        val res = SimulationEngine.simulate(doc)
        assertTrue(res.hasFeedbackLoop)
        assertTrue(res.isOscillating)
        assertTrue(res.oscillatingNodeIds.isNotEmpty())
        assertNotNull(res.warningMessage)
    }

    @Test
    fun testJkFlipFlopTogglesAcrossClockEdges() {
        val doc = CircuitExamples.jkFlipFlopCounterDemo()
        // Initial clock LOW -> Q = 0
        val r0 = SimulationEngine.simulate(doc, clockHigh = false)
        assertEquals(listOf(false, true), r0.nodeOutputs["jk_ff"])

        // Rising edge 1 -> Q toggles to 1
        val r1 = SimulationEngine.simulate(doc, previousMemory = r0.flipFlopMemory, previousOutputs = r0.nodeOutputs, clockHigh = true)
        assertEquals(listOf(true, false), r1.nodeOutputs["jk_ff"])

        // Falling edge -> Q holds 1
        val r2 = SimulationEngine.simulate(doc, previousMemory = r1.flipFlopMemory, previousOutputs = r1.nodeOutputs, clockHigh = false)
        assertEquals(listOf(true, false), r2.nodeOutputs["jk_ff"])

        // Rising edge 2 -> Q toggles back to 0
        val r3 = SimulationEngine.simulate(doc, previousMemory = r2.flipFlopMemory, previousOutputs = r2.nodeOutputs, clockHigh = true)
        assertEquals(listOf(false, true), r3.nodeOutputs["jk_ff"])
    }

    @Test
    fun testTruthTableForHalfAdder() {
        val doc = CircuitExamples.halfAdderFromGates()
        val table = TruthTableGenerator.generate(doc)
        assertEquals(listOf("A", "B"), table.inputLabels)
        assertEquals(listOf("SUM", "CARRY"), table.outputLabels)
        assertEquals(4, table.rows.size)
        // Row 0: 0,0 -> 0,0
        assertEquals(listOf(false, false), table.rows[0].outputs)
        // Row 1: 0,1 -> 1,0
        assertEquals(listOf(true, false), table.rows[1].outputs)
        // Row 2: 1,0 -> 1,0
        assertEquals(listOf(true, false), table.rows[2].outputs)
        // Row 3: 1,1 -> 0,1
        assertEquals(listOf(false, true), table.rows[3].outputs)
    }

    @Test
    fun testTruthTableRejectsOscillatingCycle() {
        val doc = CircuitExamples.ringOscillatorWarningDemo()
        val table = TruthTableGenerator.generate(doc)
        assertTrue(table.hasCycleOrSequential)
        assertNotNull(table.errorMessage)
    }

    @Test
    fun testBooleanExpressionToCircuitAndTruthTable() {
        val built = BooleanExpressionEngine.buildCircuitFromExpression("A·B + A'·C").getOrThrow()
        assertTrue(built.nodes.any { it.type == ComponentType.AND })
        assertTrue(built.nodes.any { it.type == ComponentType.OR })
        assertTrue(built.nodes.any { it.type == ComponentType.NOT })

        val table = TruthTableGenerator.generate(built)
        assertEquals(8, table.rows.size)
        for (row in table.rows) {
            val a = row.inputs[0]
            val b = row.inputs[1]
            val c = row.inputs[2]
            val expected = (a && b) || (!a && c)
            assertEquals(expected, row.outputs[0])
        }
    }

    @Test
    fun testBooleanExpressionFromCircuit() {
        val doc = CircuitDocument(
            id = "t",
            name = "Test",
            nodes = listOf(
                CircuitNode("a", ComponentType.TOGGLE_SWITCH, 0f, 0f, "A"),
                CircuitNode("b", ComponentType.TOGGLE_SWITCH, 0f, 48f, "B"),
                CircuitNode("g", ComponentType.AND, 96f, 24f, "AND"),
                CircuitNode("y", ComponentType.LED, 192f, 24f, "Y")
            ),
            wires = listOf(
                Wire("w1", "a", 0, "g", 0),
                Wire("w2", "b", 0, "g", 1),
                Wire("w3", "g", 0, "y", 0)
            )
        )
        val exprMap = BooleanExpressionEngine.generateFromCircuit(doc).getOrThrow()
        assertEquals("A · B", exprMap["Y"])
    }

    @Test
    fun testKarnaughMapSimplification() {
        // 3-variable: minterms {1, 3, 5, 7} -> C
        val r3 = KarnaughMapEngine.solve(3, setOf(1, 3, 5, 7))
        assertEquals("C", r3.simplifiedExpression)

        // 2-variable: minterms {0, 2} -> B'
        val r2 = KarnaughMapEngine.solve(2, setOf(0, 2))
        assertEquals("B'", r2.simplifiedExpression)

        // 4-variable all zeros -> "0", all ones -> "1"
        assertEquals("0", KarnaughMapEngine.solve(4, emptySet()).simplifiedExpression)
        assertEquals("1", KarnaughMapEngine.solve(4, (0..15).toSet()).simplifiedExpression)

        // 4-variable: minterms {0, 2, 8, 10} (corners) -> B'D'
        val r4 = KarnaughMapEngine.solve(4, setOf(0, 2, 8, 10))
        assertEquals("B'D'", r4.simplifiedExpression)
    }
}
