package dev.tvhome.launcher.data

import android.content.Context

@androidx.compose.runtime.Immutable
data class HeaderPrefs(
    val dynamicBackdrops: Boolean = true,
    val showBtcWidget: Boolean = true,
    val showF1Widget: Boolean = true,
)

class HeaderStore(context: Context) {
    private val prefs = context.applicationContext.getSharedPreferences(PREFS, Context.MODE_PRIVATE)

    fun loadPrefs(): HeaderPrefs {
        return HeaderPrefs(
            dynamicBackdrops = prefs.getBoolean(KEY_BACKDROPS, true),
            showBtcWidget = prefs.getBoolean(KEY_BTC, true),
            showF1Widget = prefs.getBoolean(KEY_F1, true),
        )
    }

    fun savePrefs(value: HeaderPrefs) {
        prefs.edit()
            .putBoolean(KEY_BACKDROPS, value.dynamicBackdrops)
            .putBoolean(KEY_BTC, value.showBtcWidget)
            .putBoolean(KEY_F1, value.showF1Widget)
            .apply()
    }

    fun loadBtc(): BtcQuote? {
        if (!prefs.contains(KEY_BTC_USD)) return null
        val change = if (prefs.contains(KEY_BTC_CHANGE)) prefs.getFloat(KEY_BTC_CHANGE, 0f).toDouble() else null
        return BtcQuote(
            usd = prefs.getFloat(KEY_BTC_USD, 0f).toDouble(),
            change24hPct = change,
            fetchedAtMs = prefs.getLong(KEY_BTC_FETCHED, 0L),
        )
    }

    fun saveBtc(quote: BtcQuote) {
        prefs.edit()
            .putFloat(KEY_BTC_USD, quote.usd.toFloat())
            .putLong(KEY_BTC_FETCHED, quote.fetchedAtMs)
            .apply {
                if (quote.change24hPct != null) {
                    putFloat(KEY_BTC_CHANGE, quote.change24hPct.toFloat())
                } else {
                    remove(KEY_BTC_CHANGE)
                }
            }
            .apply()
    }

    fun loadF1Cache(): Pair<String, Long>? {
        val raw = prefs.getString(KEY_F1_JSON, null) ?: return null
        return raw to prefs.getLong(KEY_F1_FETCHED, 0L)
    }

    fun saveF1Cache(raw: String, fetchedAtMs: Long) {
        prefs.edit()
            .putString(KEY_F1_JSON, raw)
            .putLong(KEY_F1_FETCHED, fetchedAtMs)
            .apply()
    }

    companion object {
        private const val PREFS = "tv_home_header"
        private const val KEY_BACKDROPS = "dynamic_backdrops"
        private const val KEY_BTC = "show_btc"
        private const val KEY_F1 = "show_f1"
        private const val KEY_BTC_USD = "btc_usd"
        private const val KEY_BTC_CHANGE = "btc_change"
        private const val KEY_BTC_FETCHED = "btc_fetched"
        private const val KEY_F1_JSON = "f1_json"
        private const val KEY_F1_FETCHED = "f1_fetched"
        const val BTC_TTL_MS = 10 * 60 * 1000L
        const val F1_TTL_MS = 24 * 60 * 60 * 1000L
    }
}
