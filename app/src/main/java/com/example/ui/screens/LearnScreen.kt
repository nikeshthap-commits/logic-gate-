package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AddCircleOutline
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.data.model.ComponentCategory
import com.example.data.model.ComponentType
import com.example.engine.LearnCatalog
import com.example.engine.LearnEntry
import com.example.ui.components.AnsiGateRenderer.drawAnsiSymbol
import com.example.ui.theme.LocalLogicColors
import com.example.ui.theme.MonoFontFamily

@Composable
fun LearnScreen(
    onTryOnCanvas: (ComponentType) -> Unit,
    modifier: Modifier = Modifier
) {
    val filters = listOf("All", "Gates", "Blocks", "Flip-Flops")
    var selectedFilter by remember { mutableStateOf("All") }
    var expandedType by remember { mutableStateOf<ComponentType?>(ComponentType.AND) }

    val items = remember(selectedFilter) {
        when (selectedFilter) {
            "Gates" -> LearnCatalog.entries.filter { it.type.category == ComponentCategory.GATES }
            "Blocks" -> LearnCatalog.entries.filter { it.type.category == ComponentCategory.BLOCKS }
            "Flip-Flops" -> LearnCatalog.entries.filter { it.type.category == ComponentCategory.FLIP_FLOPS }
            else -> LearnCatalog.entries
        }
    }

    Box(modifier = modifier.fillMaxSize()) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 720.dp)
                .align(Alignment.TopCenter)
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            item {
                Column {
                    Text("Learn Digital Logic", style = MaterialTheme.typography.headlineMedium)
                    Text(
                        "ANSI/IEEE symbols, Boolean equations, IC references & truth tables",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    Row(
                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        filters.forEach { f ->
                            FilterChip(
                                selected = selectedFilter == f,
                                onClick = { selectedFilter = f },
                                label = { Text(f) },
                                modifier = Modifier.testTag("learn_filter_${f.lowercase()}")
                            )
                        }
                    }
                }
            }

            items(items, key = { it.type.name }) { entry ->
                LearnCard(
                    entry = entry,
                    expanded = expandedType == entry.type,
                    onToggle = {
                        expandedType = if (expandedType == entry.type) null else entry.type
                    },
                    onTry = { onTryOnCanvas(entry.type) }
                )
            }

            item { Spacer(modifier = Modifier.height(16.dp)) }
        }
    }
}

@Composable
private fun LearnCard(
    entry: LearnEntry,
    expanded: Boolean,
    onToggle: () -> Unit,
    onTry: () -> Unit
) {
    val logicColors = LocalLogicColors.current
    val textMeasurer = rememberTextMeasurer()

    Card(
        onClick = onToggle,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(
            width = if (expanded) 1.5.dp else 1.dp,
            color = if (expanded) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant
        ),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("learn_card_${entry.type.name.lowercase()}")
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = logicColors.canvasBackground,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                ) {
                    Canvas(
                        modifier = Modifier
                            .padding(6.dp)
                            .size(width = 62.dp, height = 40.dp)
                    ) {
                        drawAnsiSymbol(
                            type = entry.type,
                            width = size.width,
                            height = size.height,
                            bodyColor = logicColors.gateBody,
                            strokeColor = logicColors.gateStroke,
                            highColor = logicColors.signalHigh,
                            lowColor = logicColors.signalLow,
                            accentColor = logicColors.selectedStroke,
                            strokeWidth = 2.4f,
                            textMeasurer = textMeasurer,
                            drawLeads = entry.type.isBasicGate
                        )
                    }
                }

                Column(modifier = Modifier.weight(1f)) {
                    Text(entry.type.displayName, style = MaterialTheme.typography.titleMedium)
                    Text(
                        text = entry.formula,
                        style = MaterialTheme.typography.labelMedium.copy(fontFamily = MonoFontFamily),
                        color = MaterialTheme.colorScheme.primary
                    )
                }

                Icon(
                    if (expanded) Icons.Filled.ExpandLess else Icons.Filled.ExpandMore,
                    contentDescription = if (expanded) "Collapse" else "Expand",
                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            AnimatedVisibility(visible = expanded) {
                Column(
                    modifier = Modifier.padding(top = 12.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    HorizontalDivider()
                    Text(entry.summary, style = MaterialTheme.typography.bodyMedium)

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = MaterialTheme.colorScheme.surfaceVariant,
                            modifier = Modifier.weight(1f)
                        ) {
                            Column(modifier = Modifier.padding(10.dp)) {
                                Text("Real-World Use", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                Spacer(modifier = Modifier.height(2.dp))
                                Text(entry.realWorldUse, style = MaterialTheme.typography.bodySmall)
                            }
                        }
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = MaterialTheme.colorScheme.surfaceVariant,
                            modifier = Modifier.weight(1f)
                        ) {
                            Column(modifier = Modifier.padding(10.dp)) {
                                Text("IC Reference", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                Spacer(modifier = Modifier.height(2.dp))
                                Text(
                                    entry.icChip,
                                    style = MaterialTheme.typography.labelSmall.copy(fontFamily = MonoFontFamily, fontWeight = FontWeight.Bold)
                                )
                            }
                        }
                    }

                    // Mini Truth Table
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f), RoundedCornerShape(10.dp))
                            .padding(8.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Row(modifier = Modifier.fillMaxWidth()) {
                            entry.tableHeaders.forEach { h ->
                                Text(
                                    text = h,
                                    style = MaterialTheme.typography.labelSmall.copy(fontFamily = MonoFontFamily, fontWeight = FontWeight.Bold),
                                    color = MaterialTheme.colorScheme.primary,
                                    textAlign = TextAlign.Center,
                                    modifier = Modifier.weight(1f)
                                )
                            }
                        }
                        entry.tableRows.forEach { r ->
                            Row(modifier = Modifier.fillMaxWidth()) {
                                r.forEach { cell ->
                                    Text(
                                        text = cell,
                                        style = MaterialTheme.typography.labelSmall.copy(fontFamily = MonoFontFamily),
                                        color = if (cell == "1") logicColors.signalHigh else MaterialTheme.colorScheme.onSurface,
                                        textAlign = TextAlign.Center,
                                        modifier = Modifier.weight(1f)
                                    )
                                }
                            }
                        }
                    }

                    Button(
                        onClick = onTry,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("learn_try_${entry.type.name.lowercase()}")
                    ) {
                        Icon(Icons.Filled.AddCircleOutline, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Place ${entry.type.shortName} on Canvas")
                    }
                }
            }
        }
    }
}
