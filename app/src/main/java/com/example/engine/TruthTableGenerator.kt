package com.example.engine

import com.example.data.model.CircuitDocument
import com.example.data.model.ComponentType
import com.example.data.model.MAX_TRUTH_TABLE_INPUTS
import com.example.data.model.TruthTableResult
import com.example.data.model.TruthTableRow

/**
 * Generates an automatic truth table for combinational circuits.
 * Safely detects sequential components, feedback cycles, or >6 inputs.
 */
object TruthTableGenerator {

    fun generate(document: CircuitDocument): TruthTableResult {
        val hasSequential = document.nodes.any {
            it.type.isFlipFlop || it.type == ComponentType.CLOCK
        }
        val hasCycle = SimulationEngine.hasStructuralCycle(document)
        if (hasSequential || hasCycle) {
            return TruthTableResult(
                inputLabels = emptyList(),
                outputLabels = emptyList(),
                rows = emptyList(),
                hasCycleOrSequential = true,
                errorMessage = if (hasCycle) {
                    "This circuit contains a feedback loop. Truth tables apply only to combinational circuits without loops."
                } else {
                    "This circuit contains sequential components (clock or flip-flops). Use live simulation to step through states."
                }
            )
        }

        val inputNodes = document.nodes
            .filter { it.type == ComponentType.TOGGLE_SWITCH || it.type == ComponentType.PUSH_BUTTON }
            .sortedWith(compareBy({ it.y }, { it.x }))

        val outputNodes = document.nodes
            .filter { it.type == ComponentType.LED || it.type == ComponentType.PROBE }
            .sortedWith(compareBy({ it.y }, { it.x }))

        if (inputNodes.isEmpty() || outputNodes.isEmpty()) {
            return TruthTableResult(
                inputLabels = emptyList(),
                outputLabels = emptyList(),
                rows = emptyList(),
                errorMessage = "Add at least one input switch and one LED or probe output to generate a truth table."
            )
        }

        if (inputNodes.size > MAX_TRUTH_TABLE_INPUTS) {
            return TruthTableResult(
                inputLabels = emptyList(),
                outputLabels = emptyList(),
                rows = emptyList(),
                errorMessage = "Truth tables support up to $MAX_TRUTH_TABLE_INPUTS variable inputs (${inputNodes.size} found)."
            )
        }

        val inputLabels = deduplicateLabels(inputNodes.mapIndexed { idx, node ->
            node.label.takeIf { it.isNotBlank() && it != node.type.shortName } ?: defaultInputName(idx)
        })
        val outputLabels = deduplicateLabels(outputNodes.mapIndexed { idx, node ->
            node.label.takeIf { it.isNotBlank() && it != node.type.shortName } ?: if (outputNodes.size == 1) "Y" else "Y${idx + 1}"
        })

        val rowCount = 1 shl inputNodes.size
        val rows = ArrayList<TruthTableRow>(rowCount)

        for (mask in 0 until rowCount) {
            val inputValues = List(inputNodes.size) { i ->
                val bitPos = inputNodes.size - 1 - i
                ((mask shr bitPos) and 1) == 1
            }
            val valueById = inputNodes.zip(inputValues).associate { (n, v) -> n.id to v }
            val modifiedDoc = document.copy(
                nodes = document.nodes.map { node ->
                    valueById[node.id]?.let { node.copy(stateValue = it) } ?: node
                }
            )
            val result = SimulationEngine.simulate(modifiedDoc)
            val outValues = outputNodes.map { outNode ->
                result.nodeInputs[outNode.id]?.getOrElse(0) { false } ?: false
            }
            rows.add(TruthTableRow(inputs = inputValues, outputs = outValues))
        }

        return TruthTableResult(
            inputLabels = inputLabels,
            outputLabels = outputLabels,
            rows = rows
        )
    }

    private fun defaultInputName(index: Int): String {
        val names = listOf("A", "B", "C", "D", "E", "F")
        return names.getOrElse(index) { "I${index + 1}" }
    }

    private fun deduplicateLabels(raw: List<String>): List<String> {
        val counts = mutableMapOf<String, Int>()
        return raw.map { label ->
            val seen = counts.getOrDefault(label, 0)
            counts[label] = seen + 1
            if (seen == 0) label else "${label}${seen + 1}"
        }
    }
}
