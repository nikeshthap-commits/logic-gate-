package com.example.export

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RectF
import android.graphics.Typeface
import android.net.Uri
import androidx.core.content.FileProvider
import com.example.data.model.CircuitDocument
import com.example.data.model.CircuitNode
import com.example.data.model.ComponentType
import com.example.data.model.GRID_SIZE
import com.example.data.model.SimulationResult
import com.example.engine.LogicGates
import java.io.File
import java.io.FileOutputStream
import kotlin.math.max
import kotlin.math.min

/**
 * Offline PNG schematic renderer + FileProvider share URI helper.
 * Draws crisp ANSI/IEEE symbols, HIGH/LOW wire colors, dot grid, header, and creator credit.
 */
object CircuitPngExporter {

    fun exportToCacheUri(
        context: Context,
        document: CircuitDocument,
        simulation: SimulationResult,
        darkTheme: Boolean
    ): Result<Uri> = runCatching {
        val bitmap = renderCircuitBitmap(document, simulation, darkTheme)
        val exportDir = File(context.cacheDir, "exports").apply { mkdirs() }
        val safeName = document.name.replace(Regex("[^a-zA-Z0-9_-]"), "_").take(32).ifBlank { "circuit" }
        val file = File(exportDir, "${safeName}.png")
        FileOutputStream(file).use { out ->
            bitmap.compress(Bitmap.CompressFormat.PNG, 100, out)
        }
        bitmap.recycle()
        FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
    }

    fun exportJsonToCacheUri(
        context: Context,
        fileName: String,
        jsonContent: String
    ): Result<Uri> = runCatching {
        val exportDir = File(context.cacheDir, "exports").apply { mkdirs() }
        val safeName = fileName.replace(Regex("[^a-zA-Z0-9_-]"), "_").take(32).ifBlank { "circuit" }
        val file = File(exportDir, "${safeName}.json")
        file.writeText(jsonContent)
        FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
    }

    private fun renderCircuitBitmap(
        document: CircuitDocument,
        simulation: SimulationResult,
        darkTheme: Boolean
    ): Bitmap {
        val scale = 2.5f
        val pad = 64f
        val headerH = 88f
        val footerH = 44f

        val minX = document.nodes.minOfOrNull { it.x } ?: 0f
        val minY = document.nodes.minOfOrNull { it.y } ?: 0f
        val maxX = document.nodes.maxOfOrNull { it.x + it.width } ?: 320f
        val maxY = document.nodes.maxOfOrNull { it.y + it.height } ?: 240f

        val logicalW = max(460f, (maxX - minX) + pad * 2)
        val logicalH = max(320f, (maxY - minY) + pad * 2 + headerH + footerH)
        val bmpW = (logicalW * scale).toInt().coerceAtMost(2400)
        val bmpH = (logicalH * scale).toInt().coerceAtMost(2400)

        val bitmap = Bitmap.createBitmap(bmpW, bmpH, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)
        val actualScale = min(bmpW / logicalW, bmpH / logicalH)
        canvas.scale(actualScale, actualScale)

        val bg = if (darkTheme) Color.parseColor("#0B0F17") else Color.parseColor("#F4F7FB")
        val dot = if (darkTheme) Color.parseColor("#243247") else Color.parseColor("#CBD5E1")
        val ink = if (darkTheme) Color.parseColor("#E8EEF7") else Color.parseColor("#0F172A")
        val muted = if (darkTheme) Color.parseColor("#8FA1B9") else Color.parseColor("#475569")
        val body = if (darkTheme) Color.parseColor("#1B2434") else Color.WHITE
        val high = if (darkTheme) Color.parseColor("#00E676") else Color.parseColor("#059669")
        val low = if (darkTheme) Color.parseColor("#4E5D73") else Color.parseColor("#94A3B8")
        val accent = if (darkTheme) Color.parseColor("#22D3EE") else Color.parseColor("#0284C7")
        val err = if (darkTheme) Color.parseColor("#FF5252") else Color.parseColor("#DC2626")

        canvas.drawColor(bg)

        // Subtle dot grid
        val dotPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = dot }
        var gx = 12f
        while (gx < logicalW) {
            var gy = 12f
            while (gy < logicalH) {
                canvas.drawCircle(gx, gy, 1.3f, dotPaint)
                gy += GRID_SIZE
            }
            gx += GRID_SIZE
        }

