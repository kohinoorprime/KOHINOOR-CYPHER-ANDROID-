package com.kohinoor.cypher.nativeui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.unit.dp
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.abs

private val TradingBg get() = KCypherAppearance.background
private val TradingSurface get() = KCypherAppearance.surface
private val TradingGold get() = KCypherAppearance.gold
private val TradingMuted get() = KCypherAppearance.muted
private val TradingText get() = KCypherAppearance.text
private val TradingRed = Color(0xFFFF6B76)
private val TradingGreen = Color(0xFF35C78A)

@Composable
fun NativeTradingScreen(modifier: Modifier = Modifier) {
    var selectedSymbol by remember { mutableStateOf("BTC") }
    var selectedInterval by remember { mutableStateOf("1h") }
    var snapshot by remember { mutableStateOf<TradingSnapshot?>(null) }
    var errorMessage by remember { mutableStateOf<String?>(null) }
    var loading by remember { mutableStateOf(true) }
    var refreshKey by remember { mutableIntStateOf(0) }

    LaunchedEffect(selectedSymbol, selectedInterval, refreshKey) {
        loading = true
        while (true) {
            try {
                snapshot = withContext(Dispatchers.IO) {
                    NativeTradingRepository.fetch(selectedSymbol, selectedInterval)
                }
                errorMessage = null
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (error: Exception) {
                errorMessage = error.message ?: "Candle feed unavailable."
            } finally {
                loading = false
            }
            delay(30_000)
        }
    }

    val current = snapshot?.takeIf {
        it.symbol == selectedSymbol && it.interval == selectedInterval
    }
    LazyTradingColumn(modifier = modifier) {
        item {
            Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
                Text("KOHINOOR CYPHER", color = TradingGold, fontSize = 11.sp, fontWeight = FontWeight.Bold, letterSpacing = 2.sp)
                Text("Trading Studio", color = TradingText, fontSize = 27.sp, fontWeight = FontWeight.ExtraBold)
                Text("Live technical analysis · read-only · no orders", color = TradingMuted, fontSize = 11.sp)
            }
        }
        item {
            SectionHeading("MARKET")
            Row(
                modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                listOf("BTC", "ETH", "BNB", "SOL", "XRP").forEach { symbol ->
                    FilterChip(
                        selected = selectedSymbol == symbol,
                        onClick = { selectedSymbol = symbol },
                        label = { Text(symbol) }
                    )
                }
            }
        }
        item {
            Card(colors = CardDefaults.cardColors(containerColor = TradingSurface)) {
                Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text("$selectedSymbol / USDT", color = TradingText, fontSize = 15.sp, fontWeight = FontWeight.Bold)
                            Text("CANDLE CHART", color = TradingMuted, fontSize = 9.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.sp)
                        }
                        Text(
                            current?.let { String.format(Locale.US, "$%,.4f", it.close) } ?: if (loading) "Loading…" else "—",
                            color = TradingGold, fontSize = 18.sp, fontWeight = FontWeight.Bold
                        )
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        listOf("15m", "1h", "4h", "1d").forEach { interval ->
                            FilterChip(
                                selected = selectedInterval == interval,
                                onClick = { selectedInterval = interval },
                                label = { Text(interval.uppercase()) }
                            )
                        }
                    }
                    CandleChart(current?.candles.orEmpty())
                    Text(
                        current?.let { "Updated " + SimpleDateFormat("HH:mm:ss", Locale.getDefault()).format(Date(it.fetchedAt)) }
                            ?: if (loading) "Connecting to public exchange candles…" else "Chart data unavailable",
                        color = TradingMuted, fontSize = 10.sp
                    )
                }
            }
        }
        item {
            SectionHeading("TREND & MOMENTUM")
            Row(horizontalArrangement = Arrangement.spacedBy(9.dp)) {
                IndicatorCard("EMA 9", current?.ema9, current?.close, Modifier.weight(1f))
                IndicatorCard("EMA 21", current?.ema21, current?.close, Modifier.weight(1f))
            }
            Row(horizontalArrangement = Arrangement.spacedBy(9.dp)) {
                MetricCard(
                    "RSI (14)",
                    current?.let { String.format(Locale.US, "%.1f", it.rsi14) } ?: "—",
                    current?.let {
                        when {
                            it.rsi14 >= 70.0 -> "Overbought zone"
                            it.rsi14 <= 30.0 -> "Oversold zone"
                            else -> "Neutral range"
                        }
                    } ?: "14-period RSI",
                    Modifier.weight(1f)
                )
                MetricCard(
                    "MACD",
                    current?.let { String.format(Locale.US, "%.5f", it.macd) } ?: "—",
                    current?.let {
                        "Signal " + String.format(Locale.US, "%.5f", it.signal) +
                            " · Hist " + String.format(Locale.US, "%.5f", it.histogram)
                    } ?: "12 / 26 / 9",
                    Modifier.weight(1f)
                )
            }
            MetricCard(
                "VWAP",
                current?.vwap?.let { String.format(Locale.US, "$%,.4f", it) } ?: "—",
                current?.let { snapshot ->
                    snapshot.vwap?.let { if (snapshot.close >= it) "Price above VWAP" else "Price below VWAP" }
                } ?: "Volume-weighted price unavailable",
                Modifier.fillMaxWidth()
            )
        }
        item {
            if (current != null) {
                val trend = when {
                    current.vwap != null && current.ema9 > current.ema21 && current.close > current.vwap -> "Bullish alignment"
                    current.vwap != null && current.ema9 < current.ema21 && current.close < current.vwap -> "Bearish alignment"
                    else -> "Mixed signals"
                }
                MetricCard("SIGNAL SUMMARY", trend, "Rule-based indicator alignment, not a prediction.", Modifier.fillMaxWidth())
            }
            if (errorMessage != null) {
                Text(errorMessage ?: "", color = TradingRed, fontSize = 11.sp)
                Button(onClick = { loading = true; errorMessage = null; refreshKey += 1 }) { Text("Retry candle feed") }
            }
            Text(
                "Educational market analysis only. Signals can be wrong. No trades are placed by this screen.",
                color = TradingMuted, fontSize = 10.sp
            )
        }
    }
}

