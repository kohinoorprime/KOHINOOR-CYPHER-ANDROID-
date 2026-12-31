package com.kohinoor.cypher.nativeui

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private val CypherBackground = Color(0xFF090B0F)
private val CypherSurface = Color(0xFF141820)
private val CypherGold = Color(0xFFD6AE55)
private val CypherMuted = Color(0xFF9299A6)
private val CypherText = Color(0xFFF4F1E8)
private val CypherGreen = Color(0xFF35C78A)
private val CypherRed = Color(0xFFFF6B76)

/**
 * Native Android navigation and market screen foundation.
 * Account/community writes remain on the existing authenticated web flow
 * until their native Supabase session integration is separately validated.
 */
@Composable
fun NativeHomeScreen(
    modifier: Modifier = Modifier,
    onSectionSelected: (String) -> Unit = {}
) {
    var selectedTab by remember { mutableIntStateOf(0) }
    val tabs = listOf("Home", "Markets", "Trade", "Community", "Profile")

    MaterialTheme(
        colorScheme = darkColorScheme(
            primary = CypherGold,
            onPrimary = CypherBackground,
            secondary = CypherGold,
            background = CypherBackground,
            surface = CypherSurface,
            onSurface = CypherText
        )
    ) {
        Scaffold(
            modifier = modifier.fillMaxSize(),
            containerColor = CypherBackground,
            bottomBar = {
                NavigationBar(containerColor = CypherSurface) {
                    tabs.forEachIndexed { index, title ->
                        NavigationBarItem(
                            selected = selectedTab == index,
                            onClick = {
                                selectedTab = if (index >= 2) 0 else index
                                onSectionSelected(title)
                            },
                            icon = {
                                Text(
                                    text = listOf("⌂", "◈", "↗", "◎", "●")[index],
                                    fontSize = 18.sp
                                )
                            },
                            label = { Text(title, fontSize = 10.sp) }
                        )
                    }
                }
            }
        ) { innerPadding ->
            when (selectedTab) {
                0 -> HomeContent(Modifier.padding(innerPadding), onSectionSelected)
                1 -> MarketContent(Modifier.padding(innerPadding))
                2 -> SectionContent(
                    modifier = Modifier.padding(innerPadding),
                    eyebrow = "TRADING STUDIO",
                    title = "Trading tools",
                    detail = "EMA 9/21, RSI, MACD and VWAP are planned for native chart analysis.",
                    items = listOf("EMA 9 / EMA 21", "Relative Strength Index", "MACD", "VWAP"),
                    footnote = "Educational market analysis only. K-CYPHER does not place trades."
                )
                3 -> SectionContent(
                    modifier = Modifier.padding(innerPadding),
                    eyebrow = "ONE CONNECTED COMMUNITY",
                    title = "Crypto community",
                    detail = "Discussion, chat and shared posts belong in one community experience.",
                    items = listOf("Community feed", "Messages and replies", "Image sharing", "Member profiles"),
                    footnote = "Native community sign-in and realtime sync will use the existing shared account."
                )
                else -> SectionContent(
                    modifier = Modifier.padding(innerPadding),
                    eyebrow = "YOUR ACCOUNT",
                    title = "Profile & settings",
                    detail = "Your K-CYPHER account, preferences and saved data stay connected across platforms.",
                    items = listOf("Account and sign-in", "Watchlist sync", "Alerts and preferences", "Privacy options"),
                    footnote = "Native account integration is not enabled yet; existing secure sign-in remains unchanged."
                )
            }
        }
    }
}

