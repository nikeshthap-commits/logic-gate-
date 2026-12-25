package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Build
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.GridView
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.ui.state.SimulatorUiState
import com.example.ui.theme.KMapGroupColors
import com.example.ui.theme.LocalLogicColors
import com.example.ui.theme.MonoFontFamily

@Composable
fun AnalyzeScreen(
    state: SimulatorUiState,
    onRefresh: () -> Unit,
    onBuildCircuitFromExpr: (String) -> Result<Unit>,
    onKMapVarCountChange: (Int) -> Unit,
    onToggleKMapMinterm: (Int) -> Unit,
    onClearKMap: () -> Unit,
    onImportTruthTableToKMap: (Int) -> Unit,
    onShowMessage: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    var selectedTab by remember { mutableIntStateOf(0) }
    val tabs = listOf("Truth Table", "Boolean Expr", "K-Map")

    Box(modifier = modifier.fillMaxSize()) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 720.dp)
                .align(Alignment.TopCenter)
                .padding(horizontal = 16.dp, vertical = 12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text("Circuit Analysis", style = MaterialTheme.typography.headlineMedium)
                    Text(
                        text = state.document.name,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                IconButton(onClick = onRefresh, modifier = Modifier.testTag("analyze_refresh_button")) {
                    Icon(Icons.Filled.Refresh, contentDescription = "Refresh analysis")
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                tabs.forEachIndexed { idx, label ->
                    SegmentedButton(
                        selected = selectedTab == idx,
                        onClick = { selectedTab = idx },
                        shape = SegmentedButtonDefaults.itemShape(index = idx, count = tabs.size),
                        modifier = Modifier.testTag("analyze_tab_$idx")
                    ) {
                        Text(label, maxLines = 1)
                    }
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            Column(
                modifier = Modifier
                    .weight(1f)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                when (selectedTab) {
                    0 -> TruthTableTab(
                        state = state,
                        onLoadToKMap = { outIdx ->
                            onImportTruthTableToKMap(outIdx)
                            selectedTab = 2
                        }
                    )
                    1 -> BooleanExprTab(
                        state = state,
                        onBuildCircuit = onBuildCircuitFromExpr,
                        onShowMessage = onShowMessage
                    )
                    2 -> KMapTab(
                        state = state,
                        onVarCountChange = onKMapVarCountChange,
                        onToggleMinterm = onToggleKMapMinterm,
                        onClear = onClearKMap,
                        onBuildFromSimplified = onBuildCircuitFromExpr
                    )
                }
                Spacer(modifier = Modifier.height(16.dp))
            }
        }
    }
}

@Composable
private fun TruthTableTab(
    state: SimulatorUiState,
    onLoadToKMap: (Int) -> Unit
) {
    val logicColors = LocalLogicColors.current
    val table = state.truthTable

    if (table.errorMessage != null) {
        Card(
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                modifier = Modifier.padding(16.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(Icons.Filled.Warning, contentDescription = null, tint = logicColors.signalClock)
                Text(table.errorMessage, style = MaterialTheme.typography.bodyMedium)
            }
        }
        return
    }

    if (table.inputLabels.size in 2..4 && table.outputLabels.isNotEmpty()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            table.outputLabels.forEachIndexed { idx, outName ->
                OutlinedButton(
                    onClick = { onLoadToKMap(idx) },
                    modifier = Modifier.testTag("load_kmap_out_$idx")
                ) {
                    Icon(Icons.Filled.GridView, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Map $outName to K-Map")
                }
            }
        }
    }

    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState())
                .padding(12.dp)
        ) {
            // Header row
            Row(
                modifier = Modifier
                    .background(MaterialTheme.colorScheme.surfaceVariant, RoundedCornerShape(8.dp))
                    .padding(vertical = 8.dp, horizontal = 6.dp)
            ) {
                table.inputLabels.forEach { label ->
                    Text(
                        text = label,
                        style = MaterialTheme.typography.labelMedium.copy(fontFamily = MonoFontFamily, fontWeight = FontWeight.Bold),
                        textAlign = TextAlign.Center,
                        modifier = Modifier.width(54.dp)
                    )
                }
                Box(
                    modifier = Modifier
                        .width(2.dp)
                        .height(18.dp)
                        .background(MaterialTheme.colorScheme.outline)
                )
                table.outputLabels.forEach { label ->
                    Text(
                        text = label,
                        style = MaterialTheme.typography.labelMedium.copy(fontFamily = MonoFontFamily, fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.primary,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.width(60.dp)
                    )
                }
            }

            table.rows.forEachIndexed { idx, row ->
                Row(
                    modifier = Modifier
                        .padding(vertical = 6.dp, horizontal = 6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    row.inputs.forEach { v ->
                        Text(
                            text = if (v) "1" else "0",
                            style = MaterialTheme.typography.labelMedium.copy(fontFamily = MonoFontFamily),
                            color = if (v) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.width(54.dp)
                        )
                    }
                    Box(
                        modifier = Modifier
                            .width(2.dp)
                            .height(18.dp)
                            .background(MaterialTheme.colorScheme.outlineVariant)
                    )
                    row.outputs.forEach { v ->
                        Surface(
                            shape = RoundedCornerShape(6.dp),
                            color = if (v) logicColors.signalHigh.copy(alpha = 0.16f) else MaterialTheme.colorScheme.surfaceVariant,
                            modifier = Modifier
                                .padding(horizontal = 8.dp)
                                .width(44.dp)
                        ) {
                            Text(
                                text = if (v) "1" else "0",
                                style = MaterialTheme.typography.labelMedium.copy(fontFamily = MonoFontFamily, fontWeight = FontWeight.Bold),
                                color = if (v) logicColors.signalHigh else MaterialTheme.colorScheme.onSurfaceVariant,
                                textAlign = TextAlign.Center,
                                modifier = Modifier.padding(vertical = 2.dp)
                            )
                        }
                    }
                }
                if (idx < table.rows.lastIndex) {
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
                }
            }
        }
    }

    Text(
        text = "${table.rows.size} rows • ${table.inputLabels.size} input(s) • ${table.outputLabels.size} output(s)",
        style = MaterialTheme.typography.labelSmall.copy(fontFamily = MonoFontFamily),
        color = MaterialTheme.colorScheme.onSurfaceVariant
    )
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun BooleanExprTab(
    state: SimulatorUiState,
    onBuildCircuit: (String) -> Result<Unit>,
    onShowMessage: (String) -> Unit
) {
    val clipboard = LocalClipboardManager.current
    var exprInput by remember { mutableStateOf("A·B + A'·C") }
    var buildError by remember { mutableStateOf<String?>(null) }

    // Circuit -> Boolean Expression
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text("From Current Circuit", style = MaterialTheme.typography.titleMedium)
            if (state.expressionError != null) {
                Text(
                    state.expressionError,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.error
                )
            } else if (state.derivedExpressions.isEmpty()) {
                Text(
                    "Connect inputs through logic gates to an LED or Probe to inspect its Boolean expression.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            } else {
                state.derivedExpressions.forEach { (outName, expr) ->
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(start = 12.dp, top = 4.dp, bottom = 4.dp, end = 4.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "$outName = $expr",
                                style = MaterialTheme.typography.bodyMedium.copy(fontFamily = MonoFontFamily, fontWeight = FontWeight.SemiBold),
                                color = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.weight(1f)
                            )
                            IconButton(
                                onClick = {
                                    clipboard.setText(AnnotatedString("$outName = $expr"))
                                    onShowMessage("Expression copied")
                                }
                            ) {
                                Icon(Icons.Filled.ContentCopy, contentDescription = "Copy expression", modifier = Modifier.size(18.dp))
                            }
                        }
                    }
                }
            }
        }
    }

    // Boolean Expression -> Circuit
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text("Build Circuit from Expression", style = MaterialTheme.typography.titleMedium)
            Text(
                "Supports A-Z, +, ·, &, |, ^, ', !, ~, NOT, AND, OR, XOR, and parentheses.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            OutlinedTextField(
                value = exprInput,
                onValueChange = { exprInput = it; buildError = null },
                label = { Text("Boolean Expression") },
                placeholder = { Text("e.g. (A + B) · C'") },
                textStyle = MaterialTheme.typography.bodyLarge.copy(fontFamily = MonoFontFamily),
                singleLine = true,
                isError = buildError != null,
                supportingText = buildError?.let { msg -> { Text(msg) } },
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("boolean_expr_input")
            )

            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                listOf("A·B + A'·C", "(A + B) ⊕ C", "A'B' + AB", "(A·B)' + C").forEach { preset ->
                    FilterChip(
                        selected = exprInput == preset,
                        onClick = { exprInput = preset; buildError = null },
                        label = {
                            Text(preset, style = MaterialTheme.typography.labelMedium.copy(fontFamily = MonoFontFamily))
                        }
                    )
                }
            }

            Button(
                onClick = {
                    val res = onBuildCircuit(exprInput)
                    buildError = res.exceptionOrNull()?.message
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("build_circuit_from_expr_button")
            ) {
                Icon(Icons.Filled.Build, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(8.dp))
                Text("Generate & Simulate Circuit")
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun KMapTab(
    state: SimulatorUiState,
    onVarCountChange: (Int) -> Unit,
    onToggleMinterm: (Int) -> Unit,
    onClear: () -> Unit,
    onBuildFromSimplified: (String) -> Result<Unit>
) {
    val kmap = state.kMapResult
    val rowBits = if (kmap.variableCount == 4) 2 else 1
    val rowVars = kmap.variables.take(rowBits).joinToString("")
    val colVars = kmap.variables.drop(rowBits).joinToString("")
    val rowGray = if (rowBits == 2) listOf(0, 1, 3, 2) else listOf(0, 1)
    val colBits = kmap.variableCount - rowBits
    val colGray = if (colBits == 2) listOf(0, 1, 3, 2) else listOf(0, 1)

    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text("Variables", style = MaterialTheme.typography.titleSmall)
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf(2, 3, 4).forEach { count ->
                        FilterChip(
                            selected = state.kMapVarCount == count,
                            onClick = { onVarCountChange(count) },
                            label = { Text("$count") },
                            modifier = Modifier.testTag("kmap_vars_$count")
                        )
                    }
                    IconButton(onClick = onClear, modifier = Modifier.testTag("kmap_clear_button")) {
                        Icon(Icons.Filled.DeleteOutline, contentDescription = "Clear K-map")
                    }
                }
            }

            Text(
                "Tap any cell to toggle 0 ↔ 1. Prime implicant groups highlight automatically.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            // Interactive Gray-code Grid
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                contentAlignment = Alignment.Center
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    // Column headers
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(modifier = Modifier.width(64.dp), contentAlignment = Alignment.Center) {
                            Text(
                                text = "$rowVars \\ $colVars",
                                style = MaterialTheme.typography.labelMedium.copy(fontFamily = MonoFontFamily, fontWeight = FontWeight.Bold),
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                        kmap.colLabels.forEach { cl ->
                            Box(modifier = Modifier.width(62.dp), contentAlignment = Alignment.Center) {
                                Text(
                                    text = cl,
                                    style = MaterialTheme.typography.labelMedium.copy(fontFamily = MonoFontFamily, fontWeight = FontWeight.Bold),
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }

                    // Matrix rows
                    kmap.rowLabels.forEachIndexed { ri, rl ->
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box(modifier = Modifier.width(64.dp), contentAlignment = Alignment.Center) {
                                Text(
                                    text = rl,
                                    style = MaterialTheme.typography.labelMedium.copy(fontFamily = MonoFontFamily, fontWeight = FontWeight.Bold),
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            kmap.colLabels.forEachIndexed { ci, _ ->
                                val minterm = (rowGray[ri] shl colBits) or colGray[ci]
                                val value = kmap.gridValues[ri][ci]
                                val matchingGroups = kmap.groups.filter { (ri to ci) in it.cells }
                                val primaryGroupColor = matchingGroups.firstOrNull()?.let {
                                    KMapGroupColors[it.colorIndex % KMapGroupColors.size]
                                }
                                Box(
                                    modifier = Modifier
                                        .size(width = 62.dp, height = 56.dp)
                                        .background(
                                            color = when {
                                                primaryGroupColor != null -> primaryGroupColor.copy(alpha = 0.22f)
                                                else -> MaterialTheme.colorScheme.surfaceVariant
                                            },
                                            shape = RoundedCornerShape(10.dp)
                                        )
                                        .border(
                                            width = if (primaryGroupColor != null) 2.5.dp else 1.dp,
                                            color = primaryGroupColor ?: MaterialTheme.colorScheme.outlineVariant,
                                            shape = RoundedCornerShape(10.dp)
                                        )
                                        .clickable { onToggleMinterm(minterm) }
                                        .testTag("kmap_cell_$minterm"),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                        Text(
                                            text = value.toString(),
                                            style = MaterialTheme.typography.titleLarge.copy(
                                                fontFamily = MonoFontFamily,
                                                fontWeight = FontWeight.Bold
                                            ),
                                            color = if (value == 1) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                        Text(
                                            text = "m$minterm",
                                            style = MaterialTheme.typography.labelSmall.copy(fontFamily = MonoFontFamily),
                                            color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // Simplified Expression Card
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = MaterialTheme.colorScheme.primaryContainer,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        "Simplified Expression (SOP)",
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.8f)
                    )
                    Text(
                        text = "Y = ${kmap.simplifiedExpression}",
                        style = MaterialTheme.typography.headlineMedium.copy(fontFamily = MonoFontFamily),
                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                        modifier = Modifier.testTag("kmap_simplified_output")
                    )
                }
            }

            if (kmap.groups.isNotEmpty()) {
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    kmap.groups.forEach { group ->
                        val gColor = KMapGroupColors[group.colorIndex % KMapGroupColors.size]
                        Surface(
                            shape = RoundedCornerShape(999.dp),
                            color = gColor.copy(alpha = 0.16f),
                            border = BorderStroke(1.5.dp, gColor)
                        ) {
                            Text(
                                text = "${group.term} (${group.cells.size})",
                                style = MaterialTheme.typography.labelMedium.copy(fontFamily = MonoFontFamily),
                                color = MaterialTheme.colorScheme.onSurface,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                            )
                        }
                    }
                }
            }

            Button(
                onClick = { onBuildFromSimplified(kmap.simplifiedExpression) },
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("kmap_build_circuit_button")
            ) {
                Icon(Icons.Filled.Build, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(8.dp))
                Text("Build Simplified Circuit")
            }
        }
    }
}
