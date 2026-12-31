package com.kohinoor.cypher.nativeui

import androidx.compose.foundation.background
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

private val CypherBackground = Color(0xFF090B0F)
private val CypherSurface = Color(0xFF141820)
private val CypherGold = Color(0xFFD6AE55)
private val CypherMuted = Color(0xFF9299A6)
private val CypherText = Color(0xFFF4F1E8)

/**
 * First isolated Compose screen for the native Android experience.
 *
 * This screen is intentionally not wired into MainActivity yet. The existing
 * WebView, authentication, notifications, consent and monetization flows remain
 * unchanged until the native navigation and data layers are validated.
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
                                selectedTab = index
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
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding),
                contentPadding = PaddingValues(18.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                item {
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
                        Surface(
                            color = CypherSurface,
                            shape = RoundedCornerShape(50)
                        ) {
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
                                "A dedicated Android experience is taking shape.",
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
                                "Live market data will connect in the next integration phase.",
                                color = CypherGold,
                                fontSize = 11.sp,
                                modifier = Modifier.padding(top = 12.dp)
                            )
                        }
                    }
                }
                item {
                    Text(
                        "EXPLORE K-CYPHER",
                        color = CypherText,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 1.sp
                    )
                }
                item {
                    FeatureCard(
                        symbol = "◈",
                        title = "Market Intelligence",
                        detail = "Watchlists, market movers and Top 100 assets"
                    )
                }
                item {
                    FeatureCard(
                        symbol = "⌁",
                        title = "Trading Studio",
                        detail = "EMA 9/21, RSI, MACD and VWAP"
                    )
                }
                item {
                    FeatureCard(
                        symbol = "◎",
                        title = "Community",
                        detail = "One connected space for crypto discussions"
                    )
                }
                item {
                    FeatureCard(
                        symbol = "✦",
                        title = "K-MIND",
                        detail = "Research and intelligent market insights"
                    )
                }
            }
        }
    }
}

@Composable
private fun FeatureCard(symbol: String, title: String, detail: String) {
    Card(
        colors = CardDefaults.cardColors(containerColor = CypherSurface),
        shape = RoundedCornerShape(16.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier.padding(16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Surface(
                color = CypherGold.copy(alpha = 0.12f),
                shape = RoundedCornerShape(12.dp)
            ) {
                Text(
                    symbol,
                    color = CypherGold,
                    fontSize = 20.sp,
                    modifier = Modifier.padding(12.dp)
                )
            }
            Column(
                modifier = Modifier
                    .weight(1f)
                    .padding(start = 14.dp)
            ) {
                Text(title, color = CypherText, fontWeight = FontWeight.Bold, fontSize = 14.sp)
                Text(
                    detail,
                    color = CypherMuted,
                    fontSize = 11.sp,
                    modifier = Modifier.padding(top = 4.dp)
                )
            }
            Text("›", color = CypherGold, fontSize = 24.sp)
        }
    }
}

@Preview(showBackground = true, backgroundColor = 0xFF090B0F)
@Composable
private fun NativeHomeScreenPreview() {
    NativeHomeScreen()
}