@Composable
private fun HomeContent(
    modifier: Modifier = Modifier,
    onSectionSelected: (String) -> Unit
) {
    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(18.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            BrandHeader()
        }
        item {
            Card(
                colors = CardDefaults.cardColors(containerColor = CypherSurface),
                shape = RoundedCornerShape(20.dp)
            ) {
                Column(Modifier.padding(18.dp)) {
                    Text(
                        "YOUR MARKET COMMAND CENTER",
                        color = CypherMuted,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 1.2.sp
                    )
                    Spacer(Modifier.height(10.dp))
                    Text(
                        "Trade with clarity.",
                        color = CypherText,
                        fontSize = 25.sp,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        "A dedicated Android experience, built around live market data.",
                        color = CypherMuted,
                        fontSize = 13.sp,
                        modifier = Modifier.padding(top = 6.dp)
                    )
                    Spacer(Modifier.height(16.dp))
                    Box(
                        Modifier
                            .fillMaxWidth()
                            .height(1.dp)
                            .background(CypherGold.copy(alpha = 0.55f))
                    )
                    Text(
                        "Market prices are sourced from public exchange feeds.",
                        color = CypherGold,
                        fontSize = 11.sp,
                        modifier = Modifier.padding(top = 12.dp)
                    )
                }
            }
        }
        item { SectionLabel("EXPLORE K-CYPHER") }
        item {
            FeatureCard("◈", "Market Intelligence", "Live prices, market movers and Top 100 assets") {
                onSectionSelected("Markets")
            }
        }
        item {
            FeatureCard("⌁", "Trading Studio", "EMA 9/21, RSI, MACD and VWAP") {
                onSectionSelected("Trade")
            }
        }
        item {
            FeatureCard("◎", "Community", "One connected space for crypto discussions") {
                onSectionSelected("Community")
            }
        }
        item {
            FeatureCard("✦", "K-MIND", "Research and intelligent market insights") {
                onSectionSelected("K-MIND")
            }
        }
    }
}

@Composable
private fun MarketContent(modifier: Modifier = Modifier) {
    var snapshot by remember { mutableStateOf<MarketSnapshot?>(null) }
    var errorMessage by remember { mutableStateOf<String?>(null) }
    var loading by remember { mutableStateOf(true) }
    var refreshKey by remember { mutableIntStateOf(0) }

    LaunchedEffect(refreshKey) {
        while (true) {
            try {
                val result = withContext(Dispatchers.IO) {
                    NativeMarketRepository.fetchTop100()
                }
                snapshot = result
                errorMessage = null
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (error: Exception) {
                errorMessage = error.message ?: "Market data is temporarily unavailable."
            } finally {
                loading = false
            }
            delay(30_000)
        }
    }

    Column(modifier = modifier.fillMaxSize()) {
        Column(Modifier.padding(horizontal = 18.dp, vertical = 14.dp)) {
            BrandHeader()
            Spacer(Modifier.height(16.dp))
            Text(
                "TOP 100 SPOT ASSETS",
                color = CypherText,
                fontSize = 15.sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = 0.8.sp
            )
            Text(
                snapshot?.let {
                    "Source: ${it.provider} · Updated ${SimpleDateFormat("HH:mm:ss", Locale.getDefault()).format(Date(it.fetchedAt))}"
                } ?: "Live exchange data · Auto refresh every 30 seconds",
                color = CypherMuted,
                fontSize = 10.sp,
                modifier = Modifier.padding(top = 5.dp)
            )
        }

        when {
            snapshot != null -> LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(start = 14.dp, end = 14.dp, bottom = 18.dp),
                verticalArrangement = Arrangement.spacedBy(7.dp)
            ) {
                item { MarketColumnHeader() }
                items(snapshot!!.assets, key = { it.symbol }) { asset ->
                    MarketAssetRow(asset)
                }
            }
            loading -> StatusPanel("Connecting to public exchange feeds…")
            else -> StatusPanel(
                errorMessage ?: "Live market data is unavailable.",
                "No sample prices are shown. Check your connection and retry.",
                actionLabel = "Retry market feed",
                onAction = {
                    loading = true
                    errorMessage = null
                    refreshKey += 1
                }
            )
        }
    }
}

@Composable
private fun MarketColumnHeader() {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 10.dp, vertical = 7.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text("ASSET", color = CypherMuted, fontSize = 9.sp, modifier = Modifier.weight(1f))
        Text("LAST PRICE", color = CypherMuted, fontSize = 9.sp)
        Text("24H", color = CypherMuted, fontSize = 9.sp, modifier = Modifier.padding(start = 16.dp))
    }
}

