package dev.tvhome.launcher.data

import android.content.ContentUris
import android.content.Context
import android.content.pm.PackageManager
import android.database.Cursor
import android.graphics.BitmapFactory
import android.net.Uri
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.tvprovider.media.tv.TvContractCompat

class WatchNextRepository(
    private val context: Context,
    private val store: WatchNextStore,
) {
    fun load(): List<WatchNextItem> {
        return try {
            val items = queryAll()
            WatchNextParser.visible(items, store.dismissedIds())
        } catch (_: Throwable) {
            emptyList()
        }
    }

    fun dismiss(item: WatchNextItem) {
        store.dismiss(item.id)
        try {
            val uri = ContentUris.withAppendedId(TvContractCompat.WatchNextPrograms.CONTENT_URI, item.id)
            context.contentResolver.delete(uri, null, null)
        } catch (_: Throwable) {
            // Google TV often blocks writes from sideloaded launchers.
        }
    }

    fun poster(item: WatchNextItem): ImageBitmap? {
        val uri = item.posterUri ?: return null
        return try {
            context.contentResolver.openInputStream(Uri.parse(uri))?.use { stream ->
                BitmapFactory.decodeStream(stream)?.asImageBitmap()
            }
        } catch (_: Throwable) {
            null
        }
    }

    private fun queryAll(): List<WatchNextItem> {
        val cursor = context.contentResolver.query(
            TvContractCompat.WatchNextPrograms.CONTENT_URI,
            null,
            null,
            null,
            null,
        ) ?: return emptyList()
        cursor.use {
            val items = mutableListOf<WatchNextItem>()
            while (it.moveToNext()) {
                val values = cursorValues(it)
                val packageName = values[WatchNextParser.COL_PACKAGE]?.toString().orEmpty()
                val parsed = WatchNextParser.fromMap(values, sourceLabel(packageName))
                if (parsed != null) items += parsed
            }
            return items
        }
    }

    private fun cursorValues(cursor: Cursor): Map<String, Any?> {
        return buildMap {
            for (i in 0 until cursor.columnCount) {
                val name = cursor.getColumnName(i)
                put(
                    name,
                    when (cursor.getType(i)) {
                        Cursor.FIELD_TYPE_INTEGER -> cursor.getLong(i)
                        Cursor.FIELD_TYPE_FLOAT -> cursor.getDouble(i)
                        Cursor.FIELD_TYPE_STRING -> cursor.getString(i)
                        Cursor.FIELD_TYPE_NULL -> null
                        else -> cursor.getString(i)
                    },
                )
            }
        }
    }

    private fun sourceLabel(packageName: String): String {
        if (packageName.isBlank()) return "TV"
        return try {
            val info = context.packageManager.getApplicationInfo(packageName, 0)
            context.packageManager.getApplicationLabel(info).toString()
        } catch (_: PackageManager.NameNotFoundException) {
            packageName
        } catch (_: Throwable) {
            packageName
        }
    }
}
