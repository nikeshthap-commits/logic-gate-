package com.example.engine

import com.example.data.model.CircuitDocument
import com.example.data.model.CircuitNode
import com.example.data.model.ComponentType
import com.example.data.model.GRID_SIZE
import com.example.data.model.Wire
import java.util.UUID

/**
 * Bidirectional Boolean expression engine:
 * 1. Generate symbolic Boolean expression(s) directly from a combinational circuit.
 * 2. Parse a Boolean expression string (supporting AND, OR, NOT, XOR, NAND, NOR, parentheses,
 *    and shorthand like A'B + AB') and synthesize a laid-out CircuitDocument ready for simulation!
 */
object BooleanExpressionEngine {

    // -------------------------
    // Circuit -> Boolean Expression
    // -------------------------

    fun generateFromCircuit(document: CircuitDocument): Result<Map<String, String>> {
        if (SimulationEngine.hasStructuralCycle(document)) {
            return Result.failure(IllegalStateException("Cannot extract Boolean expression from a circuit with a feedback loop."))
        }
        val outputs = document.nodes
            .filter { it.type == ComponentType.LED || it.type == ComponentType.PROBE }
            .sortedWith(compareBy({ it.y }, { it.x }))
        if (outputs.isEmpty()) {
            return Result.failure(IllegalStateException("Add at least one LED or Probe output to generate an expression."))
        }

        val nodeById = document.nodes.associateBy { it.id }
        val wireByTarget = document.wires.associateBy { it.toNodeId to it.toPin }

        val inputNodes = document.nodes
            .filter { it.type == ComponentType.TOGGLE_SWITCH || it.type == ComponentType.PUSH_BUTTON }
            .sortedWith(compareBy({ it.y }, { it.x }))
        val inputNames = inputNodes.mapIndexed { idx, n ->
            n.label.takeIf { it.isNotBlank() && it != n.type.shortName } ?: listOf("A", "B", "C", "D", "E", "F").getOrElse(idx) { "I${idx + 1}" }
        }.let { names ->
            val seen = mutableMapOf<String, Int>()
            inputNodes.zip(names).associate { (node, raw) ->
                val c = seen.getOrDefault(raw, 0)
                seen[raw] = c + 1
                node.id to if (c == 0) raw else "${raw}${c + 1}"
            }
        }

        fun exprForPin(nodeId: String, pinIdx: Int, depth: Int): String {
            if (depth > 20) return "?"
            val node = nodeById[nodeId] ?: return "0"
            fun inExpr(i: Int): String {
                val w = wireByTarget[nodeId to i] ?: return "0"
                return exprForPin(w.fromNodeId, w.fromPin, depth + 1)
            }
            return when (node.type) {
                ComponentType.TOGGLE_SWITCH, ComponentType.PUSH_BUTTON -> inputNames[node.id] ?: node.label
                ComponentType.CLOCK -> "CLK"
                ComponentType.CONST_ZERO -> "0"
                ComponentType.CONST_ONE -> "1"
                ComponentType.BUFFER -> inExpr(0)
                ComponentType.NOT -> {
                    val x = inExpr(0)
                    if (x.length == 1) "$x'" else "($x)'"
                }
                ComponentType.AND -> "(${inExpr(0)} · ${inExpr(1)})"
                ComponentType.OR -> "(${inExpr(0)} + ${inExpr(1)})"
                ComponentType.NAND -> "(${inExpr(0)} · ${inExpr(1)})'"
                ComponentType.NOR -> "(${inExpr(0)} + ${inExpr(1)})'"
                ComponentType.XOR -> "(${inExpr(0)} ⊕ ${inExpr(1)})"
                ComponentType.XNOR -> "(${inExpr(0)} ⊕ ${inExpr(1)})'"
                ComponentType.HALF_ADDER -> if (pinIdx == 0) "(${inExpr(0)} ⊕ ${inExpr(1)})" else "(${inExpr(0)} · ${inExpr(1)})"
                ComponentType.FULL_ADDER -> if (pinIdx == 0) "(${inExpr(0)} ⊕ ${inExpr(1)} ⊕ ${inExpr(2)})" else "Cout(${inExpr(0)},${inExpr(1)},${inExpr(2)})"
                ComponentType.MUX_2TO1 -> "MUX(${inExpr(0)},${inExpr(1)}; S=${inExpr(2)})"
                ComponentType.DECODER_2TO4 -> "DEC_Y$pinIdx(${inExpr(0)},${inExpr(1)})"
                ComponentType.SR_FF, ComponentType.D_FF, ComponentType.JK_FF, ComponentType.T_FF ->
                    if (pinIdx == 0) "Q(${node.type.shortName})" else "Q'(${node.type.shortName})"
                ComponentType.LED, ComponentType.PROBE, ComponentType.SEVEN_SEGMENT -> inExpr(0)
            }
        }

        val result = linkedMapOf<String, String>()
        outputs.forEachIndexed { idx, out ->
            val label = out.label.takeIf { it.isNotBlank() && it != out.type.shortName }
                ?: if (outputs.size == 1) "Y" else "Y${idx + 1}"
            val raw = exprForPin(out.id, 0, 0).stripOuterParens()
            result[label] = raw
        }
        return Result.success(result)
    }

