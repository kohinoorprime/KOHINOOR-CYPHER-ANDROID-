package com.kohinoor.cypher.nativeui

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private val TradingBg = Color(0xFF090B0F)
private val TradingSurface = Color(0xFF141820)
private val TradingGold = Color(0xFFD6AE55)
private val TradingMuted = Color(0xFF9299A6)
private val TradingText = Color(0xFFF4F1E8)
private val TradingRed = Color(0xFFFF6B76)

@Composable
fun NativeTradingScreen(modifier: Modifier = Modifier) {
    var selectedSymbol by remember { mutableStateOf("BTC") }
    var snapshot by remember { mutableStateOf<TradingSnapshot?>(null) }
    var errorMessage by remember { mutableStateOf<String?>(null) }
    var loading by remember { mutableStateOf(true) }
    var refreshKey by remember { mutableIntStateOf(0) }

    LaunchedEffect(selectedSymbol, refreshKey) {
        loading = true
        while (true) {
            try {
                snapshot = withContext(Dispatchers.IO) { NativeTradingRepository.fetch(selectedSymbol) }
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

    val current = snapshot?.takeIf { it.symbol == selectedSymbol }
    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(18.dp),
        verticalArrangement = Arrangement.spacedBy(13.dp)
    ) {
        item {
            Column {
                Text("KOHINOOR", color = TradingGold, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                Text("CYPHER", color = TradingText, fontSize = 25.sp, fontWeight = FontWeight.ExtraBold)
                Text("NATIVE TRADING STUDIO", color = TradingGold, fontSize = 10.sp, fontWeight = FontWeight.Bold, modifier = Modifier.padding(top = 16.dp))
                Text("Technical signals", color = TradingText, fontSize = 25.sp, fontWeight = FontWeight.Bold, modifier = Modifier.padding(top = 5.dp))
                Text("Live 1-hour candles · read-only market analysis", color = TradingMuted, fontSize = 11.sp, modifier = Modifier.padding(top = 5.dp))
            }
        }
        item {
            Row(
                modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                listOf("BTC", "ETH", "BNB", "SOL", "XRP").forEach { symbol ->
                    Button(onClick = { if (selectedSymbol != symbol) selectedSymbol = symbol }, enabled = selectedSymbol != symbol) {
                        Text(symbol)
                    }
                }
            }
        }
        item {
            MetricCard("$selectedSymbol / USDT", current?.let { String.format(Locale.US, "$%,.4f", it.close) } ?: "—",
                current?.let { "Updated " + SimpleDateFormat("HH:mm:ss", Locale.getDefault()).format(Date(it.fetchedAt)) }
                    ?: if (loading) "Loading live candles…" else "No live candle data", Modifier.fillMaxWidth())
        }
        item {
            Text("MOVING AVERAGES", color = TradingMuted, fontSize = 10.sp, fontWeight = FontWeight.Bold)
            Row(horizontalArrangement = Arrangement.spacedBy(9.dp)) {
                IndicatorCard("EMA 9", current?.ema9, current?.close, Modifier.weight(1f))
                IndicatorCard("EMA 21", current?.ema21, current?.close, Modifier.weight(1f))
            }
        }
        item {
            Text("MOMENTUM", color = TradingMuted, fontSize = 10.sp, fontWeight = FontWeight.Bold)
            Row(horizontalArrangement = Arrangement.spacedBy(9.dp)) {
                MetricCard("RSI (14)", current?.let { String.format(Locale.US, "%.1f", it.rsi14) } ?: "—",
                    current?.let { if (it.rsi14 >= 70.0) "Overbought zone" else if (it.rsi14 <= 30.0) "Oversold zone" else "Neutral range" } ?: "14-period RSI", Modifier.weight(1f))
                MetricCard("MACD", current?.let { String.format(Locale.US, "%.5f", it.macd) } ?: "—",
                    current?.let { "Signal " + String.format(Locale.US, "%.5f", it.signal) + " · Hist " + String.format(Locale.US, "%.5f", it.histogram) } ?: "12 / 26 / 9", Modifier.weight(1f))
            }
        }
        item {
            MetricCard("VWAP", current?.let { String.format(Locale.US, "$%,.4f", it.vwap) } ?: "—",
                current?.let { if (it.close >= it.vwap) "Price above VWAP" else "Price below VWAP" } ?: "Volume-weighted price", Modifier.fillMaxWidth())
        }
        item {
            if (current != null) {
                val trend = when {
                    current.ema9 > current.ema21 && current.close > current.vwap -> "Bullish alignment"
                    current.ema9 < current.ema21 && current.close < current.vwap -> "Bearish alignment"
                    else -> "Mixed signals"
                }
                MetricCard("SIGNAL SUMMARY", trend, "Indicators are not guaranteed predictions.", Modifier.fillMaxWidth())
            }
            if (errorMessage != null) {
                Text(errorMessage ?: "", color = TradingRed, fontSize = 11.sp)
                Button(onClick = { loading = true; errorMessage = null; refreshKey += 1 }) { Text("Retry candle feed") }
            }
            Text("Educational market analysis only. No trades are placed by this screen.", color = TradingMuted, fontSize = 10.sp)
        }
    }
}

@Composable
private fun IndicatorCard(label: String, value: Double?, price: Double?, modifier: Modifier = Modifier) {
    MetricCard(label, value?.let { String.format(Locale.US, "$%,.4f", it) } ?: "—",
        if (value != null && price != null) if (price >= value) "Price above average" else "Price below average" else "Waiting for data", modifier)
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
