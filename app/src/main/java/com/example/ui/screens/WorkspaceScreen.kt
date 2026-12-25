package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.focusable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Redo
import androidx.compose.material.icons.automirrored.filled.Undo
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Cable
import androidx.compose.material.icons.filled.CenterFocusStrong
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DarkMode
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.GridOn
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material.icons.filled.LightMode
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.PowerSettingsNew
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material.icons.filled.SkipNext
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.isCtrlPressed
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.model.ComponentType
import com.example.ui.components.CircuitCanvas
import com.example.ui.components.ComponentPaletteBar
import com.example.ui.state.SimulatorUiState
import com.example.ui.theme.LocalLogicColors
import com.example.ui.theme.MonoFontFamily

@Composable
fun WorkspaceScreen(
    state: SimulatorUiState,
    onToggleRun: () -> Unit,
    onStepClock: () -> Unit,
    onUndo: () -> Unit,
    onRedo: () -> Unit,
    onToggleSnap: () -> Unit,
    onToggleTheme: () -> Unit,
    onOpenAbout: () -> Unit,
    onAddComponent: (ComponentType, Float, Float) -> Unit,
    onNodeTap: (String) -> Unit,
    onPinTap: (com.example.data.model.PinRef) -> Unit,
    onWireTap: (String) -> Unit,
    onEmptyTap: () -> Unit,
    onNodeDragStart: (String) -> Unit,
    onNodeDragMove: (String, Float, Float) -> Unit,
    onNodeDragEnd: (String) -> Unit,
    onToggleInput: (String) -> Unit,
    onRenameNode: (String) -> Unit,
    onDeleteSelected: () -> Unit,
    onCancelWire: () -> Unit,
    modifier: Modifier = Modifier
) {
    val logicColors = LocalLogicColors.current
    var zoom by remember { mutableFloatStateOf(1.1f) }
    var pan by remember { mutableStateOf(Offset(24f, 48f)) }
    var showPalette by remember { mutableStateOf(true) }
    var showRenameDialog by remember { mutableStateOf(false) }
    var renameDraft by remember { mutableStateOf("") }

    val selectedNode = state.document.nodes.firstOrNull { it.id == state.selectedNodeId }
    val hasClock = state.document.nodes.any { it.type == ComponentType.CLOCK }

    Column(
        modifier = modifier
            .fillMaxSize()
            .focusable()
            .onPreviewKeyEvent { event ->
                if (event.type == KeyEventType.KeyDown) {
                    when {
                        event.isCtrlPressed && event.key == Key.Z -> { onUndo(); true }
                        event.isCtrlPressed && event.key == Key.Y -> { onRedo(); true }
                        event.key == Key.Delete || event.key == Key.Backspace -> {
                            if (state.selectedNodeId != null || state.selectedWireId != null) {
                                onDeleteSelected(); true
                            } else false
                        }
                        event.key == Key.Spacebar -> {
                            if (hasClock) onStepClock() else onToggleRun()
                            true
                        }
                        else -> false
                    }
                } else false
            }
    ) {
        // Top Toolbar
        Surface(
            color = MaterialTheme.colorScheme.surface,
            tonalElevation = 2.dp,
            shadowElevation = 2.dp,
            modifier = Modifier.fillMaxWidth()
        ) {
            Column {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 8.dp, vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .padding(start = 6.dp)
                    ) {
                        Text(
                            text = state.document.name,
                            style = MaterialTheme.typography.titleMedium,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text(
                                text = if (state.isRunning) "LIVE" else "PAUSED",
                                style = MaterialTheme.typography.labelSmall.copy(fontFamily = MonoFontFamily),
                                color = if (state.isRunning) logicColors.signalHigh else logicColors.signalClock
                            )
                            Text(
                                text = "${state.document.nodes.size} parts • ${state.document.wires.size} wires",
                                style = MaterialTheme.typography.labelSmall.copy(fontFamily = MonoFontFamily),
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }

                    IconButton(
                        onClick = onUndo,
                        enabled = state.canUndo,
                        modifier = Modifier.testTag("undo_button")
                    ) {
                        Icon(Icons.AutoMirrored.Filled.Undo, contentDescription = "Undo")
                    }
                    IconButton(
                        onClick = onRedo,
                        enabled = state.canRedo,
                        modifier = Modifier.testTag("redo_button")
                    ) {
                        Icon(Icons.AutoMirrored.Filled.Redo, contentDescription = "Redo")
                    }
                    IconButton(
                        onClick = onToggleTheme,
                        modifier = Modifier.testTag("theme_toggle_button")
                    ) {
                        Icon(
                            if (state.darkTheme) Icons.Filled.LightMode else Icons.Filled.DarkMode,
                            contentDescription = "Toggle light or dark mode"
                        )
                    }
                    IconButton(
                        onClick = onOpenAbout,
                        modifier = Modifier.testTag("about_button")
                    ) {
                        Icon(Icons.Filled.Info, contentDescription = "About GateLab")
                    }
                }

                // Compact Simulation control strip
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 10.dp, end = 10.dp, bottom = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Surface(
                        onClick = onToggleRun,
                        shape = RoundedCornerShape(10.dp),
                        color = if (state.isRunning) logicColors.signalHigh.copy(alpha = 0.16f) else MaterialTheme.colorScheme.surfaceVariant,
                        border = BorderStroke(
                            1.dp,
                            if (state.isRunning) logicColors.signalHigh.copy(alpha = 0.6f) else MaterialTheme.colorScheme.outlineVariant
                        ),
                        modifier = Modifier.testTag("sim_play_pause_button")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(
                                imageVector = if (state.isRunning) Icons.Filled.Pause else Icons.Filled.PlayArrow,
                                contentDescription = null,
                                tint = if (state.isRunning) logicColors.signalHigh else MaterialTheme.colorScheme.onSurface,
                                modifier = Modifier.size(16.dp)
                            )
                            Text(
                                text = if (state.isRunning) "Pause" else "Run",
                                style = MaterialTheme.typography.labelLarge,
                                color = if (state.isRunning) logicColors.signalHigh else MaterialTheme.colorScheme.onSurface
                            )
                        }
                    }

                    Surface(
                        onClick = onStepClock,
                        shape = RoundedCornerShape(10.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                        modifier = Modifier.testTag("clock_step_button")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Filled.SkipNext,
                                contentDescription = null,
                                tint = if (state.clockHigh) logicColors.signalClock else MaterialTheme.colorScheme.onSurface,
                                modifier = Modifier.size(16.dp)
                            )
                            Text(
                                text = if (state.clockHigh) "CLK=1" else "CLK=0",
                                style = MaterialTheme.typography.labelMedium.copy(fontFamily = MonoFontFamily)
                            )
                        }
                    }

                    Spacer(modifier = Modifier.weight(1f))

                    Surface(
                        onClick = onToggleSnap,
                        shape = RoundedCornerShape(10.dp),
                        color = if (state.snapToGrid) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceVariant,
                        modifier = Modifier.testTag("snap_grid_button")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(
                                Icons.Filled.GridOn,
                                contentDescription = "Snap to grid",
                                tint = if (state.snapToGrid) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(15.dp)
                            )
                            Text(
                                text = "Snap",
                                style = MaterialTheme.typography.labelSmall,
                                color = if (state.snapToGrid) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }

                    Surface(
                        onClick = { showPalette = !showPalette },
                        shape = RoundedCornerShape(10.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant,
                        modifier = Modifier.testTag("toggle_palette_button")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text("Parts", style = MaterialTheme.typography.labelSmall)
                            Icon(
                                if (showPalette) Icons.Filled.KeyboardArrowDown else Icons.Filled.KeyboardArrowUp,
                                contentDescription = "Toggle components palette",
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    }
                }
            }
        }

        // Oscillation / Feedback warning banner
        AnimatedVisibility(visible = state.simulation.warningMessage != null) {
            Surface(
                color = logicColors.signalError.copy(alpha = 0.16f),
                border = BorderStroke(1.dp, logicColors.signalError.copy(alpha = 0.6f)),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 10.dp, vertical = 4.dp)
                    .testTag("oscillation_warning_banner")
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(Icons.Filled.Warning, contentDescription = null, tint = logicColors.signalError, modifier = Modifier.size(18.dp))
                    Text(
                        text = state.simulation.warningMessage.orEmpty(),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }
            }
        }

        // Wiring guide banner
        AnimatedVisibility(visible = state.pendingWireStart != null) {
            Surface(
                color = MaterialTheme.colorScheme.primaryContainer,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 10.dp, vertical = 4.dp)
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(Icons.Filled.Cable, contentDescription = null, tint = MaterialTheme.colorScheme.onPrimaryContainer, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    val expected = if (state.pendingWireStart?.isOutput == true) "an INPUT pin (left)" else "an OUTPUT pin (right)"
                    Text(
                        text = "Tap $expected to connect wire",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                        modifier = Modifier.weight(1f)
                    )
                    IconButton(onClick = onCancelWire) {
                        Icon(Icons.Filled.Close, contentDescription = "Cancel wire", tint = MaterialTheme.colorScheme.onPrimaryContainer)
                    }
                }
            }
        }

        // Main Interactive Canvas
        Box(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
        ) {
            CircuitCanvas(
                document = state.document,
                simulation = state.simulation,
                selectedNodeId = state.selectedNodeId,
                selectedWireId = state.selectedWireId,
                pendingWireStart = state.pendingWireStart,
                zoom = zoom,
                pan = pan,
                onZoomPanChange = { z, p -> zoom = z; pan = p },
                onNodeTap = { node ->
                    if (node.type == ComponentType.TOGGLE_SWITCH || node.type == ComponentType.PUSH_BUTTON) {
                        onToggleInput(node.id)
                    }
                    onNodeTap(node.id)
                },
                onPinTap = onPinTap,
                onWireTap = onWireTap,
                onEmptyTap = onEmptyTap,
                onNodeDragStart = onNodeDragStart,
                onNodeDragMove = onNodeDragMove,
                onNodeDragEnd = onNodeDragEnd
            )

            // Floating zoom & recenter controls (right edge)
            Column(
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(10.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                FilledTonalIconButton(
                    onClick = { zoom = (zoom * 1.2f).coerceAtMost(2.8f) },
                    modifier = Modifier.testTag("zoom_in_button")
                ) {
                    Icon(Icons.Filled.Add, contentDescription = "Zoom in")
                }
                FilledTonalIconButton(
                    onClick = { zoom = (zoom / 1.2f).coerceAtLeast(0.45f) },
                    modifier = Modifier.testTag("zoom_out_button")
                ) {
                    Icon(Icons.Filled.Remove, contentDescription = "Zoom out")
                }
                FilledTonalIconButton(
                    onClick = { zoom = 1.05f; pan = Offset(24f, 48f) },
                    modifier = Modifier.testTag("zoom_fit_button")
                ) {
                    Icon(Icons.Filled.CenterFocusStrong, contentDescription = "Reset view")
                }
            }

            // Contextual Selection bar (bottom of canvas)
            androidx.compose.animation.AnimatedVisibility(
                visible = selectedNode != null || state.selectedWireId != null,
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(12.dp)
            ) {
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = MaterialTheme.colorScheme.surface,
                    tonalElevation = 6.dp,
                    shadowElevation = 6.dp,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        if (selectedNode != null) {
                            Text(
                                text = "${selectedNode.type.shortName}: ${selectedNode.label}",
                                style = MaterialTheme.typography.labelMedium.copy(fontFamily = MonoFontFamily),
                                color = MaterialTheme.colorScheme.onSurface,
                                modifier = Modifier.padding(end = 6.dp)
                            )
                            if (selectedNode.type == ComponentType.TOGGLE_SWITCH || selectedNode.type == ComponentType.PUSH_BUTTON) {
                                IconButton(
                                    onClick = { onToggleInput(selectedNode.id) },
                                    modifier = Modifier.testTag("toggle_selected_input_button")
                                ) {
                                    Icon(
                                        Icons.Filled.PowerSettingsNew,
                                        contentDescription = "Toggle input",
                                        tint = if (selectedNode.stateValue) logicColors.signalHigh else MaterialTheme.colorScheme.onSurface
                                    )
                                }
                            }
                            IconButton(
                                onClick = {
                                    renameDraft = selectedNode.label
                                    showRenameDialog = true
                                },
                                modifier = Modifier.testTag("rename_selected_button")
                            ) {
                                Icon(Icons.Filled.Edit, contentDescription = "Rename component")
                            }
                        } else {
                            Text(
                                text = "Wire selected",
                                style = MaterialTheme.typography.labelMedium.copy(fontFamily = MonoFontFamily),
                                modifier = Modifier.padding(end = 6.dp)
                            )
                        }
                        IconButton(
                            onClick = onDeleteSelected,
                            colors = IconButtonDefaults.iconButtonColors(contentColor = MaterialTheme.colorScheme.error),
                            modifier = Modifier.testTag("delete_selected_button")
                        ) {
                            Icon(Icons.Filled.Delete, contentDescription = "Delete selected")
                        }
                    }
                }
            }

            // Helpful empty-canvas overlay
            if (state.document.nodes.isEmpty()) {
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = MaterialTheme.colorScheme.surface.copy(alpha = 0.9f),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    modifier = Modifier
                        .align(Alignment.Center)
                        .padding(24.dp)
                ) {
                    Column(
                        modifier = Modifier.padding(20.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text("Blank Breadboard", style = MaterialTheme.typography.titleMedium)
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            "Tap any component below to place it, then tap pins to wire.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }

        // Collapsible Bottom Component Palette
        AnimatedVisibility(visible = showPalette) {
            ComponentPaletteBar(
                onAddComponent = { type ->
                    val centerWorldX = (220f - pan.x) / zoom
                    val centerWorldY = (200f - pan.y) / zoom
                    onAddComponent(type, centerWorldX, centerWorldY)
                }
            )
        }
    }

    if (showRenameDialog && selectedNode != null) {
        AlertDialog(
            onDismissRequest = { showRenameDialog = false },
            title = { Text("Rename ${selectedNode.type.displayName}") },
            text = {
                OutlinedTextField(
                    value = renameDraft,
                    onValueChange = { renameDraft = it.take(10) },
                    label = { Text("Pin / node label") },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("rename_node_input")
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        onRenameNode(renameDraft)
                        showRenameDialog = false
                    },
                    modifier = Modifier.testTag("rename_node_confirm")
                ) { Text("Save") }
            },
            dismissButton = {
                TextButton(onClick = { showRenameDialog = false }) { Text("Cancel") }
            }
        )
    }
}
