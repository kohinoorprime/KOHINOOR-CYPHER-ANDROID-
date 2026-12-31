package com.kohinoor.cypher.nativeui

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import kotlin.math.sin

class NativeTradingIndicatorCalculatorTest {
    private fun candles(count: Int = 100, zeroVolume: Boolean = false): List<TradingCandle> =
        (0 until count).map { index ->
            val close = 100.0 + index * 0.22 + sin(index / 4.0) * 1.8
            val previous = if (index == 0) close - 0.2
                else 100.0 + (index - 1) * 0.22 + sin((index - 1) / 4.0) * 1.8
            TradingCandle(
                open = previous,
                high = maxOf(previous, close) + 0.8,
                low = minOf(previous, close) - 0.8,
                close = close,
                volume = if (zeroVolume) 0.0 else 1000.0 + (index % 17) * 25.0
            )
        }

    @Test
    fun matchesCanonicalWebIndicatorGoldenVector() {
        val result = NativeTradingIndicatorCalculator.calculate(candles())
        assertEquals(119.82656704676221, result.ema9, 1e-9)
        assertEquals(118.94097066607983, result.ema21, 1e-9)
        assertEquals(83.83502764328748, result.rsi14, 1e-9)
        assertEquals(1.1196509352039499, result.macd, 1e-9)
        assertEquals(1.1945221717628893, result.signal, 1e-9)
        assertEquals(-0.07487123655893946, result.histogram, 1e-9)
        assertEquals(110.90341738125825, result.vwap!!, 1e-9)
        assertEquals(100, result.ema9Series.size)
        assertEquals(100, result.ema21Series.size)
    }

    @Test
    fun zeroVolumeProducesUnavailableVwapLikeWebEngine() {
        val result = NativeTradingIndicatorCalculator.calculate(candles(zeroVolume = true))
        assertNull(result.vwap)
    }

    @Test(expected = IllegalArgumentException::class)
    fun rejectsInsufficientHistory() {
        NativeTradingIndicatorCalculator.calculate(candles(count = 34))
    }

    @Test(expected = IllegalArgumentException::class)
    fun rejectsInvalidOhlcv() {
        NativeTradingIndicatorCalculator.calculate(
            candles().toMutableList().also {
                it[40] = TradingCandle(100.0, 99.0, 98.0, 99.0, 10.0)
            }
        )
    }
}