@Composable
private fun MarketAssetRow(asset: MarketAsset) {
    Card(
        colors = CardDefaults.cardColors(containerColor = CypherSurface),
        shape = RoundedCornerShape(12.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 11.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(Modifier.weight(1f)) {
                Text(asset.symbol, color = CypherText, fontSize = 13.sp, fontWeight = FontWeight.Bold)
                Text("USDT · Spot", color = CypherMuted, fontSize = 9.sp)
            }
            Text(
                asset.priceLabel(),
                color = CypherText,
                fontSize = 11.sp,
                fontWeight = FontWeight.SemiBold
            )
            Text(
                String.format(Locale.US, "%+.2f%%", asset.changePercent),
                color = if (asset.changePercent >= 0) CypherGreen else CypherRed,
                fontSize = 10.sp,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.padding(start = 13.dp)
            )
        }
    }
}

@Composable
private fun SectionContent(
    modifier: Modifier = Modifier,
    eyebrow: String,
    title: String,
    detail: String,
    items: List<String>,
    footnote: String
) {
    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(18.dp),
        verticalArrangement = Arrangement.spacedBy(13.dp)
    ) {
        item { BrandHeader() }
        item {
            Column(Modifier.padding(top = 12.dp, bottom = 4.dp)) {
                Text(eyebrow, color = CypherGold, fontSize = 10.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.2.sp)
                Text(title, color = CypherText, fontSize = 25.sp, fontWeight = FontWeight.Bold, modifier = Modifier.padding(top = 6.dp))
                Text(detail, color = CypherMuted, fontSize = 13.sp, modifier = Modifier.padding(top = 8.dp))
            }
        }
        items(items) { item ->
            FeatureCard("✦", item, "Native module foundation")
        }
        item {
            Text(
                footnote,
                color = CypherMuted,
                fontSize = 10.sp,
                modifier = Modifier.padding(top = 8.dp, bottom = 12.dp)
            )
        }
    }
}

@Composable
private fun BrandHeader() {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column {
            Text(
                "KOHINOOR",
                color = CypherGold,
                fontSize = 12.sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = 2.sp
            )
            Text(
                "CYPHER",
                color = CypherText,
                fontSize = 25.sp,
                fontWeight = FontWeight.ExtraBold,
                letterSpacing = 1.sp
            )
        }
        Surface(color = CypherSurface, shape = RoundedCornerShape(50)) {
            Text(
                "NATIVE ANDROID",
                color = CypherGold,
                fontSize = 9.sp,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
            )
        }
    }
}

@Composable
private fun FeatureCard(
    symbol: String,
    title: String,
    detail: String,
    onClick: () -> Unit = {}
) {
    Card(
        colors = CardDefaults.cardColors(containerColor = CypherSurface),
        shape = RoundedCornerShape(16.dp),
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
    ) {
        Row(
            modifier = Modifier.padding(16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Surface(color = CypherGold.copy(alpha = 0.12f), shape = RoundedCornerShape(12.dp)) {
                Text(symbol, color = CypherGold, fontSize = 20.sp, modifier = Modifier.padding(12.dp))
            }
            Column(
                modifier = Modifier
                    .weight(1f)
                    .padding(start = 14.dp)
            ) {
                Text(title, color = CypherText, fontWeight = FontWeight.Bold, fontSize = 14.sp)
                Text(detail, color = CypherMuted, fontSize = 11.sp, modifier = Modifier.padding(top = 4.dp))
            }
        }
    }
}

@Composable
private fun SectionLabel(value: String) {
    Text(value, color = CypherText, fontSize = 13.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.sp)
}

@Composable
private fun StatusPanel(
    title: String,
    detail: String = "",
    actionLabel: String? = null,
    onAction: (() -> Unit)? = null
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(22.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(title, color = CypherText, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
        if (detail.isNotBlank()) {
            Text(detail, color = CypherMuted, fontSize = 11.sp, modifier = Modifier.padding(top = 8.dp))
        }
        if (actionLabel != null && onAction != null) {
            Button(
                onClick = onAction,
                modifier = Modifier.padding(top = 16.dp)
            ) {
                Text(actionLabel, fontWeight = FontWeight.Bold)
            }
        }
    }
}

@Preview(showBackground = true, backgroundColor = 0xFF090B0F)
@Composable
private fun NativeHomeScreenPreview() {
    NativeHomeScreen()
}