        // Header
        val titlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = ink
            textSize = 20f
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
        }
        val subPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = muted
            textSize = 11f
            typeface = Typeface.MONOSPACE
        }
        canvas.drawText(document.name, 28f, 36f, titlePaint)
        canvas.drawText(
            "GateLab • ${document.nodes.size} components • ${document.wires.size} wires",
            28f, 56f, subPaint
        )
        val divPaint = Paint().apply { color = dot; strokeWidth = 1.5f }
        canvas.drawLine(24f, 68f, logicalW - 24f, 68f, divPaint)

        // Translate to circuit space
        canvas.save()
        canvas.translate(pad - minX, headerH + pad * 0.6f - minY)

        val nodeById = document.nodes.associateBy { it.id }

        // Draw wires
        val wirePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeWidth = 3f
            strokeCap = Paint.Cap.ROUND
        }
        for (w in document.wires) {
            val fromNode = nodeById[w.fromNodeId] ?: continue
            val toNode = nodeById[w.toNodeId] ?: continue
            val p1 = fromNode.outputPinPosition(w.fromPin)
            val p2 = toNode.inputPinPosition(w.toPin)
            val isHigh = simulation.wireValues[w.id] ?: false
            wirePaint.color = if (isHigh) high else low
            val dx = max(28f, kotlin.math.abs(p2.x - p1.x) * 0.48f)
            val path = Path().apply {
                moveTo(p1.x, p1.y)
                cubicTo(p1.x + dx, p1.y, p2.x - dx, p2.y, p2.x, p2.y)
            }
            canvas.drawPath(path, wirePaint)
        }

        // Draw nodes
        val fillPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.FILL }
        val strokePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeWidth = 2.2f
            strokeJoin = Paint.Join.ROUND
            strokeCap = Paint.Cap.ROUND
        }
        val labelPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = ink
            textSize = 10f
            textAlign = Paint.Align.CENTER
            typeface = Typeface.create(Typeface.MONOSPACE, Typeface.BOLD)
        }

        for (node in document.nodes) {
            val isOsc = node.id in simulation.oscillatingNodeIds
            val outs = simulation.nodeOutputs[node.id].orEmpty()
            val ins = simulation.nodeInputs[node.id].orEmpty()
            val strokeColor = if (isOsc) err else ink

            drawNode(canvas, node, ins, outs, body, strokeColor, high, low, accent, fillPaint, strokePaint, labelPaint)
        }

        canvas.restore()

        // Footer credit
        val footPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = muted
            textSize = 10f
            textAlign = Paint.Align.RIGHT
            typeface = Typeface.MONOSPACE
        }
        canvas.drawText("Created by Nikesh Thapamagar  •  GateLab Offline", logicalW - 24f, logicalH - 18f, footPaint)

        return bitmap
    }

    private fun drawNode(
        canvas: Canvas,
        node: CircuitNode,
        ins: List<Boolean>,
        outs: List<Boolean>,
        bodyColor: Int,
        strokeColor: Int,
        highColor: Int,
        lowColor: Int,
        accentColor: Int,
        fillPaint: Paint,
        strokePaint: Paint,
        labelPaint: Paint
    ) {
        val l = node.x
        val t = node.y
        val r = node.x + node.width
        val b = node.y + node.height
        val cx = (l + r) / 2f
        val cy = (t + b) / 2f

        strokePaint.color = strokeColor
        fillPaint.color = bodyColor

        when (node.type) {
            ComponentType.AND, ComponentType.NAND -> {
                val bubble = node.type == ComponentType.NAND
                val rightEdge = if (bubble) r - 18f else r - 10f
                val bodyL = l + 10f
                val bodyMid = bodyL + (rightEdge - bodyL) * 0.45f
                val path = Path().apply {
                    moveTo(bodyL, t + 6f)
                    lineTo(bodyMid, t + 6f)
                    arcTo(RectF(bodyMid - (rightEdge - bodyMid), t + 6f, rightEdge, b - 6f), -90f, 180f, false)
                    lineTo(bodyL, b - 6f)
                    close()
                }
                canvas.drawPath(path, fillPaint)
                canvas.drawPath(path, strokePaint)
                if (bubble) {
                    canvas.drawCircle(rightEdge + 4.5f, cy, 4.5f, fillPaint)
                    canvas.drawCircle(rightEdge + 4.5f, cy, 4.5f, strokePaint)
                }
                canvas.drawLine(l, node.inputPinPosition(0).y, bodyL, node.inputPinPosition(0).y, strokePaint)
                canvas.drawLine(l, node.inputPinPosition(1).y, bodyL, node.inputPinPosition(1).y, strokePaint)
                canvas.drawLine(if (bubble) rightEdge + 9f else rightEdge, cy, r, cy, strokePaint)
            }
            ComponentType.OR, ComponentType.NOR, ComponentType.XOR, ComponentType.XNOR -> {
                val isXor = node.type == ComponentType.XOR || node.type == ComponentType.XNOR
                val bubble = node.type == ComponentType.NOR || node.type == ComponentType.XNOR
                val bodyL = l + (if (isXor) 16f else 10f)
                val rightEdge = if (bubble) r - 18f else r - 10f
                val path = Path().apply {
                    moveTo(bodyL, t + 6f)
                    quadTo(bodyL + (rightEdge - bodyL) * 0.65f, t + 6f, rightEdge, cy)
                    quadTo(bodyL + (rightEdge - bodyL) * 0.65f, b - 6f, bodyL, b - 6f)
                    quadTo(bodyL + 14f, cy, bodyL, t + 6f)
                    close()
                }
                canvas.drawPath(path, fillPaint)
                canvas.drawPath(path, strokePaint)
                if (isXor) {
                    val xPath = Path().apply {
                        moveTo(bodyL - 6f, t + 6f)
                        quadTo(bodyL + 8f, cy, bodyL - 6f, b - 6f)
                    }
                    canvas.drawPath(xPath, strokePaint)
                }
                if (bubble) {
                    canvas.drawCircle(rightEdge + 4.5f, cy, 4.5f, fillPaint)
                    canvas.drawCircle(rightEdge + 4.5f, cy, 4.5f, strokePaint)
                }
                canvas.drawLine(l, node.inputPinPosition(0).y, bodyL + 5f, node.inputPinPosition(0).y, strokePaint)
                canvas.drawLine(l, node.inputPinPosition(1).y, bodyL + 5f, node.inputPinPosition(1).y, strokePaint)
                canvas.drawLine(if (bubble) rightEdge + 9f else rightEdge, cy, r, cy, strokePaint)
            }
            ComponentType.NOT, ComponentType.BUFFER -> {
                val bubble = node.type == ComponentType.NOT
                val bodyL = l + 12f
                val tipX = if (bubble) r - 20f else r - 12f
                val path = Path().apply {
                    moveTo(bodyL, t + 6f)
                    lineTo(tipX, cy)
                    lineTo(bodyL, b - 6f)
                    close()
                }
                canvas.drawPath(path, fillPaint)
                canvas.drawPath(path, strokePaint)
                if (bubble) {
                    canvas.drawCircle(tipX + 4.5f, cy, 4.5f, fillPaint)
                    canvas.drawCircle(tipX + 4.5f, cy, 4.5f, strokePaint)
                }
                canvas.drawLine(l, cy, bodyL, cy, strokePaint)
                canvas.drawLine(if (bubble) tipX + 9f else tipX, cy, r, cy, strokePaint)
            }
            ComponentType.LED -> {
                val isOn = ins.getOrElse(0) { false }
                fillPaint.color = if (isOn) highColor else bodyColor
                canvas.drawCircle(cx + 4f, cy, 16f, fillPaint)
                canvas.drawCircle(cx + 4f, cy, 16f, strokePaint)
                canvas.drawLine(l, cy, cx - 12f, cy, strokePaint)
            }
            ComponentType.SEVEN_SEGMENT -> {
                val rect = RectF(l + 10f, t + 4f, r - 6f, b - 4f)
                canvas.drawRoundRect(rect, 8f, 8f, fillPaint)
                canvas.drawRoundRect(rect, 8f, 8f, strokePaint)
                val digit = LogicGates.decode4Bit(ins)
                labelPaint.textSize = 36f
                labelPaint.color = highColor
                canvas.drawText(digit.toString(16).uppercase(), rect.centerX(), rect.centerY() + 13f, labelPaint)
                labelPaint.textSize = 10f
                labelPaint.color = strokeColor
            }
            else -> {
                val rect = RectF(l + 6f, t + 4f, r - 6f, b - 4f)
                val active = outs.getOrElse(0) { false }
                if (node.type.isInput && active) {
                    fillPaint.color = accentColor
                }
                canvas.drawRoundRect(rect, 8f, 8f, fillPaint)
                canvas.drawRoundRect(rect, 8f, 8f, strokePaint)
                labelPaint.color = if (node.type.isInput && active) Color.BLACK else strokeColor
                canvas.drawText(node.type.shortName, cx, cy + 4f, labelPaint)
            }
        }

        // Draw pin dots
        node.type.inputLabels.forEachIndexed { idx, _ ->
            val p = node.inputPinPosition(idx)
            fillPaint.color = if (ins.getOrElse(idx) { false }) highColor else lowColor
            canvas.drawCircle(p.x, p.y, 4f, fillPaint)
        }
        node.type.outputLabels.forEachIndexed { idx, _ ->
            val p = node.outputPinPosition(idx)
            fillPaint.color = if (outs.getOrElse(idx) { false }) highColor else lowColor
            canvas.drawCircle(p.x, p.y, 4f, fillPaint)
        }

        // Node label beneath
        labelPaint.color = strokeColor
        labelPaint.textSize = 9.5f
        canvas.drawText(node.label, cx, b + 13f, labelPaint)
    }
}
