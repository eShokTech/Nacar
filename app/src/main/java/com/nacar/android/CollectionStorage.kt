package com.nacar.android

import android.content.Context
import com.nacar.engine.CollectionState
import com.nacar.engine.DuplicateConversion
import com.nacar.engine.PackOpeningRecord
import org.json.JSONArray
import org.json.JSONObject

/**
 * Local durable storage for the player's collection.
 *
 * The collection schema is versioned independently from the APK version. Writes are
 * synchronous (commit) so a completed reward/opening is persisted before the UI proceeds.
 */
class CollectionStorage(context: Context) {
    private val preferences = context.applicationContext.getSharedPreferences(
        PREFERENCES_NAME,
        Context.MODE_PRIVATE
    )

    @Synchronized
    fun load(): CollectionState {
        val schemaVersion = preferences.getInt(KEY_SCHEMA_VERSION, 0)
        check(schemaVersion <= CURRENT_SCHEMA_VERSION) {
            "La colección fue guardada por una versión más nueva de NÁCAR."
        }

        val raw = preferences.getString(KEY_STATE, null)
        if (raw.isNullOrBlank()) {
            val initial = CollectionState()
            saveInternal(initial)
            return initial
        }

        val parsed = decode(JSONObject(raw))
        if (schemaVersion < CURRENT_SCHEMA_VERSION) {
            // Version 0 had no persisted collection data. Preserve any readable state
            // and advance the schema marker instead of resetting the player's inventory.
            saveInternal(parsed)
        }
        return parsed
    }

    @Synchronized
    fun save(state: CollectionState) {
        saveInternal(state)
    }

    @Synchronized
    fun update(transform: (CollectionState) -> CollectionState): CollectionState {
        val updated = transform(load())
        saveInternal(updated)
        return updated
    }

    private fun saveInternal(state: CollectionState) {
        val committed = preferences.edit()
            .putString(KEY_STATE, encode(state).toString())
            .putInt(KEY_SCHEMA_VERSION, CURRENT_SCHEMA_VERSION)
            .commit()
        check(committed) { "No se pudo guardar la colección de NÁCAR." }
    }

    private fun encode(state: CollectionState): JSONObject {
        val inventory = JSONObject()
        state.ownedPrintings.forEach { (printingId, count) -> inventory.put(printingId, count) }

        val packs = JSONArray()
        state.packHistory.forEach { record ->
            packs.put(JSONObject()
                .put("openingId", record.openingId)
                .put("openedAtEpochMillis", record.openedAtEpochMillis)
                .put("printingIds", JSONArray(record.printingIds)))
        }

        val conversions = JSONArray()
        state.conversionHistory.forEach { conversion ->
            conversions.put(JSONObject()
                .put("printingId", conversion.printingId)
                .put("fragmentsAwarded", conversion.fragmentsAwarded)
                .put("convertedAtEpochMillis", conversion.convertedAtEpochMillis))
        }

        return JSONObject()
            .put("fragments", state.fragments)
            .put("ownedPrintings", inventory)
            .put("packHistory", packs)
            .put("conversionHistory", conversions)
    }

    private fun decode(json: JSONObject): CollectionState {
        val inventoryJson = json.optJSONObject("ownedPrintings") ?: JSONObject()
        val inventory = buildMap {
            val keys = inventoryJson.keys()
            while (keys.hasNext()) {
                val key = keys.next()
                put(key, inventoryJson.optInt(key, 0))
            }
        }

        val packsJson = json.optJSONArray("packHistory") ?: JSONArray()
        val packs = buildList {
            for (index in 0 until packsJson.length()) {
                val item = packsJson.optJSONObject(index) ?: continue
                val idsJson = item.optJSONArray("printingIds") ?: JSONArray()
                val ids = buildList {
                    for (cardIndex in 0 until idsJson.length()) {
                        val id = idsJson.optString(cardIndex)
                        if (id.isNotBlank()) add(id)
                    }
                }
                if (ids.size == 6) {
                    add(PackOpeningRecord(
                        openingId = item.optString("openingId"),
                        openedAtEpochMillis = item.optLong("openedAtEpochMillis"),
                        printingIds = ids
                    ))
                }
            }
        }

        val conversionsJson = json.optJSONArray("conversionHistory") ?: JSONArray()
        val conversions = buildList {
            for (index in 0 until conversionsJson.length()) {
                val item = conversionsJson.optJSONObject(index) ?: continue
                val printingId = item.optString("printingId")
                if (printingId.isNotBlank()) {
                    add(DuplicateConversion(
                        printingId = printingId,
                        fragmentsAwarded = item.optLong("fragmentsAwarded"),
                        convertedAtEpochMillis = item.optLong("convertedAtEpochMillis")
                    ))
                }
            }
        }

        return CollectionState(
            fragments = json.optLong("fragments", 0L).coerceAtLeast(0L),
            ownedPrintings = inventory.filterValues { it >= 0 },
            packHistory = packs,
            conversionHistory = conversions
        )
    }

    private companion object {
        const val PREFERENCES_NAME = "nacar_player_collection"
        const val KEY_SCHEMA_VERSION = "schema_version"
        const val KEY_STATE = "collection_state"
        const val CURRENT_SCHEMA_VERSION = 1
    }
}
