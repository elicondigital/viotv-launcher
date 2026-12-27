package dev.tvhome.launcher.data

import android.content.Context
import android.os.Environment
import org.json.JSONArray
import org.json.JSONObject
import java.io.File

data class LauncherBackup(
    val version: Int = VERSION,
    val layout: LayoutState,
    val watchlist: List<DiscoverTitle>,
    val continueWatching: List<ContinueItem>,
    val seen: Set<String>,
    val dismissed: Set<String>,
    val continueDismissed: Set<String>,
    val weatherCityId: String,
    val weatherFahrenheit: Boolean,
    val header: HeaderPrefs,
) {
    companion object {
        const val VERSION = 1
        const val FILE_NAME = "tvhome-backup.json"
    }
}

data class BackupWriteResult(
    val path: String,
    val ok: Boolean,
    val message: String,
)

object LauncherBackupCodec {
    fun encode(backup: LauncherBackup): String {
        val layout = JSONObject()
            .put("rows", JSONArray().also { rows ->
                backup.layout.rows.forEach { row ->
                    rows.put(
                        JSONObject()
                            .put("id", row.id)
                            .put("title", row.title)
                            .put("builtIn", row.builtIn),
                    )
                }
            })
            .put("assignments", JSONObject().also { obj ->
                backup.layout.assignments.forEach { (pkg, rowId) -> obj.put(pkg, rowId) }
            })
            .put("order", JSONObject().also { obj ->
                backup.layout.order.forEach { (rowId, packages) -> obj.put(rowId, JSONArray(packages)) }
            })
            .put("hidden", JSONArray(backup.layout.hidden.toList()))
            .put("use24HourClock", backup.layout.use24HourClock)

        return JSONObject()
            .put("version", backup.version)
            .put("layout", layout)
            .put("watchlist", JSONArray(LibraryCodec.encodeTitles(backup.watchlist)))
            .put("continueWatching", JSONArray(ContinueCodec.encode(backup.continueWatching)))
            .put("seen", JSONArray(backup.seen.toList()))
            .put("dismissed", JSONArray(backup.dismissed.toList()))
            .put("continueDismissed", JSONArray(backup.continueDismissed.toList()))
            .put(
                "weather",
                JSONObject()
                    .put("cityId", backup.weatherCityId)
                    .put("useFahrenheit", backup.weatherFahrenheit),
            )
            .put("dynamicBackdrops", backup.header.dynamicBackdrops)
            .put("showBtcWidget", backup.header.showBtcWidget)
            .put("showF1Widget", backup.header.showF1Widget)
            .toString(2)
    }

    fun decode(raw: String): LauncherBackup? {
        return runCatching {
            val obj = JSONObject(raw)
            val layoutObj = obj.optJSONObject("layout") ?: JSONObject()
            val weather = obj.optJSONObject("weather") ?: JSONObject()
            LauncherBackup(
                version = obj.optInt("version", LauncherBackup.VERSION),
                layout = decodeLayout(layoutObj),
                watchlist = LibraryCodec.decodeTitles(obj.optJSONArray("watchlist")?.toString()),
                continueWatching = ContinueCodec.decode(obj.optJSONArray("continueWatching")?.toString()),
                seen = decodeKeys(obj.optJSONArray("seen")),
                dismissed = decodeKeys(obj.optJSONArray("dismissed")),
                continueDismissed = decodeKeys(obj.optJSONArray("continueDismissed")),
                weatherCityId = weather.optString("cityId").ifBlank { CyprusCities.nicosia.id },
                weatherFahrenheit = weather.optBoolean("useFahrenheit", false),
                header = HeaderPrefs(
                    dynamicBackdrops = obj.optBoolean("dynamicBackdrops", true),
                    showBtcWidget = obj.optBoolean("showBtcWidget", true),
                    showF1Widget = obj.optBoolean("showF1Widget", true),
                ),
            )
        }.getOrNull()
    }

    fun containsSecrets(raw: String): Boolean {
        val lower = raw.lowercase()
        return lower.contains("plextoken") ||
            lower.contains("plex_token") ||
            lower.contains("accesstoken") ||
            lower.contains("x-plex-token") ||
            lower.contains("tmdbapikey") ||
            lower.contains("tmdb_api_key")
    }

    private fun decodeLayout(json: JSONObject): LayoutState {
        val rowsJson = json.optJSONArray("rows") ?: JSONArray()
        val rows = buildList {
            for (i in 0 until rowsJson.length()) {
                val row = rowsJson.optJSONObject(i) ?: continue
                val id = row.optString("id")
                if (id.isBlank()) continue
                add(
                    RowDef(
                        id = id,
                        title = row.optString("title").ifBlank { id },
                        builtIn = row.optBoolean("builtIn", id in DefaultRows.builtInIds),
                    ),
                )
            }
        }.ifEmpty { DefaultRows.builtIn }
        val assignmentsJson = json.optJSONObject("assignments") ?: JSONObject()
        val assignments = buildMap {
            assignmentsJson.keys().forEach { key -> put(key, assignmentsJson.getString(key)) }
        }
        val orderJson = json.optJSONObject("order") ?: JSONObject()
        val order = buildMap {
            orderJson.keys().forEach { rowId ->
                val array = orderJson.optJSONArray(rowId) ?: JSONArray()
                put(rowId, List(array.length()) { index -> array.getString(index) })
            }
        }
        return LayoutEngine.ensureBuiltInRows(
            LayoutState(
                rows = rows,
                assignments = assignments,
                order = order,
                hidden = decodeKeys(json.optJSONArray("hidden")),
                use24HourClock = json.optBoolean("use24HourClock", false),
            ),
        )
    }

    private fun decodeKeys(array: JSONArray?): Set<String> {
        if (array == null) return emptySet()
        return buildSet {
            for (i in 0 until array.length()) {
                val key = array.optString(i)
                if (key.isNotBlank()) add(key)
            }
        }
    }
}

object LauncherBackupFiles {
    fun candidateFiles(context: Context): List<File> {
        val download = Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DOWNLOADS)
        return listOfNotNull(
            File("/sdcard/Download/${LauncherBackup.FILE_NAME}"),
            download?.let { File(it, LauncherBackup.FILE_NAME) },
            context.getExternalFilesDir(Environment.DIRECTORY_DOWNLOADS)?.let { File(it, LauncherBackup.FILE_NAME) },
            context.getExternalFilesDir(null)?.let { File(it, LauncherBackup.FILE_NAME) },
            File(context.filesDir, LauncherBackup.FILE_NAME),
        ).distinctBy { it.absolutePath }
    }

    fun write(context: Context, json: String): BackupWriteResult {
        var lastError = "Could not write a backup file."
        for (file in candidateFiles(context)) {
            val wrote = runCatching {
                file.parentFile?.mkdirs()
                file.writeText(json)
                file.isFile && file.length() > 0L
            }.getOrElse { error ->
                lastError = error.message ?: lastError
                false
            }
            if (wrote) {
                return BackupWriteResult(
                    path = file.absolutePath,
                    ok = true,
                    message = "Backup saved to ${file.absolutePath}",
                )
            }
        }
        return BackupWriteResult(path = "", ok = false, message = lastError)
    }

    fun read(context: Context): Pair<String, String>? {
        for (file in candidateFiles(context)) {
            val raw = runCatching {
                if (file.isFile) file.readText() else null
            }.getOrNull()
            if (!raw.isNullOrBlank()) return file.absolutePath to raw
        }
        return null
    }
}
