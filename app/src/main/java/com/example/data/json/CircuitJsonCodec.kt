package com.example.data.json

import com.example.data.model.CircuitDocument
import com.example.data.model.CircuitNode
import com.example.data.model.ComponentType
import com.example.data.model.Wire
import org.json.JSONArray
import org.json.JSONObject
import java.util.UUID

/**
 * Offline JSON serializer and parser for importing/exporting circuits cleanly.
 */
object CircuitJsonCodec {

    private const val SCHEMA_VERSION = 1

    fun encode(document: CircuitDocument): String {
        val root = JSONObject()
        root.put("schemaVersion", SCHEMA_VERSION)
        root.put("app", "GateLab")
        root.put("id", document.id)
        root.put("name", document.name)
        root.put("description", document.description)
        root.put("updatedAt", document.updatedAt)

        val nodesArr = JSONArray()
        for (n in document.nodes) {
            val obj = JSONObject()
            obj.put("id", n.id)
            obj.put("type", n.type.name)
            obj.put("x", n.x.toDouble())
            obj.put("y", n.y.toDouble())
            obj.put("label", n.label)
            obj.put("stateValue", n.stateValue)
            nodesArr.put(obj)
        }
        root.put("nodes", nodesArr)

        val wiresArr = JSONArray()
        for (w in document.wires) {
            val obj = JSONObject()
            obj.put("id", w.id)
            obj.put("fromNodeId", w.fromNodeId)
            obj.put("fromPin", w.fromPin)
            obj.put("toNodeId", w.toNodeId)
            obj.put("toPin", w.toPin)
            wiresArr.put(obj)
        }
        root.put("wires", wiresArr)

        return root.toString(2)
    }

    fun decode(json: String): Result<CircuitDocument> = runCatching {
        val root = JSONObject(json)
        val id = root.optString("id").ifBlank { "imp_${UUID.randomUUID().toString().take(8)}" }
        val name = root.optString("name").ifBlank { "Imported Circuit" }
        val description = root.optString("description", "")
        val updatedAt = root.optLong("updatedAt", System.currentTimeMillis())

        val nodesArr = root.optJSONArray("nodes") ?: JSONArray()
        val nodes = mutableListOf<CircuitNode>()
        for (i in 0 until nodesArr.length()) {
            val obj = nodesArr.getJSONObject(i)
            val typeStr = obj.getString("type")
            val type = ComponentType.valueOf(typeStr)
            nodes.add(
                CircuitNode(
                    id = obj.getString("id"),
                    type = type,
                    x = obj.optDouble("x", 48.0).toFloat(),
                    y = obj.optDouble("y", 48.0).toFloat(),
                    label = obj.optString("label", type.shortName),
                    stateValue = obj.optBoolean("stateValue", false)
                )
            )
        }

        val validIds = nodes.map { it.id }.toSet()
        val wiresArr = root.optJSONArray("wires") ?: JSONArray()
        val wires = mutableListOf<Wire>()
        for (i in 0 until wiresArr.length()) {
            val obj = wiresArr.getJSONObject(i)
            val from = obj.getString("fromNodeId")
            val to = obj.getString("toNodeId")
            if (from in validIds && to in validIds) {
                wires.add(
                    Wire(
                        id = obj.optString("id", "w_${i}_${UUID.randomUUID().toString().take(4)}"),
                        fromNodeId = from,
                        fromPin = obj.optInt("fromPin", 0),
                        toNodeId = to,
                        toPin = obj.optInt("toPin", 0)
                    )
                )
            }
        }

        CircuitDocument(
            id = id,
            name = name,
            description = description,
            nodes = nodes,
            wires = wires,
            updatedAt = updatedAt
        )
    }
}
