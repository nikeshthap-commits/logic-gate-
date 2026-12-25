package com.example.ui.state

import android.app.Application
import android.content.Context
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.db.AppDatabase
import com.example.data.model.CircuitDocument
import com.example.data.model.CircuitNode
import com.example.data.model.ComponentType
import com.example.data.model.FlipFlopMemory
import com.example.data.model.GRID_SIZE
import com.example.data.model.KMapResult
import com.example.data.model.PinRef
import com.example.data.model.SimulationResult
import com.example.data.model.TruthTableResult
import com.example.data.model.Wire
import com.example.data.repository.CircuitRepository
import com.example.data.repository.SavedCircuitSummary
import com.example.engine.BooleanExpressionEngine
import com.example.engine.CircuitExamples
import com.example.engine.KarnaughMapEngine
import com.example.engine.SimulationEngine
import com.example.engine.TruthTableGenerator
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.util.UUID

enum class AppDestination(val route: String) {
    SIMULATE("simulate"),
    ANALYZE("analyze"),
    CIRCUITS("circuits"),
    LEARN("learn")
}

data class SimulatorUiState(
    val document: CircuitDocument = CircuitExamples.defaultWorkspace(),
    val simulation: SimulationResult = SimulationResult(),
    val isRunning: Boolean = true,
    val clockHigh: Boolean = false,
    val clockFrequencyHz: Float = 1.0f,
    val snapToGrid: Boolean = true,
    val darkTheme: Boolean = true,
    val selectedNodeId: String? = null,
    val selectedWireId: String? = null,
    val pendingWireStart: PinRef? = null,
    val canUndo: Boolean = false,
    val canRedo: Boolean = false,
    val activeDestination: AppDestination = AppDestination.SIMULATE,
    val truthTable: TruthTableResult = TruthTableResult(emptyList(), emptyList(), emptyList()),
    val derivedExpressions: Map<String, String> = emptyMap(),
    val expressionError: String? = null,
    val kMapVarCount: Int = 3,
    val kMapMinterms: Set<Int> = setOf(1, 3, 5, 7),
    val kMapResult: KMapResult = KarnaughMapEngine.solve(3, setOf(1, 3, 5, 7)),
    val statusMessage: String? = null,
    val showSplash: Boolean = true,
    val showAbout: Boolean = false
)

class SimulatorViewModel(application: Application) : AndroidViewModel(application) {

    private val prefs = application.getSharedPreferences("gatelab_prefs", Context.MODE_PRIVATE)
    private val repository = CircuitRepository(AppDatabase.getInstance(application).savedCircuitDao())

    val savedCircuits: StateFlow<List<SavedCircuitSummary>> = repository.savedCircuits
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val exampleCircuits: List<CircuitDocument> = repository.exampleCircuits

    private val undoStack = ArrayDeque<CircuitDocument>()
    private val redoStack = ArrayDeque<CircuitDocument>()
    private var flipFlopMemory: Map<String, FlipFlopMemory> = emptyMap()
    private var previousOutputs: Map<String, List<Boolean>> = emptyMap()
    private var clockJob: Job? = null
    private var pulseJobs = mutableMapOf<String, Job>()

    private val _uiState = MutableStateFlow(
        SimulatorUiState(
            darkTheme = prefs.getBoolean("dark_theme", true),
            snapToGrid = prefs.getBoolean("snap_to_grid", true)
        )
    )
    val uiState: StateFlow<SimulatorUiState> = _uiState.asStateFlow()

    init {
        recomputeSimulation()
        recomputeAnalysis()
        startClockLoop()
    }

    fun dismissSplash() {
        _uiState.update { it.copy(showSplash = false) }
    }

    fun setShowAbout(show: Boolean) {
        _uiState.update { it.copy(showAbout = show) }
    }

    fun navigateTo(destination: AppDestination) {
        _uiState.update { it.copy(activeDestination = destination) }
        if (destination == AppDestination.ANALYZE) {
            recomputeAnalysis()
        }
    }

    fun toggleTheme() {
        val next = !_uiState.value.darkTheme
        prefs.edit().putBoolean("dark_theme", next).apply()
        _uiState.update { it.copy(darkTheme = next) }
    }

