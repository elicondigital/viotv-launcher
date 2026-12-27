package dev.tvhome.launcher.data

import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL
import java.util.Locale
import kotlin.math.abs
import kotlin.math.roundToInt

data class BtcQuote(
    val usd: Double,
    val change24hPct: Double? = null,
    val fetchedAtMs: Long = 0L,
)

object BtcFormat {
    fun pill(quote: BtcQuote): String {
        val price = formatUsd(quote.usd)
        val change = quote.change24hPct?.let { pct ->
            val sign = if (pct > 0) "+" else ""
            " $sign${"%.1f".format(Locale.US, pct)}%"
        }.orEmpty()
        return "BTC $price$change"
    }

    fun formatUsd(usd: Double): String {
        if (usd >= 10_000) {
            val thousands = usd / 1000.0
            val rounded = (thousands * 10.0).roundToInt() / 10.0
            return if (abs(rounded - rounded.toInt()) < 0.05) {
                "$${rounded.toInt()}k"
            } else {
                "$${"%.1f".format(Locale.US, rounded)}k"
            }
        }
        return "$" + "%,.0f".format(Locale.US, usd)
    }
}

object BtcParser {
    fun parseCoinbase(body: String, nowMs: Long = System.currentTimeMillis()): BtcQuote? {
        return runCatching {
            val amount = JSONObject(body).getJSONObject("data").getString("amount").toDouble()
            if (amount <= 0.0) null else BtcQuote(usd = amount, fetchedAtMs = nowMs)
        }.getOrNull()
    }

    fun parseCoinGecko(body: String, nowMs: Long = System.currentTimeMillis()): BtcQuote? {
        return runCatching {
            val bitcoin = JSONObject(body).getJSONObject("bitcoin")
            val usd = bitcoin.getDouble("usd")
            if (usd <= 0.0) return null
            val change = bitcoin.optDouble("usd_24h_change", Double.NaN).takeIf { !it.isNaN() }
            BtcQuote(usd = usd, change24hPct = change, fetchedAtMs = nowMs)
        }.getOrNull()
    }
}

object BtcClient {
    fun fetch(nowMs: Long = System.currentTimeMillis()): BtcQuote? {
        val gecko = get("https://api.coingecko.com/api/v3/simple/price?ids=bitcoin&vs_currencies=usd&include_24hr_change=true")
            ?.let { BtcParser.parseCoinGecko(it, nowMs) }
        if (gecko != null) return gecko
        return get("https://api.coinbase.com/v2/prices/BTC-USD/spot")
            ?.let { BtcParser.parseCoinbase(it, nowMs) }
    }

    private fun get(url: String): String? {
        val connection = (URL(url).openConnection() as HttpURLConnection).apply {
            connectTimeout = 8_000
            readTimeout = 8_000
            requestMethod = "GET"
            setRequestProperty("Accept", "application/json")
            setRequestProperty("User-Agent", "TVHomeLauncher/2.3")
        }
        return try {
            if (connection.responseCode !in 200..299) return null
            connection.inputStream.bufferedReader().use { it.readText() }
        } catch (_: Exception) {
            null
        } finally {
            connection.disconnect()
        }
    }
}
