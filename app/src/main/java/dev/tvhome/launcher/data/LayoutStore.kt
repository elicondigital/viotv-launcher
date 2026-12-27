package dev.tvhome.launcher.data

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject

class LayoutStore(context: Context) {
    private val prefs = context.applicationContext.getSharedPreferences(PREFS, Context.MODE_PRIVATE)

    fun load(): LayoutState {
        val raw = prefs.getString(KEY_LAYOUT, null) ?: return LayoutEngine.defaults()
        val decoded = runCatching { decode(raw) }.getOrElse { LayoutEngine.defaults() }
        val migrated = LayoutEngine.ensureBuiltInRows(decoded)
        if (migrated != decoded || !raw.contains("\"id\":\"tv\"") && !raw.contains("\"id\": \"tv\"")) {
            save(migrated)
        }
        return migrated
    }

    fun save(state: LayoutState) {
        prefs.edit().putString(KEY_LAYOUT, encode(state)).apply()
    }

    private fun encode(state: LayoutState): String {
        val rows = JSONArray()
        state.rows.forEach { row ->
            rows.put(
                JSONObject()
                    .put("id", row.id)
                    .put("title", row.title)
                    .put("builtIn", row.builtIn),
            )
        }

        val assignments = JSONObject()
        state.assignments.forEach { (pkg, rowId) -> assignments.put(pkg, rowId) }

        val order = JSONObject()
        state.order.forEach { (rowId, packages) ->
            order.put(rowId, JSONArray(packages))
        }

        val hidden = JSONArray()
        state.hidden.forEach { hidden.put(it) }

        return JSONObject()
            .put("rows", rows)
            .put("assignments", assignments)
            .put("order", order)
            .put("hidden", hidden)
            .put("use24HourClock", state.use24HourClock)
            .toString()
    }

    private fun decode(raw: String): LayoutState {
        val json = JSONObject(raw)
        val rowsJson = json.optJSONArray("rows") ?: JSONArray()
        val rows = buildList {
            for (i in 0 until rowsJson.length()) {
                val row = rowsJson.getJSONObject(i)
                add(
                    RowDef(
                        id = row.getString("id"),
                        title = row.getString("title"),
                        builtIn = row.optBoolean("builtIn", row.getString("id") in DefaultRows.builtInIds),
                    ),
                )
            }
        }.ifEmpty { DefaultRows.builtIn }

        val assignmentsJson = json.optJSONObject("assignments") ?: JSONObject()
        val assignments = buildMap {
            assignmentsJson.keys().forEach { key ->
                put(key, assignmentsJson.getString(key))
            }
        }

        val orderJson = json.optJSONObject("order") ?: JSONObject()
        val order = buildMap {
            orderJson.keys().forEach { rowId ->
                val array = orderJson.getJSONArray(rowId)
                put(rowId, List(array.length()) { index -> array.getString(index) })
            }
        }

        val hiddenJson = json.optJSONArray("hidden") ?: JSONArray()
        val hidden = buildSet {
            for (i in 0 until hiddenJson.length()) {
                add(hiddenJson.getString(i))
            }
        }

        return LayoutEngine.ensureBuiltInRows(
            LayoutState(
                rows = rows,
                assignments = assignments,
                order = order,
                hidden = hidden,
                use24HourClock = json.optBoolean("use24HourClock", false),
            ),
        )
    }

    companion object {
        private const val PREFS = "tv_home_layout"
        private const val KEY_LAYOUT = "layout_json"
    }
}
