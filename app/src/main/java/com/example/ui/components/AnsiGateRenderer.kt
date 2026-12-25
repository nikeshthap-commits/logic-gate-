package com.example.ui.components

import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Fill
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.text.TextMeasurer
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import com.example.data.model.CircuitNode
import com.example.data.model.ComponentType
import com.example.engine.LogicGates
import com.example.ui.theme.LogicColors
import com.example.ui.theme.MonoFontFamily

/**
 * Shared standard ANSI/IEEE logic symbol renderer for Canvas, Palette previews, and Learn cards.
 */
object AnsiGateRenderer {

    fun DrawScope.drawAnsiSymbol(
        type: ComponentType,
        width: Float,
        height: Float,
        bodyColor: Color,
        strokeColor: Color,
        highColor: Color,
        lowColor: Color,
        accentColor: Color,
        inputs: List<Boolean> = emptyList(),
        outputs: List<Boolean> = emptyList(),
        strokeWidth: Float = 2.6f,
        textMeasurer: TextMeasurer? = null,
        drawLeads: Boolean = true,
        isOscillating: Boolean = false,
        errorColor: Color = Color.Red
    ) {
        val activeStroke = if (isOscillating) errorColor else strokeColor
        val stroke = Stroke(width = strokeWidth, cap = StrokeCap.Round, join = StrokeJoin.Round)
        val cy = height / 2f

        when (type) {
            ComponentType.AND, ComponentType.NAND -> {
                val hasBubble = type == ComponentType.NAND
                val bodyL = width * 0.14f
                val bodyR = if (hasBubble) width * 0.77f else width * 0.86f
                val arcMid = bodyL + (bodyR - bodyL) * 0.45f
                val path = Path().apply {
                    moveTo(bodyL, height * 0.12f)
                    lineTo(arcMid, height * 0.12f)
                    arcTo(
                        rect = Rect(arcMid - (bodyR - arcMid), height * 0.12f, bodyR, height * 0.88f),
                        startAngleDegrees = -90f,
                        sweepAngleDegrees = 180f,
                        forceMoveTo = false
                    )
                    lineTo(bodyL, height * 0.88f)
                    close()
                }
                drawPath(path, bodyColor, style = Fill)
                drawPath(path, activeStroke, style = stroke)
                if (hasBubble) {
                    val br = height * 0.085f
                    drawCircle(bodyColor, radius = br, center = Offset(bodyR + br, cy))
                    drawCircle(activeStroke, radius = br, center = Offset(bodyR + br, cy), style = stroke)
                }
                if (drawLeads) {
                    val p0 = height / 3f
                    val p1 = height * 2f / 3f
                    drawLine(if (inputs.getOrElse(0) { false }) highColor else activeStroke, Offset(0f, p0), Offset(bodyL, p0), strokeWidth)
                    drawLine(if (inputs.getOrElse(1) { false }) highColor else activeStroke, Offset(0f, p1), Offset(bodyL, p1), strokeWidth)
                    val outStart = if (hasBubble) bodyR + height * 0.17f else bodyR
                    drawLine(if (outputs.getOrElse(0) { false }) highColor else activeStroke, Offset(outStart, cy), Offset(width, cy), strokeWidth)
                }
            }

            ComponentType.OR, ComponentType.NOR, ComponentType.XOR, ComponentType.XNOR -> {
                val isXor = type == ComponentType.XOR || type == ComponentType.XNOR
                val hasBubble = type == ComponentType.NOR || type == ComponentType.XNOR
                val bodyL = width * if (isXor) 0.20f else 0.13f
                val bodyR = if (hasBubble) width * 0.77f else width * 0.86f
                val path = Path().apply {
                    moveTo(bodyL, height * 0.12f)
                    quadraticTo(bodyL + (bodyR - bodyL) * 0.65f, height * 0.12f, bodyR, cy)
                    quadraticTo(bodyL + (bodyR - bodyL) * 0.65f, height * 0.88f, bodyL, height * 0.88f)
                    quadraticTo(bodyL + width * 0.13f, cy, bodyL, height * 0.12f)
                    close()
                }
                drawPath(path, bodyColor, style = Fill)
                drawPath(path, activeStroke, style = stroke)
                if (isXor) {
                    val arc = Path().apply {
                        moveTo(bodyL - width * 0.08f, height * 0.12f)
                        quadraticTo(bodyL + width * 0.05f, cy, bodyL - width * 0.08f, height * 0.88f)
                    }
                    drawPath(arc, activeStroke, style = stroke)
                }
                if (hasBubble) {
                    val br = height * 0.085f
                    drawCircle(bodyColor, radius = br, center = Offset(bodyR + br, cy))
                    drawCircle(activeStroke, radius = br, center = Offset(bodyR + br, cy), style = stroke)
                }
                if (drawLeads) {
                    val p0 = height / 3f
                    val p1 = height * 2f / 3f
                    val leadEnd = bodyL + width * 0.04f
                    drawLine(if (inputs.getOrElse(0) { false }) highColor else activeStroke, Offset(0f, p0), Offset(leadEnd, p0), strokeWidth)
                    drawLine(if (inputs.getOrElse(1) { false }) highColor else activeStroke, Offset(0f, p1), Offset(leadEnd, p1), strokeWidth)
                    val outStart = if (hasBubble) bodyR + height * 0.17f else bodyR
                    drawLine(if (outputs.getOrElse(0) { false }) highColor else activeStroke, Offset(outStart, cy), Offset(width, cy), strokeWidth)
                }
            }

            ComponentType.NOT, ComponentType.BUFFER -> {
                val hasBubble = type == ComponentType.NOT
                val bodyL = width * 0.16f
                val tipX = if (hasBubble) width * 0.72f else width * 0.84f
                val path = Path().apply {
                    moveTo(bodyL, height * 0.14f)
                    lineTo(tipX, cy)
                    lineTo(bodyL, height * 0.86f)
                    close()
                }
                drawPath(path, bodyColor, style = Fill)
                drawPath(path, activeStroke, style = stroke)
                if (hasBubble) {
                    val br = height * 0.095f
                    drawCircle(bodyColor, radius = br, center = Offset(tipX + br, cy))
                    drawCircle(activeStroke, radius = br, center = Offset(tipX + br, cy), style = stroke)
                }
                if (drawLeads) {
                    drawLine(if (inputs.getOrElse(0) { false }) highColor else activeStroke, Offset(0f, cy), Offset(bodyL, cy), strokeWidth)
                    val outStart = if (hasBubble) tipX + height * 0.19f else tipX
                    drawLine(if (outputs.getOrElse(0) { false }) highColor else activeStroke, Offset(outStart, cy), Offset(width, cy), strokeWidth)
                }
            }

            ComponentType.TOGGLE_SWITCH -> {
                val on = outputs.getOrElse(0) { false }
                val r = Rect(width * 0.08f, height * 0.14f, width * 0.88f, height * 0.86f)
                drawRoundRect(
                    color = if (on) highColor.copy(alpha = 0.22f) else bodyColor,
                    topLeft = r.topLeft,
                    size = r.size,
                    cornerRadius = CornerRadius(height * 0.36f, height * 0.36f)
                )
                drawRoundRect(
                    color = if (on) highColor else activeStroke,
                    topLeft = r.topLeft,
                    size = r.size,
                    cornerRadius = CornerRadius(height * 0.36f, height * 0.36f),
                    style = stroke
                )
                val knobX = if (on) r.right - height * 0.24f else r.left + height * 0.24f
                drawCircle(
                    color = if (on) highColor else lowColor,
                    radius = height * 0.19f,
                    center = Offset(knobX, cy)
                )
                if (drawLeads) {
                    drawLine(if (on) highColor else activeStroke, Offset(r.right, cy), Offset(width, cy), strokeWidth)
                }
            }

            ComponentType.PUSH_BUTTON -> {
                val on = outputs.getOrElse(0) { false }
                val r = Rect(width * 0.08f, height * 0.12f, width * 0.88f, height * 0.88f)
                drawRoundRect(bodyColor, r.topLeft, r.size, CornerRadius(10f, 10f))
                drawRoundRect(if (on) highColor else activeStroke, r.topLeft, r.size, CornerRadius(10f, 10f), style = stroke)
                drawCircle(if (on) highColor else accentColor.copy(alpha = 0.85f), radius = height * 0.22f, center = Offset(r.center.x, cy))
                if (drawLeads) {
                    drawLine(if (on) highColor else activeStroke, Offset(r.right, cy), Offset(width, cy), strokeWidth)
                }
            }

            ComponentType.CLOCK -> {
                val on = outputs.getOrElse(0) { false }
                val r = Rect(width * 0.06f, height * 0.12f, width * 0.88f, height * 0.88f)
                drawRoundRect(if (on) accentColor.copy(alpha = 0.18f) else bodyColor, r.topLeft, r.size, CornerRadius(8f, 8f))
                drawRoundRect(if (on) highColor else activeStroke, r.topLeft, r.size, CornerRadius(8f, 8f), style = stroke)
                val wave = Path().apply {
                    val wl = r.left + 9f
                    val wr = r.right - 9f
                    val wyTop = cy - height * 0.18f
                    val wyBot = cy + height * 0.18f
                    val step = (wr - wl) / 4f
                    moveTo(wl, wyBot)
                    lineTo(wl, wyTop)
                    lineTo(wl + step, wyTop)
                    lineTo(wl + step, wyBot)
                    lineTo(wl + step * 2, wyBot)
                    lineTo(wl + step * 2, wyTop)
                    lineTo(wl + step * 3, wyTop)
                    lineTo(wl + step * 3, wyBot)
                    lineTo(wr, wyBot)
                }
                drawPath(wave, if (on) highColor else accentColor, style = Stroke(width = strokeWidth * 0.85f))
                if (drawLeads) {
                    drawLine(if (on) highColor else activeStroke, Offset(r.right, cy), Offset(width, cy), strokeWidth)
                }
            }

            ComponentType.CONST_ZERO, ComponentType.CONST_ONE -> {
                val on = type == ComponentType.CONST_ONE
                val r = Rect(width * 0.08f, height * 0.12f, width * 0.84f, height * 0.88f)
                drawRoundRect(if (on) highColor.copy(alpha = 0.2f) else bodyColor, r.topLeft, r.size, CornerRadius(8f, 8f))
                drawRoundRect(if (on) highColor else lowColor, r.topLeft, r.size, CornerRadius(8f, 8f), style = stroke)
                if (textMeasurer != null) {
                    val m = textMeasurer.measure(
                        if (on) "1" else "0",
                        TextStyle(fontFamily = MonoFontFamily, fontWeight = FontWeight.Bold, fontSize = 15.sp, color = if (on) highColor else activeStroke)
                    )
                    drawText(m, topLeft = Offset(r.center.x - m.size.width / 2f, cy - m.size.height / 2f))
                }
                if (drawLeads) {
                    drawLine(if (on) highColor else activeStroke, Offset(r.right, cy), Offset(width, cy), strokeWidth)
                }
            }

            ComponentType.LED -> {
                val on = inputs.getOrElse(0) { false }
                val cx = width * 0.56f
                val rad = minOf(width, height) * 0.36f
                if (on) {
                    drawCircle(highColor.copy(alpha = 0.30f), radius = rad * 1.45f, center = Offset(cx, cy))
                }
                drawCircle(if (on) highColor else bodyColor, radius = rad, center = Offset(cx, cy))
                drawCircle(if (on) highColor else activeStroke, radius = rad, center = Offset(cx, cy), style = stroke)
                drawCircle(Color.White.copy(alpha = if (on) 0.55f else 0.12f), radius = rad * 0.26f, center = Offset(cx - rad * 0.3f, cy - rad * 0.3f))
                if (drawLeads) {
                    drawLine(if (on) highColor else activeStroke, Offset(0f, cy), Offset(cx - rad, cy), strokeWidth)
                }
            }

            ComponentType.PROBE -> {
                val on = inputs.getOrElse(0) { false }
                val r = Rect(width * 0.16f, height * 0.14f, width * 0.94f, height * 0.86f)
                drawRoundRect(if (on) highColor.copy(alpha = 0.22f) else bodyColor, r.topLeft, r.size, CornerRadius(8f, 8f))
                drawRoundRect(if (on) highColor else activeStroke, r.topLeft, r.size, CornerRadius(8f, 8f), style = stroke)
                if (textMeasurer != null) {
                    val m = textMeasurer.measure(
                        if (on) "1" else "0",
                        TextStyle(fontFamily = MonoFontFamily, fontWeight = FontWeight.Bold, fontSize = 15.sp, color = if (on) highColor else activeStroke)
                    )
                    drawText(m, topLeft = Offset(r.center.x - m.size.width / 2f, cy - m.size.height / 2f))
                }
                if (drawLeads) {
                    drawLine(if (on) highColor else activeStroke, Offset(0f, cy), Offset(r.left, cy), strokeWidth)
                }
            }

            ComponentType.SEVEN_SEGMENT -> {
                val r = Rect(width * 0.14f, height * 0.06f, width * 0.94f, height * 0.94f)
                drawRoundRect(Color(0xFF0A0F18), r.topLeft, r.size, CornerRadius(8f, 8f))
                drawRoundRect(activeStroke, r.topLeft, r.size, CornerRadius(8f, 8f), style = stroke)
                val value = LogicGates.decode4Bit(inputs)
                val segs = LogicGates.sevenSegmentPattern(value)
                drawSevenSegments(r.deflate(12f), segs, highColor, lowColor.copy(alpha = 0.22f))
            }

            else -> {
                // IC Block (Half Adder, Full Adder, MUX, Decoder, Flip-Flops)
                val r = Rect(width * 0.10f, height * 0.06f, width * 0.90f, height * 0.94f)
                drawRoundRect(bodyColor, r.topLeft, r.size, CornerRadius(8f, 8f))
                drawRoundRect(activeStroke, r.topLeft, r.size, CornerRadius(8f, 8f), style = stroke)
                // Top IC notch
                drawArc(
                    color = accentColor.copy(alpha = 0.7f),
                    startAngle = 0f,
                    sweepAngle = 180f,
                    useCenter = false,
                    topLeft = Offset(r.center.x - 8f, r.top - 5f),
                    size = Size(16f, 10f),
                    style = Stroke(width = 1.8f)
                )
                if (textMeasurer != null) {
                    val m = textMeasurer.measure(
                        type.shortName,
                        TextStyle(fontFamily = MonoFontFamily, fontWeight = FontWeight.Bold, fontSize = 11.sp, color = activeStroke)
                    )
                    drawText(m, topLeft = Offset(r.center.x - m.size.width / 2f, r.center.y - m.size.height / 2f))
                    // Pin labels
                    val pinStyle = TextStyle(fontFamily = MonoFontFamily, fontSize = 7.5.sp, color = activeStroke.copy(alpha = 0.85f))
                    val inStep = height / (type.inputLabels.size + 1)
                    type.inputLabels.forEachIndexed { idx, pLabel ->
                        val py = inStep * (idx + 1)
                        if (drawLeads) {
                            drawLine(if (inputs.getOrElse(idx) { false }) highColor else activeStroke, Offset(0f, py), Offset(r.left, py), strokeWidth * 0.85f)
                        }
                        val pm = textMeasurer.measure(pLabel, pinStyle)
                        drawText(pm, topLeft = Offset(r.left + 4f, py - pm.size.height / 2f))
                    }
                    val outStep = height / (type.outputLabels.size + 1)
                    type.outputLabels.forEachIndexed { idx, pLabel ->
                        val py = outStep * (idx + 1)
                        if (drawLeads) {
                            drawLine(if (outputs.getOrElse(idx) { false }) highColor else activeStroke, Offset(r.right, py), Offset(width, py), strokeWidth * 0.85f)
                        }
                        val pm = textMeasurer.measure(pLabel, pinStyle)
                        drawText(pm, topLeft = Offset(r.right - pm.size.width - 4f, py - pm.size.height / 2f))
                    }
                }
            }
        }
    }

