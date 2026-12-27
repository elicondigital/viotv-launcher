package dev.tvhome.launcher.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class BtcPriceTest {
    @Test
    fun parsesCoinbaseAndCoinGeckoQuotes() {
        val coinbase = BtcParser.parseCoinbase(
            """{"data":{"amount":"94250.12","base":"BTC","currency":"USD"}}""",
            nowMs = 10L,
        )
        requireNotNull(coinbase)
        assertEquals(94250.12, coinbase.usd, 0.001)
        assertEquals("BTC $94.3k", BtcFormat.pill(coinbase))

        val gecko = BtcParser.parseCoinGecko(
            """{"bitcoin":{"usd":94250,"usd_24h_change":1.24}}""",
            nowMs = 11L,
        )
        requireNotNull(gecko)
        assertEquals(1.24, gecko.change24hPct!!, 0.001)
        assertEquals("BTC $94.3k +1.2%", BtcFormat.pill(gecko))
        assertEquals("$8,420", BtcFormat.formatUsd(8420.4))
        assertNull(BtcParser.parseCoinbase("""{"data":{}}"""))
    }
}
