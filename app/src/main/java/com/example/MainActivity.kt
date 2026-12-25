package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Analytics
import androidx.compose.material.icons.filled.FolderOpen
import androidx.compose.material.icons.filled.MenuBook
import androidx.compose.material.icons.filled.Memory
import androidx.compose.material.icons.outlined.Analytics
import androidx.compose.material.icons.outlined.FolderOpen
import androidx.compose.material.icons.outlined.MenuBook
import androidx.compose.material.icons.outlined.Memory
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.data.model.CircuitDocument
import com.example.ui.screens.AboutDialog
import com.example.ui.screens.AnalyzeScreen
import com.example.ui.screens.CircuitsScreen
import com.example.ui.screens.LearnScreen
import com.example.ui.screens.SplashScreen
import com.example.ui.screens.WorkspaceScreen
import com.example.ui.state.AppDestination
import com.example.ui.state.SimulatorViewModel
import com.example.ui.theme.GateLabTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            val viewModel: SimulatorViewModel = viewModel()
            val state by viewModel.uiState.collectAsStateWithLifecycle()
            val savedCircuits by viewModel.savedCircuits.collectAsStateWithLifecycle()
            val snackbarHostState = remember { SnackbarHostState() }

            LaunchedEffect(state.statusMessage) {
                state.statusMessage?.let { msg ->
                    snackbarHostState.showSnackbar(msg)
                    viewModel.consumeStatusMessage()
                }
            }

            GateLabTheme(darkTheme = state.darkTheme) {
                // Back button returns secondary tabs back to the simulator workspace
                BackHandler(enabled = !state.showSplash && state.activeDestination != AppDestination.SIMULATE) {
                    viewModel.navigateTo(AppDestination.SIMULATE)
                }

                Box(modifier = Modifier.fillMaxSize()) {
                    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
                        val useRail = maxWidth >= 700.dp
                        val navItems = remember {
                            listOf(
                                NavItem(AppDestination.SIMULATE, "Simulate", Icons.Filled.Memory, Icons.Outlined.Memory),
                                NavItem(AppDestination.ANALYZE, "Analyze", Icons.Filled.Analytics, Icons.Outlined.Analytics),
                                NavItem(AppDestination.CIRCUITS, "Circuits", Icons.Filled.FolderOpen, Icons.Outlined.FolderOpen),
                                NavItem(AppDestination.LEARN, "Learn", Icons.Filled.MenuBook, Icons.Outlined.MenuBook)
                            )
                        }

                        Scaffold(
                            snackbarHost = { SnackbarHost(snackbarHostState) },
                            containerColor = MaterialTheme.colorScheme.background,
                            contentWindowInsets = WindowInsets.safeDrawing,
                            bottomBar = {
                                if (!useRail) {
                                    NavigationBar {
                                        navItems.forEach { item ->
                                            val selected = state.activeDestination == item.destination
                                            NavigationBarItem(
                                                selected = selected,
                                                onClick = { viewModel.navigateTo(item.destination) },
                                                icon = {
                                                    Icon(
                                                        if (selected) item.selectedIcon else item.unselectedIcon,
                                                        contentDescription = item.label
                                                    )
                                                },
                                                label = { Text(item.label) },
                                                modifier = Modifier.testTag("nav_${item.destination.route}")
                                            )
                                        }
                                    }
                                }
                            }
                        ) { innerPadding ->
                            Row(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .padding(innerPadding)
                            ) {
                                if (useRail) {
                                    NavigationRail(
                                        modifier = Modifier.fillMaxHeight()
                                    ) {
                                        Spacer(modifier = Modifier.weight(1f))
                                        navItems.forEach { item ->
                                            val selected = state.activeDestination == item.destination
                                            NavigationRailItem(
                                                selected = selected,
                                                onClick = { viewModel.navigateTo(item.destination) },
                                                icon = {
                                                    Icon(
                                                        if (selected) item.selectedIcon else item.unselectedIcon,
                                                        contentDescription = item.label
                                                    )
                                                },
                                                label = { Text(item.label) },
                                                modifier = Modifier.testTag("nav_${item.destination.route}")
                                            )
                                        }
                                        Spacer(modifier = Modifier.weight(1f))
                                    }
                                }

                                Box(modifier = Modifier.weight(1f).fillMaxHeight()) {
                                    when (state.activeDestination) {
                                        AppDestination.SIMULATE -> WorkspaceScreen(
                                            state = state,
                                            onToggleRun = viewModel::toggleRunning,
                                            onStepClock = viewModel::stepClock,
                                            onUndo = viewModel::undo,
                                            onRedo = viewModel::redo,
                                            onToggleSnap = viewModel::toggleSnapToGrid,
                                            onToggleTheme = viewModel::toggleTheme,
                                            onOpenAbout = { viewModel.setShowAbout(true) },
                                            onAddComponent = viewModel::addComponent,
                                            onNodeTap = viewModel::selectNode,
                                            onPinTap = viewModel::onPinTapped,
                                            onWireTap = viewModel::selectWire,
                                            onEmptyTap = viewModel::clearSelection,
                                            onNodeDragStart = viewModel::beginNodeDrag,
                                            onNodeDragMove = viewModel::moveNode,
                                            onNodeDragEnd = viewModel::finishNodeDrag,
                                            onToggleInput = viewModel::toggleInputNode,
                                            onRenameNode = viewModel::renameSelectedNode,
                                            onDeleteSelected = viewModel::deleteSelected,
                                            onCancelWire = viewModel::cancelPendingWire
                                        )
                                        AppDestination.ANALYZE -> AnalyzeScreen(
                                            state = state,
                                            onRefresh = viewModel::recomputeAnalysis,
                                            onBuildCircuitFromExpr = viewModel::buildCircuitFromExpression,
                                            onKMapVarCountChange = viewModel::setKMapVarCount,
                                            onToggleKMapMinterm = viewModel::toggleKMapMinterm,
                                            onClearKMap = viewModel::clearKMap,
                                            onImportTruthTableToKMap = viewModel::importTruthTableOutputToKMap,
                                            onShowMessage = viewModel::showStatus
                                        )
                                        AppDestination.CIRCUITS -> CircuitsScreen(
                                            state = state,
                                            savedCircuits = savedCircuits,
                                            examples = viewModel.exampleCircuits,
                                            onSaveCircuit = viewModel::saveCurrentCircuit,
                                            onLoadSaved = viewModel::loadSavedCircuit,
                                            onDeleteSaved = viewModel::deleteSavedCircuit,
                                            onLoadExample = { doc -> viewModel.loadDocument(doc, switchToSimulate = true) },
                                            onNewBlankCircuit = {
                                                viewModel.loadDocument(CircuitDocument(name = "Untitled Circuit"), switchToSimulate = true)
                                            },
                                            onExportJsonString = viewModel::currentJson,
                                            onImportJsonString = viewModel::importFromJson,
                                            onShowMessage = viewModel::showStatus
                                        )
                                        AppDestination.LEARN -> LearnScreen(
                                            onTryOnCanvas = { type ->
                                                viewModel.addComponent(type)
                                                viewModel.navigateTo(AppDestination.SIMULATE)
                                            }
                                        )
                                    }
                                }
                            }
                        }
                    }

                    // Splash Screen Overlay
                    AnimatedVisibility(
                        visible = state.showSplash,
                        exit = fadeOut()
                    ) {
                        SplashScreen(onFinished = viewModel::dismissSplash)
                    }

                    if (state.showAbout) {
                        AboutDialog(onDismiss = { viewModel.setShowAbout(false) })
                    }
                }
            }
        }
    }
}

private data class NavItem(
    val destination: AppDestination,
    val label: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector
)
