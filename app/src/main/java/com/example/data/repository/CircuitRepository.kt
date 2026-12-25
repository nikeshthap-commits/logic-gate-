package com.example.data.repository

import com.example.data.db.SavedCircuitDao
import com.example.data.db.SavedCircuitEntity
import com.example.data.json.CircuitJsonCodec
import com.example.data.model.CircuitDocument
import com.example.engine.CircuitExamples
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import java.util.UUID

data class SavedCircuitSummary(
    val id: String,
    val name: String,
    val description: String,
    val nodeCount: Int,
    val wireCount: Int,
    val updatedAt: Long,
    val jsonPayload: String
)

class CircuitRepository(private val dao: SavedCircuitDao) {

    val savedCircuits: Flow<List<SavedCircuitSummary>> = dao.observeAll().map { list ->
        list.map { e ->
            SavedCircuitSummary(
                id = e.id,
                name = e.name,
                description = e.description,
                nodeCount = e.nodeCount,
                wireCount = e.wireCount,
                updatedAt = e.updatedAt,
                jsonPayload = e.jsonPayload
            )
        }
    }

    val exampleCircuits: List<CircuitDocument> = CircuitExamples.all

    suspend fun saveCircuit(document: CircuitDocument, nameOverride: String? = null, descOverride: String? = null): CircuitDocument {
        val saveId = if (document.id == "unsaved" || document.id.startsWith("ex_")) {
            "user_${UUID.randomUUID().toString().take(8)}"
        } else {
            document.id
        }
        val finalized = document.copy(
            id = saveId,
            name = (nameOverride ?: document.name).trim().ifBlank { "Untitled Circuit" },
            description = (descOverride ?: document.description).trim(),
            updatedAt = System.currentTimeMillis()
        )
        val json = CircuitJsonCodec.encode(finalized)
        dao.upsert(
            SavedCircuitEntity(
                id = finalized.id,
                name = finalized.name,
                description = finalized.description,
                jsonPayload = json,
                nodeCount = finalized.nodes.size,
                wireCount = finalized.wires.size,
                updatedAt = finalized.updatedAt
            )
        )
        return finalized
    }

    suspend fun loadCircuit(id: String): Result<CircuitDocument> {
        val entity = dao.getById(id) ?: return Result.failure(IllegalStateException("Circuit not found on device."))
        return CircuitJsonCodec.decode(entity.jsonPayload)
    }

    suspend fun deleteCircuit(id: String) {
        dao.deleteById(id)
    }

    fun exportJson(document: CircuitDocument): String = CircuitJsonCodec.encode(document)

    fun importJson(rawJson: String): Result<CircuitDocument> = CircuitJsonCodec.decode(rawJson)
}
