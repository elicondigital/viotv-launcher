package dev.tvhome.launcher.data

import android.content.Context

class WatchNextStore(context: Context) {
    private val prefs = context.applicationContext.getSharedPreferences(PREFS, Context.MODE_PRIVATE)

    fun dismissedIds(): Set<Long> {
        return prefs.getStringSet(KEY_DISMISSED, emptySet()).orEmpty()
            .mapNotNull { it.toLongOrNull() }
            .toSet()
    }

    fun dismiss(id: Long) {
        val next = dismissedIds() + id
        prefs.edit().putStringSet(KEY_DISMISSED, next.map { it.toString() }.toSet()).apply()
    }

    companion object {
        private const val PREFS = "tv_home_watch_next"
        private const val KEY_DISMISSED = "dismissed_ids"
    }
}
