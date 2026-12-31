package com.kohinoor.cypher.nativeui

/** Canonical OHLCV candle used by the native indicator calculator. */
data class TradingCandle(
    val open: Double,
    val high: Double,
    val low: Double,
    val close: Double,
    val volume: Double
)

/**
 * Indicator values follow backend/kprime-indicators.js:
 * EMA uses an SMA seed; RSI uses Wilder smoothing; MACD is EMA(12)-EMA(26)
 * with an EMA(9) signal seeded from the first valid MACD value; VWAP is
 * cumulative across the supplied candle window (not session-reset).
 */
data class TradingIndicatorValues(
    val ema9Series: List<Double>,
    val ema21Series: List<Double>,
    val close: Double,
    val ema9: Double,
    val ema21: Double,
    val rsi14: Double,
    val macd: Double,
    val signal: Double,
    val histogram: Double,
    val vwap: Double?
)

object NativeTradingIndicatorCalculator {
    fun calculate(candles: List<TradingCandle>): TradingIndicatorValues {
        require(candles.size >= 35) { "At least 35 candles are required" }
        candles.forEachIndexed { index, candle ->
            require(
                listOf(candle.open, candle.high, candle.low, candle.close, candle.volume).all { it.isFinite() } &&
                    candle.open > 0.0 && candle.high > 0.0 && candle.low > 0.0 &&
                    candle.close > 0.0 && candle.volume >= 0.0 &&
                    candle.high >= maxOf(candle.open, candle.close) &&
                    candle.low <= minOf(candle.open, candle.close) &&
                    candle.high >= candle.low
            ) { "Invalid OHLCV values at candle $index" }
        }

        val closes = candles.map { it.close }
        val ema9 = emaIndexed(closes, 9)
        val ema21 = emaIndexed(closes, 21)
        val macdFast = emaIndexed(closes, 12)
        val macdSlow = emaIndexed(closes, 26)
        val macdValues = (25 until closes.size).map { macdFast[it] - macdSlow[it] }
        val signal = ema(macdValues, 9).last()
        val macd = macdValues.last()
        val last = candles.last()
        val totalVolume = candles.sumOf { it.volume }
        val vwap = if (totalVolume > 0.0) {
            candles.sumOf { ((it.high + it.low + it.close) / 3.0) * it.volume } / totalVolume
        } else null

        return TradingIndicatorValues(
            ema9Series = ema9,
            ema21Series = ema21,
            close = last.close,
            ema9 = ema9.last(),
            ema21 = ema21.last(),
            rsi14 = rsi(closes, 14),
            macd = macd,
            signal = signal,
            histogram = macd - signal,
            vwap = vwap
        )
    }

    private fun ema(values: List<Double>, period: Int): List<Double> {
        require(values.size >= period)
        val multiplier = 2.0 / (period + 1.0)
        val result = ArrayList<Double>(values.size - period + 1)
        var current = values.take(period).average()
        result.add(current)
        for (index in period until values.size) {
            current = values[index] * multiplier + current * (1.0 - multiplier)
            result.add(current)
        }
        return result
    }

    private fun emaIndexed(values: List<Double>, period: Int): List<Double> {
        val result = MutableList(values.size) { Double.NaN }
        val multiplier = 2.0 / (period + 1.0)
        var current = values.take(period).average()
        result[period - 1] = current
        for (index in period until values.size) {
            current = values[index] * multiplier + current * (1.0 - multiplier)
            result[index] = current
        }
        return result
    }

    private fun rsi(closes: List<Double>, period: Int): Double {
        var gains = 0.0
        var losses = 0.0
        for (index in 1..period) {
            val change = closes[index] - closes[index - 1]
            gains += maxOf(change, 0.0)
            losses += maxOf(-change, 0.0)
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
            else -> 100.0 - 100.0 / (1.0 + averageGain / averageLoss)
        }
    }
}