    fun toggleSnapToGrid() {
        val next = !_uiState.value.snapToGrid
        prefs.edit().putBoolean("snap_to_grid", next).apply()
        _uiState.update { it.copy(snapToGrid = next) }
    }

    fun toggleRunning() {
        val next = !_uiState.value.isRunning
        _uiState.update { it.copy(isRunning = next) }
        if (next) {
            recomputeSimulation()
            startClockLoop()
        } else {
            clockJob?.cancel()
            clockJob = null
        }
    }

    fun stepClock() {
        val nextClk = !_uiState.value.clockHigh
        _uiState.update { it.copy(clockHigh = nextClk) }
        recomputeSimulation(forceRun = true)
    }

    fun setClockFrequency(hz: Float) {
        _uiState.update { it.copy(clockFrequencyHz = hz.coerceIn(0.5f, 4f)) }
        if (_uiState.value.isRunning) startClockLoop()
    }

    private fun startClockLoop() {
        clockJob?.cancel()
        clockJob = viewModelScope.launch {
            while (_uiState.value.isRunning) {
                val halfPeriodMs = (500f / _uiState.value.clockFrequencyHz).toLong().coerceIn(120L, 1200L)
                delay(halfPeriodMs)
                val hasClock = _uiState.value.document.nodes.any { it.type == ComponentType.CLOCK }
                if (hasClock && _uiState.value.isRunning) {
                    _uiState.update { it.copy(clockHigh = !it.clockHigh) }
                    recomputeSimulation(forceRun = true)
                }
            }
        }
    }

    // -------------------------
    // Undo / Redo helpers
    // -------------------------

    private fun pushUndoSnapshot(snapshot: CircuitDocument) {
        undoStack.addLast(snapshot)
        if (undoStack.size > 50) undoStack.removeFirst()
        redoStack.clear()
        updateUndoFlags()
    }

    private fun updateUndoFlags() {
        _uiState.update {
            it.copy(canUndo = undoStack.isNotEmpty(), canRedo = redoStack.isNotEmpty())
        }
    }

    fun undo() {
        val prev = undoStack.removeLastOrNull() ?: return
        redoStack.addLast(_uiState.value.document)
        _uiState.update {
            it.copy(
                document = prev,
                selectedNodeId = null,
                selectedWireId = null,
                pendingWireStart = null,
                canUndo = undoStack.isNotEmpty(),
                canRedo = redoStack.isNotEmpty()
            )
        }
        recomputeSimulation(forceRun = true)
        recomputeAnalysis()
    }

    fun redo() {
        val next = redoStack.removeLastOrNull() ?: return
        undoStack.addLast(_uiState.value.document)
        _uiState.update {
            it.copy(
                document = next,
                selectedNodeId = null,
                selectedWireId = null,
                pendingWireStart = null,
                canUndo = undoStack.isNotEmpty(),
                canRedo = redoStack.isNotEmpty()
            )
        }
        recomputeSimulation(forceRun = true)
        recomputeAnalysis()
    }

    // -------------------------
    // Node & Wire Editing
    // -------------------------

    fun addComponent(type: ComponentType, preferredX: Float = 168f, preferredY: Float = 168f) {
        val doc = _uiState.value.document
        pushUndoSnapshot(doc)
        val existingCount = doc.nodes.count { it.type == type }
        val offset = (existingCount % 5) * GRID_SIZE
        val label = when {
            type == ComponentType.TOGGLE_SWITCH || type == ComponentType.PUSH_BUTTON -> {
                val letters = "ABCDEFGH"
                letters.getOrNull(doc.nodes.count { it.type == ComponentType.TOGGLE_SWITCH || it.type == ComponentType.PUSH_BUTTON })?.toString()
                    ?: "SW${existingCount + 1}"
            }
            type == ComponentType.LED || type == ComponentType.PROBE -> {
                val outCount = doc.nodes.count { it.type == ComponentType.LED || it.type == ComponentType.PROBE }
                if (outCount == 0) "Y" else "Y${outCount + 1}"
            }
            else -> type.shortName
        }
        val rawNode = CircuitNode(
            id = "n_${UUID.randomUUID().toString().take(8)}",
            type = type,
            x = preferredX + offset,
            y = preferredY + offset,
            label = label
        )
        val newNode = if (_uiState.value.snapToGrid) rawNode.snapped() else rawNode
        _uiState.update {
            it.copy(
                document = doc.copy(nodes = doc.nodes + newNode, updatedAt = System.currentTimeMillis()),
                selectedNodeId = newNode.id,
                selectedWireId = null,
                pendingWireStart = null
            )
        }
        recomputeSimulation(forceRun = true)
    }

