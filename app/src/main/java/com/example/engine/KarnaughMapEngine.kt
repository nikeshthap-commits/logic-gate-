package com.example.engine

import com.example.data.model.KMapGroup
import com.example.data.model.KMapResult

/**
 * Karnaugh Map simplification engine supporting 2, 3, and 4 variables.
 * Uses Gray-code axis ordering and a Quine-McCluskey prime implicant solver
 * with greedy essential cover selection.
 */
object KarnaughMapEngine {

    private val GRAY_1 = listOf(0, 1)
    private val GRAY_2 = listOf(0, 1, 3, 2)

    private val DEFAULT_VARS = listOf("A", "B", "C", "D")

    fun solve(
        variableCount: Int,
        minterms: Set<Int>,
        variables: List<String> = DEFAULT_VARS.take(variableCount)
    ): KMapResult {
        val n = variableCount.coerceIn(2, 4)
        val maxVal = (1 shl n) - 1
        val cleanMinterms = minterms.filter { it in 0..maxVal }.toSet()
        val vars = List(n) { variables.getOrElse(it) { DEFAULT_VARS[it] } }

        val rowBits = if (n == 4) 2 else 1
        val colBits = n - rowBits
        val rowGray = if (rowBits == 2) GRAY_2 else GRAY_1
        val colGray = if (colBits == 2) GRAY_2 else GRAY_1

        val rowLabels = rowGray.map { it.toString(2).padStart(rowBits, '0') }
        val colLabels = colGray.map { it.toString(2).padStart(colBits, '0') }

        val grid = rowGray.map { r ->
            colGray.map { c ->
                val idx = (r shl colBits) or c
                if (idx in cleanMinterms) 1 else 0
            }
        }

        // Edge cases: constant 0 or constant 1
        if (cleanMinterms.isEmpty()) {
            return KMapResult(
                variableCount = n,
                variables = vars,
                rowLabels = rowLabels,
                colLabels = colLabels,
                gridValues = grid,
                minterms = cleanMinterms,
                groups = emptyList(),
                simplifiedExpression = "0"
            )
        }
        if (cleanMinterms.size == (1 shl n)) {
            val allCells = buildSet {
                for (r in rowGray.indices) for (c in colGray.indices) add(r to c)
            }
            return KMapResult(
                variableCount = n,
                variables = vars,
                rowLabels = rowLabels,
                colLabels = colLabels,
                gridValues = grid,
                minterms = cleanMinterms,
                groups = listOf(KMapGroup(cells = allCells, term = "1", colorIndex = 0)),
                simplifiedExpression = "1"
            )
        }

        val primes = findPrimeImplicants(n, cleanMinterms)
        val selected = selectMinimalCover(cleanMinterms, primes)

        val cellCoordByMinterm = mutableMapOf<Int, Pair<Int, Int>>()
        for (ri in rowGray.indices) {
            for (ci in colGray.indices) {
                val m = (rowGray[ri] shl colBits) or colGray[ci]
                cellCoordByMinterm[m] = ri to ci
            }
        }

        val groups = selected.mapIndexed { idx, imp ->
            KMapGroup(
                cells = imp.minterms.mapNotNull { cellCoordByMinterm[it] }.toSet(),
                term = implicantToTerm(imp.pattern, vars),
                colorIndex = idx
            )
        }

        val expr = groups.joinToString(" + ") { it.term }
        return KMapResult(
            variableCount = n,
            variables = vars,
            rowLabels = rowLabels,
            colLabels = colLabels,
            gridValues = grid,
            minterms = cleanMinterms,
            groups = groups,
            simplifiedExpression = expr
        )
    }

    private data class Implicant(
        val pattern: String, // e.g. "1-0-"
        val minterms: Set<Int>
    )

    private fun findPrimeImplicants(varCount: Int, minterms: Set<Int>): List<Implicant> {
        var current = minterms.map { m ->
            Implicant(
                pattern = m.toString(2).padStart(varCount, '0'),
                minterms = setOf(m)
            )
        }.toSet()

        val primes = mutableSetOf<Implicant>()

        while (current.isNotEmpty()) {
            val used = mutableSetOf<Implicant>()
            val next = mutableSetOf<Implicant>()
            val list = current.toList()
            for (i in list.indices) {
                for (j in i + 1 until list.size) {
                    val merged = combineIfAdjacent(list[i], list[j])
                    if (merged != null) {
                        used.add(list[i])
                        used.add(list[j])
                        next.add(merged)
                    }
                }
            }
            for (imp in current) {
                if (imp !in used) primes.add(imp)
            }
            current = next
        }

        return primes.toList()
    }

    private fun combineIfAdjacent(a: Implicant, b: Implicant): Implicant? {
        var diffIdx = -1
        for (i in a.pattern.indices) {
            if (a.pattern[i] != b.pattern[i]) {
                if (a.pattern[i] == '-' || b.pattern[i] == '-') return null
                if (diffIdx != -1) return null
                diffIdx = i
            }
        }
        if (diffIdx == -1) return null
        val sb = StringBuilder(a.pattern)
        sb.setCharAt(diffIdx, '-')
        return Implicant(sb.toString(), a.minterms + b.minterms)
    }

    private fun selectMinimalCover(minterms: Set<Int>, primes: List<Implicant>): List<Implicant> {
        val uncovered = minterms.toMutableSet()
        val chosen = mutableListOf<Implicant>()

        // 1. Pick essential prime implicants
        var addedEssential = true
        while (addedEssential) {
            addedEssential = false
            for (m in uncovered.toList()) {
                val covering = primes.filter { m in it.minterms }
                if (covering.size == 1 && covering[0] !in chosen) {
                    val ess = covering[0]
                    chosen.add(ess)
                    uncovered.removeAll(ess.minterms)
                    addedEssential = true
                }
            }
        }

        // 2. Greedy cover for remaining minterms (largest group first, fewest literals)
        while (uncovered.isNotEmpty()) {
            val best = primes
                .filter { it !in chosen }
                .maxWithOrNull(compareBy(
                    { it.minterms.count { m -> m in uncovered } },
                    { it.pattern.count { ch -> ch == '-' } }
                )) ?: break
            val gain = best.minterms.count { it in uncovered }
            if (gain == 0) break
            chosen.add(best)
            uncovered.removeAll(best.minterms)
        }

        return chosen
    }

    private fun implicantToTerm(pattern: String, vars: List<String>): String {
        val sb = StringBuilder()
        pattern.forEachIndexed { i, ch ->
            when (ch) {
                '1' -> sb.append(vars[i])
                '0' -> sb.append(vars[i]).append("'")
            }
        }
        return sb.toString().ifEmpty { "1" }
    }
}
