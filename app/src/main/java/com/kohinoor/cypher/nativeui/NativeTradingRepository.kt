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
    val vwap: Double,
    val fetchedAt: Long
)

/** Read-only public candle feed. No exchange credentials and no order placement. */
object NativeTradingRepository {
    private data class Candle(
        val open: Double,
        val high: Double,
        val low: Double,
        val close: Double,
        val volume: Double
    )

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
                if (candles.size < 35) throw IllegalStateException("Not enough candle history for indicators")
                val closes = candles.map { it.close }
                val ema9 = ema(closes, 9).last()
                val ema21 = ema(closes, 21).last()
                val macdLine = macdSeries(closes)
                val signalLine = ema(macdLine, 9).last()
                val macd = macdLine.last()
                val last = candles.last()
                val totalVolume = candles.sumOf { it.volume }
                val vwap = if (totalVolume > 0.0) {
                    candles.sumOf { ((it.high + it.low + it.close) / 3.0) * it.volume } / totalVolume
                } else last.close
                val ema9Series = emaIndexed(closes, 9)
                val ema21Series = emaIndexed(closes, 21)
                return TradingSnapshot(
                    symbol = symbol.uppercase(),
                    interval = interval,
                    candles = candles.takeLast(60).mapIndexed { offset, candle ->
                        val index = candles.size - minOf(60, candles.size) + offset
                        CandlePoint(
                            open = candle.open,
                            high = candle.high,
                            low = candle.low,
                            close = candle.close,
                            volume = candle.volume,
                            ema9 = ema9Series[index],
                            ema21 = ema21Series[index]
                        )
                    },
                    close = last.close,
                    ema9 = ema9,
                    ema21 = ema21,
                    rsi14 = rsi(closes, 14),
                    macd = macd,
                    signal = signalLine,
                    histogram = macd - signalLine,
                    vwap = vwap,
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

    private fun parse(body: String): List<Candle> {
        val rows = JSONArray(body)
        return buildList {
            for (index in 0 until rows.length()) {
                val row = rows.optJSONArray(index) ?: continue
                val open = row.optString(1).toDoubleOrNull() ?: continue
                val high = row.optString(2).toDoubleOrNull() ?: continue
                val low = row.optString(3).toDoubleOrNull() ?: continue
                val close = row.optString(4).toDoubleOrNull() ?: continue
                val volume = row.optString(5).toDoubleOrNull() ?: continue
                if (high <= 0.0 || low <= 0.0 || close <= 0.0 || volume < 0.0) continue
                add(Candle(open, high, low, close, volume))
            }
        }
    }

    private fun ema(values: List<Double>, period: Int): List<Double> {
        require(values.size >= period)
        val multiplier = 2.0 / (period + 1.0)
        val result = ArrayList<Double>(values.size - period + 1)
        var current = values.take(period).average()
        result.add(current)
        for (index in period until values.size) {
            current = (values[index] - current) * multiplier + current
            result.add(current)
        }
        return result
    }

    private fun macdSeries(closes: List<Double>): List<Double> {
        val fast = emaIndexed(closes, 12)
        val slow = emaIndexed(closes, 26)
        return (25 until closes.size).map { index -> fast[index] - slow[index] }
    }

    private fun emaIndexed(values: List<Double>, period: Int): List<Double> {
        val result = MutableList(values.size) { Double.NaN }
        val multiplier = 2.0 / (period + 1.0)
        var current = values.take(period).average()
        result[period - 1] = current
        for (index in period until values.size) {
            current = (values[index] - current) * multiplier + current
            result[index] = current
        }
        return result
    }

    private fun rsi(closes: List<Double>, period: Int): Double {
        var gains = 0.0
        var losses = 0.0
        for (index in 1..period) {
            val change = closes[index] - closes[index - 1]
            if (change >= 0) gains += change else losses -= change
        }
        var averageGain = gains / period
        var averageLoss = losses / period
        for (index in period + 1 until closes.size) {
            val change = closes[index] - closes[index - 1]
            averageGain = (averageGain * (period - 1) + maxOf(change, 0.0)) / period
            averageLoss = (averageLoss * (period - 1) + maxOf(-change, 0.0)) / period
        }
        return when {
            averageLoss == 0.0 && averageGain == 0.0 -> 50.0
            averageLoss == 0.0 -> 100.0
            else -> 100.0 - (100.0 / (1.0 + averageGain / averageLoss))
        }
    }
}
