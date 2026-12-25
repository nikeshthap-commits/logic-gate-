package com.example.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.rememberTextMeasurer
import com.example.data.model.CircuitDocument
import com.example.data.model.CircuitNode
import com.example.data.model.ComponentType
import com.example.data.model.GRID_SIZE
import com.example.data.model.PinRef
import com.example.data.model.SimulationResult
import com.example.ui.components.AnsiGateRenderer.drawCircuitNode
import com.example.ui.theme.LocalLogicColors
import kotlin.math.abs
import kotlin.math.hypot
import kotlin.math.max

@Composable
fun CircuitCanvas(
    document: CircuitDocument,
    simulation: SimulationResult,
    selectedNodeId: String?,
    selectedWireId: String?,
    pendingWireStart: PinRef?,
    zoom: Float,
    pan: Offset,
    onZoomPanChange: (Float, Offset) -> Unit,
    onNodeTap: (CircuitNode) -> Unit,
    onPinTap: (PinRef) -> Unit,
    onWireTap: (String) -> Unit,
    onEmptyTap: () -> Unit,
    onNodeDragStart: (String) -> Unit,
    onNodeDragMove: (String, Float, Float) -> Unit,
    onNodeDragEnd: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val logicColors = LocalLogicColors.current
    val textMeasurer = rememberTextMeasurer()

    val latestDoc by rememberUpdatedState(document)
    val latestZoom by rememberUpdatedState(zoom)
    val latestPan by rememberUpdatedState(pan)

    var draggingNodeId by remember { mutableStateOf<String?>(null) }
    var dragNodeOffsetX by remember { mutableFloatStateOf(0f) }
    var dragNodeOffsetY by remember { mutableFloatStateOf(0f) }

    fun screenToWorld(pos: Offset): Offset = Offset(
        x = (pos.x - latestPan.x) / latestZoom,
        y = (pos.y - latestPan.y) / latestZoom
    )

    fun hitTestPin(world: Offset): PinRef? {
        val threshold = 22f / latestZoom.coerceAtLeast(0.6f)
        for (node in latestDoc.nodes.asReversed()) {
            node.type.outputLabels.indices.forEach { i ->
                val p = node.outputPinPosition(i)
                if (hypot(world.x - p.x, world.y - p.y) <= threshold) {
                    return PinRef(node.id, i, isOutput = true)
                }
            }
            node.type.inputLabels.indices.forEach { i ->
                val p = node.inputPinPosition(i)
                if (hypot(world.x - p.x, world.y - p.y) <= threshold) {
                    return PinRef(node.id, i, isOutput = false)
                }
            }
        }
        return null
    }

    fun hitTestNode(world: Offset): CircuitNode? {
        val pad = 8f
        return latestDoc.nodes.asReversed().firstOrNull { n ->
            world.x >= n.x - pad && world.x <= n.x + n.width + pad &&
                world.y >= n.y - pad && world.y <= n.y + n.height + pad
        }
    }

    fun hitTestWire(world: Offset): String? {
        val nodeById = latestDoc.nodes.associateBy { it.id }
        val threshold = 16f / latestZoom.coerceAtLeast(0.6f)
        for (w in latestDoc.wires.asReversed()) {
            val from = nodeById[w.fromNodeId] ?: continue
            val to = nodeById[w.toNodeId] ?: continue
            val p0 = from.outputPinPosition(w.fromPin)
            val p3 = to.inputPinPosition(w.toPin)
            val dx = max(28f, abs(p3.x - p0.x) * 0.48f)
            val c1x = p0.x + dx
            val c2x = p3.x - dx
            for (s in 0..16) {
                val t = s / 16f
                val u = 1f - t
                val bx = u * u * u * p0.x + 3 * u * u * t * c1x + 3 * u * t * t * c2x + t * t * t * p3.x
                val by = u * u * u * p0.y + 3 * u * u * t * p0.y + 3 * u * t * t * p3.y + t * t * t * p3.y
                if (hypot(world.x - bx, world.y - by) <= threshold) return w.id
            }
        }
        return null
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(logicColors.canvasBackground)
            .testTag("circuit_canvas")
            .pointerInput(Unit) {
                detectTapGestures { offset ->
                    val world = screenToWorld(offset)
                    val pin = hitTestPin(world)
                    if (pin != null) {
                        onPinTap(pin)
                        return@detectTapGestures
                    }
                    val node = hitTestNode(world)
                    if (node != null) {
                        onNodeTap(node)
                        return@detectTapGestures
                    }
                    val wireId = hitTestWire(world)
                    if (wireId != null) {
                        onWireTap(wireId)
                        return@detectTapGestures
                    }
                    onEmptyTap()
                }
            }
            .pointerInput(Unit) {
                detectTransformGestures { centroid, gesturePan, gestureZoom, _ ->
                    if (draggingNodeId != null) return@detectTransformGestures
                    val oldZoom = latestZoom
                    val newZoom = (oldZoom * gestureZoom).coerceIn(0.45f, 2.8f)
                    val factor = newZoom / oldZoom
                    val newPan = Offset(
                        x = (latestPan.x - centroid.x) * factor + centroid.x + gesturePan.x,
                        y = (latestPan.y - centroid.y) * factor + centroid.y + gesturePan.y
                    )
                    onZoomPanChange(newZoom, newPan)
                }
            }
            .pointerInput(Unit) {
                detectDragGestures(
                    onDragStart = { startOffset ->
                        val world = screenToWorld(startOffset)
                        val node = hitTestNode(world)
                        if (node != null && hitTestPin(world) == null) {
                            draggingNodeId = node.id
                            dragNodeOffsetX = world.x - node.x
                            dragNodeOffsetY = world.y - node.y
                            onNodeDragStart(node.id)
                        } else {
                            draggingNodeId = null
                        }
                    },
                    onDrag = { change, dragAmount ->
                        val id = draggingNodeId
                        if (id != null) {
                            change.consume()
                            val world = screenToWorld(change.position)
                            onNodeDragMove(id, world.x - dragNodeOffsetX, world.y - dragNodeOffsetY)
                        } else {
                            change.consume()
                            onZoomPanChange(latestZoom, latestPan + dragAmount)
                        }
                    },
                    onDragEnd = {
                        draggingNodeId?.let { onNodeDragEnd(it) }
                        draggingNodeId = null
                    },
                    onDragCancel = {
                        draggingNodeId = null
                    }
                )
            }
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            // Draw crisp blueprint dot grid aligned to world coordinates
            val stepPx = GRID_SIZE * zoom
            if (stepPx >= 10f) {
                val startX = ((pan.x % stepPx) + stepPx) % stepPx
                val startY = ((pan.y % stepPx) + stepPx) % stepPx
                var gx = startX
                while (gx < size.width) {
                    var gy = startY
                    while (gy < size.height) {
                        drawCircle(
                            color = logicColors.gridDot,
                            radius = if (zoom >= 1.2f) 1.8f else 1.4f,
                            center = Offset(gx, gy)
                        )
                        gy += stepPx
                    }
                    gx += stepPx
                }
            }

            withTransform({
                translate(left = pan.x, top = pan.y)
                scale(scaleX = zoom, scaleY = zoom, pivot = Offset.Zero)
            }) {
                val nodeById = document.nodes.associateBy { it.id }

                // Draw wires behind nodes
                for (wire in document.wires) {
                    val from = nodeById[wire.fromNodeId] ?: continue
                    val to = nodeById[wire.toNodeId] ?: continue
                    val p0 = from.outputPinPosition(wire.fromPin)
                    val p3 = to.inputPinPosition(wire.toPin)
                    val isHigh = simulation.wireValues[wire.id] ?: false
                    val isSelected = wire.id == selectedWireId
                    val isOscWire = wire.fromNodeId in simulation.oscillatingNodeIds &&
                        wire.toNodeId in simulation.oscillatingNodeIds

                    val dx = max(28f, abs(p3.x - p0.x) * 0.48f)
                    val path = Path().apply {
                        moveTo(p0.x, p0.y)
                        cubicTo(p0.x + dx, p0.y, p3.x - dx, p3.y, p3.x, p3.y)
                    }

                    if (isHigh && !isOscWire) {
                        drawPath(
                            path = path,
                            color = logicColors.signalHighGlow,
                            style = Stroke(width = 7.5f, cap = StrokeCap.Round)
                        )
                    }
                    if (isSelected) {
                        drawPath(
                            path = path,
                            color = logicColors.selectedStroke,
                            style = Stroke(width = 6f, cap = StrokeCap.Round)
                        )
                    }
                    val color = when {
                        isOscWire -> logicColors.signalError
                        isHigh -> logicColors.signalHigh
                        else -> logicColors.signalLow
                    }
                    drawPath(
                        path = path,
                        color = color,
                        style = Stroke(
                            width = if (isHigh) 3.1f else 2.5f,
                            cap = StrokeCap.Round,
                            pathEffect = if (isOscWire) PathEffect.dashPathEffect(floatArrayOf(8f, 6f)) else null
                        )
                    )
                }

                // Draw pulsing ring around pending wire start pin
                if (pendingWireStart != null) {
                    val startNode = nodeById[pendingWireStart.nodeId]
                    if (startNode != null) {
                        val pt = if (pendingWireStart.isOutput) {
                            startNode.outputPinPosition(pendingWireStart.pinIndex)
                        } else {
                            startNode.inputPinPosition(pendingWireStart.pinIndex)
                        }
                        drawCircle(
                            color = logicColors.selectedStroke.copy(alpha = 0.25f),
                            radius = 16f,
                            center = Offset(pt.x, pt.y)
                        )
                        drawCircle(
                            color = logicColors.selectedStroke,
                            radius = 10f,
                            center = Offset(pt.x, pt.y),
                            style = Stroke(width = 2.2f)
                        )
                    }
                }

                // Draw component nodes
                for (node in document.nodes) {
                    val ins = simulation.nodeInputs[node.id].orEmpty()
                    val outs = simulation.nodeOutputs[node.id].orEmpty()
                    val pendingPin = if (pendingWireStart?.nodeId == node.id) {
                        pendingWireStart.isOutput to pendingWireStart.pinIndex
                    } else null
                    drawCircuitNode(
                        node = node,
                        logicColors = logicColors,
                        inputs = ins,
                        outputs = outs,
                        isSelected = node.id == selectedNodeId,
                        isOscillating = node.id in simulation.oscillatingNodeIds,
                        pendingPin = pendingPin,
                        textMeasurer = textMeasurer
                    )
                }
            }
        }
    }
}