    fun selectNode(nodeId: String?) {
        _uiState.update { it.copy(selectedNodeId = nodeId, selectedWireId = null) }
    }

    fun selectWire(wireId: String?) {
        _uiState.update { it.copy(selectedWireId = wireId, selectedNodeId = null) }
    }

    fun clearSelection() {
        _uiState.update { it.copy(selectedNodeId = null, selectedWireId = null, pendingWireStart = null) }
    }

    fun beginNodeDrag(nodeId: String) {
        pushUndoSnapshot(_uiState.value.document)
        _uiState.update { it.copy(selectedNodeId = nodeId, selectedWireId = null) }
    }

    fun moveNode(nodeId: String, newX: Float, newY: Float) {
        _uiState.update { state ->
            val updated = state.document.nodes.map { n ->
                if (n.id == nodeId) n.copy(x = newX, y = newY) else n
            }
            state.copy(document = state.document.copy(nodes = updated))
        }
    }

    fun finishNodeDrag(nodeId: String) {
        if (!_uiState.value.snapToGrid) return
        _uiState.update { state ->
            val updated = state.document.nodes.map { n ->
                if (n.id == nodeId) n.snapped() else n
            }
            state.copy(document = state.document.copy(nodes = updated))
        }
    }

    fun toggleInputNode(nodeId: String) {
        val node = _uiState.value.document.nodes.firstOrNull { it.id == nodeId } ?: return
        when (node.type) {
            ComponentType.TOGGLE_SWITCH -> {
                _uiState.update { state ->
                    val updated = state.document.nodes.map {
                        if (it.id == nodeId) it.copy(stateValue = !it.stateValue) else it
                    }
                    state.copy(document = state.document.copy(nodes = updated))
                }
                recomputeSimulation(forceRun = true)
            }
            ComponentType.PUSH_BUTTON -> {
                pulseJobs[nodeId]?.cancel()
                _uiState.update { state ->
                    val updated = state.document.nodes.map {
                        if (it.id == nodeId) it.copy(stateValue = true) else it
                    }
                    state.copy(document = state.document.copy(nodes = updated))
                }
                recomputeSimulation(forceRun = true)
                pulseJobs[nodeId] = viewModelScope.launch {
                    delay(450L)
                    _uiState.update { state ->
                        val updated = state.document.nodes.map {
                            if (it.id == nodeId) it.copy(stateValue = false) else it
                        }
                        state.copy(document = state.document.copy(nodes = updated))
                    }
                    recomputeSimulation(forceRun = true)
                }
            }
            else -> Unit
        }
    }

    fun renameSelectedNode(newLabel: String) {
        val nodeId = _uiState.value.selectedNodeId ?: return
        val clean = newLabel.trim().take(10)
        if (clean.isEmpty()) return
        pushUndoSnapshot(_uiState.value.document)
        _uiState.update { state ->
            val updated = state.document.nodes.map {
                if (it.id == nodeId) it.copy(label = clean) else it
            }
            state.copy(document = state.document.copy(nodes = updated))
        }
        recomputeAnalysis()
    }

    fun deleteSelected() {
        val state = _uiState.value
        val nodeId = state.selectedNodeId
        val wireId = state.selectedWireId
        if (nodeId != null) {
            pushUndoSnapshot(state.document)
            _uiState.update {
                it.copy(
                    document = it.document.copy(
                        nodes = it.document.nodes.filterNot { n -> n.id == nodeId },
                        wires = it.document.wires.filterNot { w -> w.fromNodeId == nodeId || w.toNodeId == nodeId }
                    ),
                    selectedNodeId = null,
                    pendingWireStart = null
                )
            }
            recomputeSimulation(forceRun = true)
            recomputeAnalysis()
        } else if (wireId != null) {
            pushUndoSnapshot(state.document)
            _uiState.update {
                it.copy(
                    document = it.document.copy(
                        wires = it.document.wires.filterNot { w -> w.id == wireId }
                    ),
                    selectedWireId = null
                )
            }
            recomputeSimulation(forceRun = true)
            recomputeAnalysis()
        }
    }