    private fun String.stripOuterParens(): String {
        var s = trim()
        while (s.startsWith("(") && s.endsWith(")")) {
            var depth = 0
            var wrapsAll = true
            for (i in s.indices) {
                when (s[i]) {
                    '(' -> depth++
                    ')' -> depth--
                }
                if (depth == 0 && i < s.lastIndex) {
                    wrapsAll = false
                    break
                }
            }
            if (wrapsAll) s = s.substring(1, s.lastIndex).trim() else break
        }
        return s
    }

    // -------------------------
    // Boolean Expression -> Circuit
    // -------------------------

    private sealed class Token {
        data class Ident(val name: String) : Token()
        data class Const(val value: Boolean) : Token()
        data object LParen : Token()
        data object RParen : Token()
        data object Not : Token()
        data object PostNot : Token()
        data object And : Token()
        data object Or : Token()
        data object Xor : Token()
    }

    private sealed class ExprAst {
        data class Var(val name: String) : ExprAst()
        data class Const(val value: Boolean) : ExprAst()
        data class Not(val child: ExprAst) : ExprAst()
        data class BinOp(val op: ComponentType, val left: ExprAst, val right: ExprAst) : ExprAst()
    }

    fun buildCircuitFromExpression(rawExpression: String): Result<CircuitDocument> {
        val cleaned = rawExpression.trim()
        if (cleaned.isEmpty()) {
            return Result.failure(IllegalArgumentException("Enter a Boolean expression like A·B + A'·C or (A + B) XOR C."))
        }
        return runCatching {
            val tokens = insertImplicitAnd(tokenize(cleaned))
            val parser = Parser(tokens)
            val ast = parser.parseExpression()
            if (!parser.isAtEnd()) {
                throw IllegalArgumentException("Unexpected token near the end of expression.")
            }
            synthesizeCircuit(cleaned, ast)
        }
    }

