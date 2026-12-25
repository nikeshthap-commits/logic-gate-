package com.example.engine

import com.example.data.model.CircuitDocument
import com.example.data.model.CircuitNode
import com.example.data.model.ComponentType
import com.example.data.model.FlipFlopMemory
import com.example.data.model.SimulationResult
import com.example.data.model.Wire

/**
 * Pure Kotlin iterative simulation engine.
 * - Resolves combinational DAGs in a few passes.
 * - Handles arbitrary feedback loops without freezing using bounded relaxation and cycle state detection.
 * - Flags oscillating nodes (e.g. NOT feedback / ring oscillator) and invalid SR states.
 * - Supports positive-edge-triggered D, JK, T flip-flops and active-HIGH SR latch.
 */
object SimulationEngine {

    private const val MAX_ITERATIONS = 40

    fun simulate(
        document: CircuitDocument,
        previousMemory: Map<String, FlipFlopMemory> = emptyMap(),
        previousOutputs: Map<String, List<Boolean>> = emptyMap(),
        clockHigh: Boolean = false
    ): SimulationResult {
        val nodeById = document.nodes.associateBy { it.id }
        val wiresByTarget = mutableMapOf<Pair<String, Int>, MutableList<Wire>>()
        for (wire in document.wires) {
            if (wire.fromNodeId in nodeById && wire.toNodeId in nodeById) {
                wiresByTarget.getOrPut(wire.toNodeId to wire.toPin) { mutableListOf() }.add(wire)
            }
        }

        val hasCycle = hasStructuralCycle(document)

        // Seed current outputs from previous step (or false defaults)
        val currentOutputs = mutableMapOf<String, List<Boolean>>()
        val currentMemory = mutableMapOf<String, FlipFlopMemory>()

        for (node in document.nodes) {
            val prevMem = previousMemory[node.id] ?: FlipFlopMemory()
            currentMemory[node.id] = prevMem
            val outCount = node.type.outputLabels.size
            val seed = if (node.type.isFlipFlop) {
                listOf(prevMem.q, !prevMem.q)
            } else {
                val prev = previousOutputs[node.id]
                if (prev != null && prev.size == outCount) prev else List(outCount) { false }
            }
            currentOutputs[node.id] = seed
        }

        // Track inputs per node
        val currentInputs = mutableMapOf<String, List<Boolean>>()

        fun gatherInputs(node: CircuitNode): List<Boolean> {
            return List(node.type.inputLabels.size) { pinIdx ->
                val incoming = wiresByTarget[node.id to pinIdx]
                if (incoming.isNullOrEmpty()) {
                    false
                } else {
                    // Wired-OR when multiple drivers connect to the same input pin
                    incoming.any { w ->
                        currentOutputs[w.fromNodeId]?.getOrElse(w.fromPin) { false } ?: false
                    }
                }
            }
        }

        // Keep combinational history to detect oscillations
        val seenStates = mutableMapOf<String, Int>()
        val historyOutputs = mutableListOf<Map<String, List<Boolean>>>()
        var isOscillating = false
        var cycleStartIdx = -1

        // 1. Update combinational nodes to steady state (or detect oscillation)
        for (iter in 0 until MAX_ITERATIONS) {
            val nextOutputs = mutableMapOf<String, List<Boolean>>()
            var changed = false

            for (node in document.nodes) {
                val ins = gatherInputs(node)
                currentInputs[node.id] = ins
                val newOuts = when (node.type) {
                    ComponentType.SR_FF -> {
                        val updated = LogicGates.evalSrLatch(
                            s = ins.getOrElse(0) { false },
                            r = ins.getOrElse(1) { false },
                            prev = currentMemory[node.id] ?: FlipFlopMemory()
                        )
                        currentMemory[node.id] = updated
                        listOf(updated.q, !updated.q)
                    }
                    // Edge-triggered flip-flops keep their current Q during combinational relaxation
                    ComponentType.D_FF, ComponentType.JK_FF, ComponentType.T_FF -> {
                        val mem = currentMemory[node.id] ?: FlipFlopMemory()
                        listOf(mem.q, !mem.q)
                    }
                    else -> LogicGates.evaluateCombinational(
                        type = node.type,
                        inputs = ins,
                        nodeStateValue = node.stateValue,
                        clockHigh = clockHigh
                    )
                }
                nextOutputs[node.id] = newOuts
                if (newOuts != currentOutputs[node.id]) {
                    changed = true
                }
            }

            if (!changed) {
                currentOutputs.putAll(nextOutputs)
                break
            }

            // Record snapshot signature to catch repeating loops immediately
            val signature = document.nodes.joinToString("|") { n ->
                val outs = nextOutputs[n.id].orEmpty()
                "${n.id}:" + outs.joinToString("") { if (it) "1" else "0" }
            }
            val prevSeen = seenStates[signature]
            if (prevSeen != null) {
                isOscillating = true
                cycleStartIdx = prevSeen
                currentOutputs.putAll(nextOutputs)
                break
            }
            seenStates[signature] = historyOutputs.size
            historyOutputs.add(nextOutputs.toMap())
            currentOutputs.putAll(nextOutputs)

            if (iter == MAX_ITERATIONS - 1) {
                isOscillating = true
                cycleStartIdx = (historyOutputs.size - 4).coerceAtLeast(0)
            }
        }

        // 2. Evaluate positive-edge triggered flip-flops once inputs settled
        var ffChanged = false
        for (node in document.nodes) {
            if (node.type == ComponentType.D_FF || node.type == ComponentType.JK_FF || node.type == ComponentType.T_FF) {
                val ins = gatherInputs(node)
                currentInputs[node.id] = ins
                val prevMem = previousMemory[node.id] ?: FlipFlopMemory()
                val nextMem = when (node.type) {
                    ComponentType.D_FF -> LogicGates.evalDFlipFlop(
                        d = ins.getOrElse(0) { false },
                        clk = ins.getOrElse(1) { false },
                        prev = prevMem
                    )
                    ComponentType.JK_FF -> LogicGates.evalJkFlipFlop(
                        j = ins.getOrElse(0) { false },
                        clk = ins.getOrElse(1) { false },
                        k = ins.getOrElse(2) { false },
                        prev = prevMem
                    )
                    ComponentType.T_FF -> LogicGates.evalTFlipFlop(
                        t = ins.getOrElse(0) { false },
                        clk = ins.getOrElse(1) { false },
                        prev = prevMem
                    )
                    else -> prevMem
                }
                currentMemory[node.id] = nextMem
                val nextOut = listOf(nextMem.q, !nextMem.q)
                if (nextOut != currentOutputs[node.id]) {
                    currentOutputs[node.id] = nextOut
                    ffChanged = true
                }
            }
        }

        // 3. One short propagation pass after flip-flop Q updated so LEDs/wires update instantly
        if (ffChanged) {
            repeat(6) {
                var anyChanged = false
                for (node in document.nodes) {
                    if (node.type.isFlipFlop) continue
                    val ins = gatherInputs(node)
                    currentInputs[node.id] = ins
                    val newOuts = LogicGates.evaluateCombinational(
                        type = node.type,
                        inputs = ins,
                        nodeStateValue = node.stateValue,
                        clockHigh = clockHigh
                    )
                    if (newOuts != currentOutputs[node.id]) {
                        currentOutputs[node.id] = newOuts
                        anyChanged = true
                    }
                }
                if (!anyChanged) return@repeat
            }
        }

        // Refresh final input map for outputs (LED, PROBE, 7SEG)
        for (node in document.nodes) {
            currentInputs[node.id] = gatherInputs(node)
        }

        // Identify oscillating nodes if a loop never stabilized
        val oscillatingIds = mutableSetOf<String>()
        if (isOscillating && historyOutputs.isNotEmpty() && cycleStartIdx >= 0) {
            val slice = historyOutputs.subList(cycleStartIdx, historyOutputs.size)
            for (node in document.nodes) {
                val distinctValues = slice.mapNotNull { it[node.id] }.toSet()
                if (distinctValues.size > 1) {
                    oscillatingIds.add(node.id)
                }
            }
        }

        // Compute wire values
        val wireValues = mutableMapOf<String, Boolean>()
        for (wire in document.wires) {
            wireValues[wire.id] = currentOutputs[wire.fromNodeId]?.getOrElse(wire.fromPin) { false } ?: false
        }

        val hasInvalidSr = currentMemory.values.any { it.invalidSr }
        val warningMessage = when {
            isOscillating -> {
                val count = oscillatingIds.size.coerceAtLeast(1)
                "Oscillation detected in feedback loop ($count oscillating node${if (count == 1) "" else "s"}). Simulation safely bounded."
            }
            hasInvalidSr -> "Invalid SR Latch state: S=1 and R=1 simultaneously. Reset one input."
            else -> null
        }

        return SimulationResult(
            nodeOutputs = currentOutputs,
            nodeInputs = currentInputs,
            wireValues = wireValues,
            flipFlopMemory = currentMemory,
            isOscillating = isOscillating,
            oscillatingNodeIds = oscillatingIds,
            hasFeedbackLoop = hasCycle,
            warningMessage = warningMessage
        )
    }

    /** DFS cycle detection across the directed component graph. */
    fun hasStructuralCycle(document: CircuitDocument): Boolean {
        val adj = mutableMapOf<String, MutableList<String>>()
        for (node in document.nodes) adj[node.id] = mutableListOf()
        for (wire in document.wires) {
            adj[wire.fromNodeId]?.add(wire.toNodeId)
        }

        val state = mutableMapOf<String, Int>() // 0 unvisited, 1 visiting, 2 done

        fun dfs(nodeId: String): Boolean {
            state[nodeId] = 1
            for (next in adj[nodeId].orEmpty()) {
                when (state[next] ?: 0) {
                    1 -> return true
                    0 -> if (dfs(next)) return true
                }
            }
            state[nodeId] = 2
            return false
        }

        for (node in document.nodes) {
            if ((state[node.id] ?: 0) == 0 && dfs(node.id)) return true
        }
        return false
    }
}