    private fun DrawScope.drawSevenSegments(rect: Rect, active: List<Boolean>, onColor: Color, offColor: Color) {
        val t = (rect.width * 0.14f).coerceIn(4f, 9f)
        val x0 = rect.left
        val x1 = rect.right
        val y0 = rect.top
        val y1 = rect.bottom
        val ym = (y0 + y1) / 2f

        fun segColor(i: Int) = if (active.getOrElse(i) { false }) onColor else offColor

        // a (top)
        drawLine(segColor(0), Offset(x0 + t, y0 + t / 2), Offset(x1 - t, y0 + t / 2), strokeWidth = t, cap = StrokeCap.Round)
        // b (top-right)
        drawLine(segColor(1), Offset(x1 - t / 2, y0 + t), Offset(x1 - t / 2, ym - t / 2), strokeWidth = t, cap = StrokeCap.Round)
        // c (bottom-right)
        drawLine(segColor(2), Offset(x1 - t / 2, ym + t / 2), Offset(x1 - t / 2, y1 - t), strokeWidth = t, cap = StrokeCap.Round)
        // d (bottom)
        drawLine(segColor(3), Offset(x0 + t, y1 - t / 2), Offset(x1 - t, y1 - t / 2), strokeWidth = t, cap = StrokeCap.Round)
        // e (bottom-left)
        drawLine(segColor(4), Offset(x0 + t / 2, ym + t / 2), Offset(x0 + t / 2, y1 - t), strokeWidth = t, cap = StrokeCap.Round)
        // f (top-left)
        drawLine(segColor(5), Offset(x0 + t / 2, y0 + t), Offset(x0 + t / 2, ym - t / 2), strokeWidth = t, cap = StrokeCap.Round)
        // g (middle)
        drawLine(segColor(6), Offset(x0 + t, ym), Offset(x1 - t, ym), strokeWidth = t, cap = StrokeCap.Round)
    }