    private fun tokenize(input: String): List<Token> {
        val tokens = mutableListOf<Token>()
        var i = 0
        while (i < input.length) {
            val ch = input[i]
            when {
                ch.isWhitespace() -> i++
                ch == '(' -> { tokens.add(Token.LParen); i++ }
                ch == ')' -> { tokens.add(Token.RParen); i++ }
                ch == '\'' -> { tokens.add(Token.PostNot); i++ }
                ch == '!' || ch == '~' || ch == '¬' -> { tokens.add(Token.Not); i++ }
                ch == '&' || ch == '·' || ch == '.' || ch == '*' || ch == '∧' -> { tokens.add(Token.And); i++ }
                ch == '|' || ch == '+' || ch == '∨' -> { tokens.add(Token.Or); i++ }
                ch == '^' || ch == '⊕' -> { tokens.add(Token.Xor); i++ }
                ch == '0' -> { tokens.add(Token.Const(false)); i++ }
                ch == '1' -> { tokens.add(Token.Const(true)); i++ }
                ch.isLetter() -> {
                    val start = i
                    while (i < input.length && (input[i].isLetterOrDigit() || input[i] == '_')) i++
                    val word = input.substring(start, i)
                    when (word.uppercase()) {
                        "AND" -> tokens.add(Token.And)
                        "OR" -> tokens.add(Token.Or)
                        "XOR" -> tokens.add(Token.Xor)
                        "NOT" -> tokens.add(Token.Not)
                        else -> {
                            // Split concatenated single-letter variables like "AB" -> A, B
                            if (word.length > 1 && word.all { it.isLetter() }) {
                                for (c in word) tokens.add(Token.Ident(c.uppercase()))
                            } else {
                                tokens.add(Token.Ident(word.uppercase()))
                            }
                        }
                    }
                }
                else -> throw IllegalArgumentException("Unsupported symbol '$ch'. Use A-Z, +, ·, &, |, ^, ', !, ~, NOT, AND, OR, XOR.")
            }
        }
        return tokens
    }

    private fun insertImplicitAnd(raw: List<Token>): List<Token> {
        val out = mutableListOf<Token>()
        for (i in raw.indices) {
            val t = raw[i]
            if (out.isNotEmpty()) {
                val prev = out.last()
                val prevEndsValue = prev is Token.Ident || prev is Token.Const || prev is Token.RParen || prev is Token.PostNot
                val nextStartsValue = t is Token.Ident || t is Token.Const || t is Token.LParen || t is Token.Not
                if (prevEndsValue && nextStartsValue) {
                    out.add(Token.And)
                }
            }
            out.add(t)
        }
        return out
    }

    private class Parser(private val tokens: List<Token>) {
        private var pos = 0

        fun isAtEnd(): Boolean = pos >= tokens.size
        private fun peek(): Token? = tokens.getOrNull(pos)
        private fun advance(): Token = tokens[pos++]

        fun parseExpression(): ExprAst = parseOr()

        private fun parseOr(): ExprAst {
            var left = parseXor()
            while (peek() is Token.Or) {
                advance()
                val right = parseXor()
                left = ExprAst.BinOp(ComponentType.OR, left, right)
            }
            return left
        }

        private fun parseXor(): ExprAst {
            var left = parseAnd()
            while (peek() is Token.Xor) {
                advance()
                val right = parseAnd()
                left = ExprAst.BinOp(ComponentType.XOR, left, right)
            }
            return left
        }

        private fun parseAnd(): ExprAst {
            var left = parseNot()
            while (peek() is Token.And) {
                advance()
                val right = parseNot()
                left = ExprAst.BinOp(ComponentType.AND, left, right)
            }
            return left
        }

        private fun parseNot(): ExprAst {
            return if (peek() is Token.Not) {
                advance()
                ExprAst.Not(parseNot())
            } else {
                parsePostfix()
            }
        }

        private fun parsePostfix(): ExprAst {
            var expr = parsePrimary()
            while (peek() is Token.PostNot) {
                advance()
                expr = ExprAst.Not(expr)
            }
            return expr
        }

        private fun parsePrimary(): ExprAst {
            val t = peek() ?: throw IllegalArgumentException("Unexpected end of expression.")
            return when (t) {
                is Token.Ident -> { advance(); ExprAst.Var(t.name) }
                is Token.Const -> { advance(); ExprAst.Const(t.value) }
                is Token.LParen -> {
                    advance()
                    val inner = parseExpression()
                    if (peek() !is Token.RParen) {
                        throw IllegalArgumentException("Missing closing parenthesis ')'.")
                    }
                    advance()
                    inner
                }
                else -> throw IllegalArgumentException("Unexpected token in expression.")
            }
        }
    }