    fun onPinTapped(pin: PinRef) {
        val pending = _uiState.value.pendingWireStart
        if (pending == null) {
            _uiState.update {
                it.copy(pendingWireStart = pin, selectedNodeId = pin.nodeId, selectedWireId = null)
            }
            return
        }
        // Tapping same pin cancels pending wire
        if (pending == pin) {
            _uiState.update { it.copy(pendingWireStart = null) }
            return
        }
        // Cannot connect output-to-output or input-to-input
        if (pending.isOutput == pin.isOutput) {
            _uiState.update {
                it.copy(
                    pendingWireStart = pin,
                    statusMessage = "Connect an output pin (right) to an input pin (left)."
                )
            }
            return
        }
        val outPin = if (pending.isOutput) pending else pin
        val inPin = if (pending.isOutput) pin else pending
        val doc = _uiState.value.document

        // Avoid exact duplicate wire
        val exists = doc.wires.any {
            it.fromNodeId == outPin.nodeId && it.fromPin == outPin.pinIndex &&
                it.toNodeId == inPin.nodeId && it.toPin == inPin.pinIndex
        }
        if (exists) {
            _uiState.update { it.copy(pendingWireStart = null, statusMessage = "That wire already exists.") }
            return
        }

        pushUndoSnapshot(doc)
        val newWire = Wire(
            id = "w_${UUID.randomUUID().toString().take(8)}",
            fromNodeId = outPin.nodeId,
            fromPin = outPin.pinIndex,
            toNodeId = inPin.nodeId,
            toPin = inPin.pinIndex
        )
        _uiState.update {
            it.copy(
                document = doc.copy(wires = doc.wires + newWire, updatedAt = System.currentTimeMillis()),
                pendingWireStart = null,
                selectedWireId = newWire.id,
                selectedNodeId = null
            )
        }
        recomputeSimulation(forceRun = true)
        recomputeAnalysis()
    }

    fun cancelPendingWire() {
        _uiState.update { it.copy(pendingWireStart = null) }
    }

    fun clearCanvas() {
        if (_uiState.value.document.nodes.isEmpty()) return
        pushUndoSnapshot(_uiState.value.document)
        flipFlopMemory = emptyMap()
        previousOutputs = emptyMap()
        _uiState.update {
            it.copy(
                document = CircuitDocument(name = "Untitled Circuit"),
                selectedNodeId = null,
                selectedWireId = null,
                pendingWireStart = null,
                statusMessage = "Canvas cleared"
            )
        }
        recomputeSimulation(forceRun = true)
        recomputeAnalysis()
    }

    // -------------------------
    // Simulation & Analysis
    // -------------------------

    fun recomputeSimulation(forceRun: Boolean = false) {
        val state = _uiState.value
        if (!state.isRunning && !forceRun) return
        val result = SimulationEngine.simulate(
            document = state.document,
            previousMemory = flipFlopMemory,
            previousOutputs = previousOutputs,
            clockHigh = state.clockHigh
        )
        flipFlopMemory = result.flipFlopMemory
        previousOutputs = result.nodeOutputs
        _uiState.update { it.copy(simulation = result) }
    }

    fun recomputeAnalysis() {
        val doc = _uiState.value.document
        val table = TruthTableGenerator.generate(doc)
        val exprRes = BooleanExpressionEngine.generateFromCircuit(doc)
        _uiState.update {
            it.copy(
                truthTable = table,
                derivedExpressions = exprRes.getOrDefault(emptyMap()),
                expressionError = exprRes.exceptionOrNull()?.message
            )
        }
    }

    fun buildCircuitFromExpression(expr: String): Result<Unit> {
        val built = BooleanExpressionEngine.buildCircuitFromExpression(expr)
        return built.map { doc ->
            loadDocument(doc, switchToSimulate = true)
            _uiState.update { it.copy(statusMessage = "Built circuit from expression") }
        }
    }

