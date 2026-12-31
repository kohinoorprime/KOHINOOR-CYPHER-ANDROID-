package com.kohinoor.cypher.nativeui

import org.json.JSONArray
import java.net.HttpURLConnection
import java.net.URL

data class CandlePoint(
    val open: Double,
    val high: Double,
    val low: Double,
    val close: Double,
    val volume: Double,
    val ema9: Double,
    val ema21: Double
)

data class TradingSnapshot(
    val symbol: String,
    val interval: String,
    val candles: List<CandlePoint>,
    val close: Double,
    val ema9: Double,
    val ema21: Double,
    val rsi14: Double,
    val macd: Double,
    val signal: Double,
    val histogram: Double,
    val vwap: Double?,
    val fetchedAt: Long
)

/** Read-only public candle feed. No exchange credentials and no order placement. */
object NativeTradingRepository {
    fun fetch(symbol: String, interval: String = "1h"): TradingSnapshot {
        val pair = symbol.uppercase() + "USDT"
        val urls = listOf(
            "https://api.binance.com/api/v3/klines?symbol=$pair&interval=$interval&limit=100",
            "https://data-api.binance.vision/api/v3/klines?symbol=$pair&interval=$interval&limit=100"
        )
        var lastError: Exception? = null
        for (address in urls) {
            try {
                val candles = parse(get(address))
                val values = NativeTradingIndicatorCalculator.calculate(candles)
                val startIndex = candles.size - minOf(60, candles.size)
                return TradingSnapshot(
                    symbol = symbol.uppercase(),
                    interval = interval,
                    candles = candles.takeLast(60).mapIndexed { offset, candle ->
                        val index = startIndex + offset
                        CandlePoint(
                            open = candle.open,
                            high = candle.high,
                            low = candle.low,
                            close = candle.close,
                            volume = candle.volume,
                            ema9 = values.ema9Series[index],
                            ema21 = values.ema21Series[index]
                        )
                    },
                    close = values.close,
                    ema9 = values.ema9,
                    ema21 = values.ema21,
                    rsi14 = values.rsi14,
                    macd = values.macd,
                    signal = values.signal,
                    histogram = values.histogram,
                    vwap = values.vwap,
                    fetchedAt = System.currentTimeMillis()
                )
            } catch (error: Exception) {
                lastError = error
            }
        }
        throw IllegalStateException(lastError?.message ?: "Candle feed unavailable")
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
            if (status !in 200..299) throw IllegalStateException("Exchange HTTP $status")
            connection.inputStream.bufferedReader(Charsets.UTF_8).use { it.readText() }
        } finally {
            connection.disconnect()
        }
    }

    private fun parse(body: String): List<TradingCandle> {
        val rows = JSONArray(body)
        return buildList {
            for (index in 0 until rows.length()) {
                val row = rows.optJSONArray(index) ?: continue
                val open = row.optString(1).toDoubleOrNull() ?: continue
                val high = row.optString(2).toDoubleOrNull() ?: continue
                val low = row.optString(3).toDoubleOrNull() ?: continue
                val close = row.optString(4).toDoubleOrNull() ?: continue
                val volume = row.optString(5).toDoubleOrNull() ?: continue
                add(TradingCandle(open, high, low, close, volume))
            }
        }
    }
}