    private fun synthesizeCircuit(title: String, root: ExprAst): CircuitDocument {
        val vars = linkedSetOf<String>()
        fun collectVars(e: ExprAst) {
            when (e) {
                is ExprAst.Var -> vars.add(e.name)
                is ExprAst.Not -> collectVars(e.child)
                is ExprAst.BinOp -> { collectVars(e.left); collectVars(e.right) }
                is ExprAst.Const -> Unit
            }
        }
        collectVars(root)

        val nodes = mutableListOf<CircuitNode>()
        val wires = mutableListOf<Wire>()
        var idCounter = 1
        fun nextId(prefix: String): String = "${prefix}_${idCounter++}"

        val varNodeMap = mutableMapOf<String, String>()
        vars.sorted().forEachIndexed { idx, name ->
            val id = nextId("in")
            varNodeMap[name] = id
            nodes.add(
                CircuitNode(
                    id = id,
                    type = ComponentType.TOGGLE_SWITCH,
                    x = GRID_SIZE * 2,
                    y = GRID_SIZE * (3 + idx * 4),
                    label = name
                )
            )
        }

        val depthCounts = mutableMapOf<Int, Int>()

        fun emit(ast: ExprAst): Pair<String, Int> {
            return when (ast) {
                is ExprAst.Var -> Pair(varNodeMap.getValue(ast.name), 0)
                is ExprAst.Const -> {
                    val id = nextId("const")
                    val row = depthCounts.getOrDefault(0, vars.size)
                    depthCounts[0] = row + 1
                    nodes.add(
                        CircuitNode(
                            id = id,
                            type = if (ast.value) ComponentType.CONST_ONE else ComponentType.CONST_ZERO,
                            x = GRID_SIZE * 2,
                            y = GRID_SIZE * (3 + row * 4),
                            label = if (ast.value) "1" else "0"
                        )
                    )
                    Pair(id, 0)
                }
                is ExprAst.Not -> {
                    val (childId, d) = emit(ast.child)
                    val myDepth = d + 1
                    val row = depthCounts.getOrDefault(myDepth, 0)
                    depthCounts[myDepth] = row + 1
                    val id = nextId("not")
                    nodes.add(
                        CircuitNode(
                            id = id,
                            type = ComponentType.NOT,
                            x = GRID_SIZE * (2 + myDepth * 7),
                            y = GRID_SIZE * (3 + row * 4),
                            label = "NOT"
                        )
                    )
                    wires.add(Wire(nextId("w"), childId, 0, id, 0))
                    Pair(id, myDepth)
                }
                is ExprAst.BinOp -> {
                    val (leftId, dl) = emit(ast.left)
                    val (rightId, dr) = emit(ast.right)
                    val myDepth = maxOf(dl, dr) + 1
                    val row = depthCounts.getOrDefault(myDepth, 0)
                    depthCounts[myDepth] = row + 1
                    val id = nextId(ast.op.shortName.lowercase())
                    nodes.add(
                        CircuitNode(
                            id = id,
                            type = ast.op,
                            x = GRID_SIZE * (2 + myDepth * 7),
                            y = GRID_SIZE * (3 + row * 4),
                            label = ast.op.shortName
                        )
                    )
                    wires.add(Wire(nextId("w"), leftId, 0, id, 0))
                    wires.add(Wire(nextId("w"), rightId, 0, id, 1))
                    Pair(id, myDepth)
                }
            }
        }

        val (rootId, maxDepth) = emit(root)
        val ledId = nextId("out")
        nodes.add(
            CircuitNode(
                id = ledId,
                type = ComponentType.LED,
                x = GRID_SIZE * (2 + (maxDepth + 1) * 7),
                y = GRID_SIZE * 5,
                label = "Y"
            )
        )
        wires.add(Wire(nextId("w"), rootId, 0, ledId, 0))

        return CircuitDocument(
            id = "expr_${UUID.randomUUID().toString().take(8)}",
            name = title.take(28),
            description = "Generated from expression: $title",
            nodes = nodes.map { it.snapped() },
            wires = wires
        )
    }
}