    fun setKMapVarCount(count: Int) {
        val n = count.coerceIn(2, 4)
        val maxVal = (1 shl n) - 1
        val filtered = _uiState.value.kMapMinterms.filter { it <= maxVal }.toSet()
        _uiState.update {
            it.copy(
                kMapVarCount = n,
                kMapMinterms = filtered,
                kMapResult = KarnaughMapEngine.solve(n, filtered)
            )
        }
    }

    fun toggleKMapMinterm(minterm: Int) {
        val next = _uiState.value.kMapMinterms.toMutableSet()
        if (!next.add(minterm)) next.remove(minterm)
        val n = _uiState.value.kMapVarCount
        _uiState.update {
            it.copy(
                kMapMinterms = next,
                kMapResult = KarnaughMapEngine.solve(n, next)
            )
        }
    }

    fun clearKMap() {
        val n = _uiState.value.kMapVarCount
        _uiState.update {
            it.copy(
                kMapMinterms = emptySet(),
                kMapResult = KarnaughMapEngine.solve(n, emptySet())
            )
        }
    }

    fun importTruthTableOutputToKMap(outputIndex: Int = 0) {
        val table = _uiState.value.truthTable
        val n = table.inputLabels.size
        if (n !in 2..4 || table.rows.isEmpty()) {
            _uiState.update { it.copy(statusMessage = "Need a 2–4 input combinational circuit to load K-map.") }
            return
        }
        val minterms = mutableSetOf<Int>()
        table.rows.forEachIndexed { rowIdx, row ->
            if (row.outputs.getOrElse(outputIndex) { false }) minterms.add(rowIdx)
        }
        _uiState.update {
            it.copy(
                kMapVarCount = n,
                kMapMinterms = minterms,
                kMapResult = KarnaughMapEngine.solve(n, minterms, table.inputLabels),
                statusMessage = "Loaded ${table.outputLabels.getOrElse(outputIndex) { "Y" }} into K-map"
            )
        }
    }

    // -------------------------
    // Save / Load / Import / Export
    // -------------------------

    fun loadDocument(doc: CircuitDocument, switchToSimulate: Boolean = true) {
        pushUndoSnapshot(_uiState.value.document)
        flipFlopMemory = emptyMap()
        previousOutputs = emptyMap()
        _uiState.update {
            it.copy(
                document = doc,
                selectedNodeId = null,
                selectedWireId = null,
                pendingWireStart = null,
                activeDestination = if (switchToSimulate) AppDestination.SIMULATE else it.activeDestination,
                statusMessage = "Loaded \"${doc.name}\""
            )
        }
        recomputeSimulation(forceRun = true)
        recomputeAnalysis()
    }

    fun saveCurrentCircuit(name: String, description: String) {
        viewModelScope.launch {
            val saved = repository.saveCircuit(_uiState.value.document, name, description)
            _uiState.update {
                it.copy(
                    document = saved,
                    statusMessage = "Saved \"${saved.name}\" to device"
                )
            }
        }
    }

    fun loadSavedCircuit(id: String) {
        viewModelScope.launch {
            repository.loadCircuit(id)
                .onSuccess { loadDocument(it, switchToSimulate = true) }
                .onFailure { e -> _uiState.update { it.copy(statusMessage = e.message ?: "Load failed") } }
        }
    }

    fun deleteSavedCircuit(id: String) {
        viewModelScope.launch {
            repository.deleteCircuit(id)
            _uiState.update { it.copy(statusMessage = "Circuit deleted from device") }
        }
    }

    fun currentJson(): String = repository.exportJson(_uiState.value.document)

    fun importFromJson(rawJson: String): Result<Unit> {
        return repository.importJson(rawJson).map { doc ->
            loadDocument(doc, switchToSimulate = true)
            _uiState.update { it.copy(statusMessage = "Imported \"${doc.name}\"") }
        }.onFailure { e ->
            _uiState.update { it.copy(statusMessage = "Invalid JSON: ${e.message}") }
        }
    }

    fun consumeStatusMessage() {
        _uiState.update { it.copy(statusMessage = null) }
    }

    fun showStatus(message: String) {
        _uiState.update { it.copy(statusMessage = message) }
    }

    override fun onCleared() {
        clockJob?.cancel()
        pulseJobs.values.forEach { it.cancel() }
        super.onCleared()
    }
}