    fun DrawScope.drawCircuitNode(
        node: CircuitNode,
        logicColors: LogicColors,
        inputs: List<Boolean>,
        outputs: List<Boolean>,
        isSelected: Boolean,
        isOscillating: Boolean,
        pendingPin: Pair<Boolean, Int>?, // (isOutput, index)
        textMeasurer: TextMeasurer
    ) {
        translate(left = node.x, top = node.y) {
            if (isSelected) {
                drawRoundRect(
                    color = logicColors.selectedStroke.copy(alpha = 0.14f),
                    topLeft = Offset(-7f, -7f),
                    size = Size(node.width + 14f, node.height + 14f),
                    cornerRadius = CornerRadius(12f, 12f)
                )
                drawRoundRect(
                    color = logicColors.selectedStroke,
                    topLeft = Offset(-7f, -7f),
                    size = Size(node.width + 14f, node.height + 14f),
                    cornerRadius = CornerRadius(12f, 12f),
                    style = Stroke(width = 2f)
                )
            }
            if (isOscillating) {
                drawRoundRect(
                    color = logicColors.signalError,
                    topLeft = Offset(-9f, -9f),
                    size = Size(node.width + 18f, node.height + 18f),
                    cornerRadius = CornerRadius(14f, 14f),
                    style = Stroke(width = 2.4f)
                )
            }

            drawAnsiSymbol(
                type = node.type,
                width = node.width,
                height = node.height,
                bodyColor = logicColors.gateBody,
                strokeColor = logicColors.gateStroke,
                highColor = logicColors.signalHigh,
                lowColor = logicColors.signalLow,
                accentColor = logicColors.selectedStroke,
                inputs = inputs,
                outputs = outputs,
                textMeasurer = textMeasurer,
                isOscillating = isOscillating,
                errorColor = logicColors.signalError
            )

            // Draw interactive pin circles
            val inStep = node.height / (node.type.inputLabels.size + 1)
            node.type.inputLabels.forEachIndexed { idx, _ ->
                val py = inStep * (idx + 1)
                val active = inputs.getOrElse(idx) { false }
                val isPending = pendingPin == (false to idx)
                drawCircle(
                    color = if (isPending) logicColors.selectedStroke else if (active) logicColors.signalHigh else logicColors.lowPinFallback(),
                    radius = if (isPending) 7.5f else 5.2f,
                    center = Offset(0f, py)
                )
                drawCircle(
                    color = logicColors.canvasBackground,
                    radius = 2f,
                    center = Offset(0f, py)
                )
            }

            val outStep = node.height / (node.type.outputLabels.size + 1)
            node.type.outputLabels.forEachIndexed { idx, _ ->
                val py = outStep * (idx + 1)
                val active = outputs.getOrElse(idx) { false }
                val isPending = pendingPin == (true to idx)
                drawCircle(
                    color = if (isPending) logicColors.selectedStroke else if (active) logicColors.signalHigh else logicColors.lowPinFallback(),
                    radius = if (isPending) 7.5f else 5.2f,
                    center = Offset(node.width, py)
                )
                drawCircle(
                    color = logicColors.canvasBackground,
                    radius = 2f,
                    center = Offset(node.width, py)
                )
            }

            // Label underneath
            val labelMeasured = textMeasurer.measure(
                node.label,
                TextStyle(
                    fontFamily = MonoFontFamily,
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 10.sp,
                    color = if (isOscillating) logicColors.signalError else logicColors.gateStroke.copy(alpha = 0.85f)
                )
            )
            drawText(
                labelMeasured,
                topLeft = Offset((node.width - labelMeasured.size.width) / 2f, node.height + 5f)
            )
        }
    }

    private fun LogicColors.lowPinFallback(): Color = signalLow
}
