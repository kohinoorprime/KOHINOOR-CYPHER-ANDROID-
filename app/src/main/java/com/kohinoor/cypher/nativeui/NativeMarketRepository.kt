package com.kohinoor.cypher.nativeui

import org.json.JSONArray
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL
import java.util.Locale

data class MarketAsset(
    val symbol: String,
    val price: Double,
    val changePercent: Double,
    val quoteVolume: Double
)

data class MarketSnapshot(
    val assets: List<MarketAsset>,
    val provider: String,
    val fetchedAt: Long
)

/**
 * Public spot-market feed shared by the K-CYPHER web dashboard's exchange
 * provider family. It intentionally contains no API keys or simulated prices.
 */
object NativeMarketRepository {
    private data class Provider(
        val name: String,
        val url: String,
        val parse: (String) -> List<MarketAsset>
    )

    private val providers = listOf(
        Provider(
            name = "Binance",
            url = "https://api.binance.com/api/v3/ticker/24hr",
            parse = ::parseBinance
        ),
        Provider(
            name = "Binance Data",
            url = "https://data-api.binance.vision/api/v3/ticker/24hr",
            parse = ::parseBinance
        ),
        Provider(
            name = "Bybit",
            url = "https://api.bybit.com/v5/market/tickers?category=spot",
            parse = ::parseBybit
        )
    )

    fun fetchTop100(): MarketSnapshot {
        var lastError: Exception? = null
        for (provider in providers) {
            try {
                val body = get(provider.url)
                val assets = provider.parse(body)
                    .filter { it.price.isFinite() && it.price > 0.0 }
                    .filter { it.changePercent.isFinite() && it.quoteVolume.isFinite() }
                    .sortedByDescending { it.quoteVolume }
                    .take(100)
                if (assets.isNotEmpty()) {
                    return MarketSnapshot(assets, provider.name, System.currentTimeMillis())
                }
                lastError = IllegalStateException("No valid market rows from ${provider.name}")
            } catch (error: Exception) {
                lastError = error
            }
        }
        throw IllegalStateException(
            lastError?.message ?: "Market data providers are unavailable"
        )
    }

    private fun get(address: String): String {
        val connection = (URL(address).openConnection() as HttpURLConnection).apply {
            requestMethod = "GET"
            connectTimeout = 8_000
            readTimeout = 8_000
            useCaches = false
            setRequestProperty("Accept", "application/json")
            setRequestProperty("User-Agent", "K-CYPHER-Android")
        }
        return try {
            val status = connection.responseCode
            if (status !in 200..299) throw IllegalStateException("Market provider HTTP $status")
            connection.inputStream.bufferedReader(Charsets.UTF_8).use { it.readText() }
        } finally {
            connection.disconnect()
        }
    }

    private fun parseBinance(body: String): List<MarketAsset> {
        val rows = JSONArray(body)
        return buildList {
            for (index in 0 until rows.length()) {
                val row = rows.optJSONObject(index) ?: continue
                val symbol = row.optString("symbol")
                if (!symbol.endsWith("USDT") || symbol.length <= 4) continue
                val base = symbol.removeSuffix("USDT")
                if (base.isBlank()) continue
                val price = row.optString("lastPrice").toDoubleOrNull() ?: continue
                val change = row.optString("priceChangePercent").toDoubleOrNull() ?: continue
                val volume = row.optString("quoteVolume").toDoubleOrNull() ?: 0.0
                add(MarketAsset(base, price, change, volume))
            }
        }
    }

    private fun parseBybit(body: String): List<MarketAsset> {
        val root = JSONObject(body)
        val result = root.optJSONObject("result") ?: return emptyList()
        val rows = result.optJSONArray("list") ?: return emptyList()
        return buildList {
            for (index in 0 until rows.length()) {
                val row = rows.optJSONObject(index) ?: continue
                val symbol = row.optString("symbol")
                if (!symbol.endsWith("USDT") || symbol.length <= 4) continue
                val price = row.optString("lastPrice").toDoubleOrNull() ?: continue
                val change = (row.optString("price24hPcnt").toDoubleOrNull() ?: continue) * 100.0
                val volume = row.optString("turnover24h").toDoubleOrNull() ?: 0.0
                add(MarketAsset(symbol.removeSuffix("USDT"), price, change, volume))
            }
        }
    }
}

internal fun MarketAsset.priceLabel(): String = when {
    price >= 1_000.0 -> String.format(Locale.US, "$%,.2f", price)
    price >= 1.0 -> String.format(Locale.US, "$%.4f", price)
    else -> String.format(Locale.US, "$%.8f", price)
}