@Composable
private fun LazyTradingColumn(
    modifier: Modifier = Modifier,
    content: androidx.compose.foundation.lazy.LazyListScope.() -> Unit
) {
    androidx.compose.foundation.lazy.LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(18.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
        content = content
    )
}

@Composable
private fun SectionHeading(text: String) {
    Text(
        text,
        color = TradingGold,
        fontSize = 10.sp,
        fontWeight = FontWeight.Bold,
        letterSpacing = 1.1.sp,
        modifier = Modifier.padding(bottom = 7.dp)
    )
}

@Composable
private fun CandleChart(candles: List<CandlePoint>) {
    if (candles.isEmpty()) {
        Box(
            Modifier.fillMaxWidth().height(220.dp).clip(RoundedCornerShape(12.dp)).background(KCypherAppearance.chartBackground),
            contentAlignment = Alignment.Center
        ) {
            Text("Candles will appear when live data arrives", color = TradingMuted, fontSize = 11.sp)
        }
        return
    }

    val data = candles.takeLast(52)
    Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(13.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text("● Price", color = TradingMuted, fontSize = 9.sp)
            Text("━ EMA 9", color = TradingGold, fontSize = 9.sp)
            Text("━ EMA 21", color = Color(0xFF7EA6E8), fontSize = 9.sp)
        }
        Canvas(
            modifier = Modifier.fillMaxWidth().height(190.dp)
                .clip(RoundedCornerShape(12.dp))
                .background(KCypherAppearance.chartBackground)
        ) {
            val highest = data.maxOf { maxOf(it.high, it.ema9.takeIf { v -> v.isFinite() } ?: it.high, it.ema21.takeIf { v -> v.isFinite() } ?: it.high) }
            val lowest = data.minOf { minOf(it.low, it.ema9.takeIf { v -> v.isFinite() } ?: it.low, it.ema21.takeIf { v -> v.isFinite() } ?: it.low) }
            val range = (highest - lowest).takeIf { it > 0.0 } ?: (highest * 0.001).coerceAtLeast(0.00000001)
            val padTop = size.height * 0.06f
            val padBottom = size.height * 0.06f
            val plotHeight = size.height - padTop - padBottom
            fun y(value: Double) = padTop + ((highest - value) / range).toFloat() * plotHeight

            for (line in 0..4) {
                val lineY = padTop + plotHeight * line / 4f
                drawLine(KCypherAppearance.chartGrid, Offset(0f, lineY), Offset(size.width, lineY), 1f)
            }

            val step = size.width / data.size
            val bodyWidth = (step * 0.58f).coerceAtLeast(2f)
            data.forEachIndexed { index, candle ->
                val x = step * index + step / 2f
                val candleColor = if (candle.close >= candle.open) TradingGreen else TradingRed
                drawLine(candleColor, Offset(x, y(candle.high)), Offset(x, y(candle.low)), 1.4f, cap = StrokeCap.Round)
                drawRect(
                    color = candleColor,
                    topLeft = Offset(x - bodyWidth / 2f, minOf(y(candle.open), y(candle.close))),
                    size = Size(bodyWidth, maxOf(abs(y(candle.open) - y(candle.close)), 2f))
                )
            }

            fun drawAverage(selector: (CandlePoint) -> Double, color: Color) {
                var previous: Offset? = null
                data.forEachIndexed { index, candle ->
                    val value = selector(candle)
                    if (value.isFinite()) {
                        val point = Offset(step * index + step / 2f, y(value))
                        previous?.let { drawLine(color, it, point, 2.1f, cap = StrokeCap.Round) }
                        previous = point
                    } else {
                        previous = null
                    }
                }
            }
            drawAverage({ it.ema9 }, TradingGold)
            drawAverage({ it.ema21 }, Color(0xFF7EA6E8))
        }

        Text("VOLUME", color = TradingMuted, fontSize = 9.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.sp)
        Canvas(
            modifier = Modifier.fillMaxWidth().height(48.dp)
                .clip(RoundedCornerShape(8.dp))
                .background(KCypherAppearance.chartBackground)
        ) {
            val maxVolume = data.maxOf { it.volume }.coerceAtLeast(0.00000001)
            val step = size.width / data.size
            val barWidth = (step * 0.58f).coerceAtLeast(2f)
            data.forEachIndexed { index, candle ->
                val barHeight = (candle.volume / maxVolume).toFloat() * size.height * 0.88f
                val color = if (candle.close >= candle.open) TradingGreen.copy(alpha = 0.75f) else TradingRed.copy(alpha = 0.75f)
                drawRect(
                    color = color,
                    topLeft = Offset(step * index + (step - barWidth) / 2f, size.height - barHeight),
                    size = Size(barWidth, barHeight)
                )
            }
        }
    }
}

@Composable
private fun IndicatorCard(label: String, value: Double?, price: Double?, modifier: Modifier = Modifier) {
    MetricCard(
        label,
        value?.let { String.format(Locale.US, "$%,.4f", it) } ?: "—",
        if (value != null && price != null) {
            if (price >= value) "Price above average" else "Price below average"
        } else "Waiting for data",
        modifier
    )
}

@Composable
private fun MetricCard(label: String, value: String, detail: String, modifier: Modifier = Modifier) {
    Card(colors = CardDefaults.cardColors(containerColor = TradingSurface), modifier = modifier) {
        Column(Modifier.padding(13.dp)) {
            Text(label, color = TradingMuted, fontSize = 9.sp, fontWeight = FontWeight.Bold)
            Text(value, color = TradingText, fontSize = 17.sp, fontWeight = FontWeight.Bold, modifier = Modifier.padding(top = 7.dp))
            Text(detail, color = TradingGold, fontSize = 9.sp, modifier = Modifier.padding(top = 5.dp))
        }
    }
}
