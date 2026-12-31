package com.kohinoor.cypher.nativeui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.material3.Switch
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

private val ProfileBackground get() = KCypherAppearance.background
private val ProfileGold get() = KCypherAppearance.gold
private val ProfileSurface get() = KCypherAppearance.surface
private val ProfileText get() = KCypherAppearance.text
private val ProfileMuted get() = KCypherAppearance.muted

@Composable
fun NativeProfileScreen(
    modifier: Modifier = Modifier,
    onManageAccount: () -> Unit,
    isLightTheme: Boolean,
    onThemeChanged: (Boolean) -> Unit
) {
    MaterialTheme(
        colorScheme = if (isLightTheme) lightColorScheme(
            primary = ProfileGold, background = ProfileBackground, surface = ProfileSurface, onSurface = ProfileText
        ) else darkColorScheme(
            primary = ProfileGold, background = ProfileBackground, surface = ProfileSurface, onSurface = ProfileText
        )
    ) {
        LazyColumn(
            modifier = modifier.fillMaxSize().background(ProfileBackground),
            contentPadding = PaddingValues(18.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            item {
                Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
                    Text("KOHINOOR CYPHER", color = ProfileGold, fontSize = 11.sp, fontWeight = FontWeight.Bold, letterSpacing = 2.sp)
                    Text("Your space", color = ProfileText, fontSize = 28.sp, fontWeight = FontWeight.ExtraBold)
                    Text(
                        "Account, saved markets and app preferences in one place.",
                        color = ProfileMuted,
                        fontSize = 12.sp
                    )
                }
            }
            item {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(containerColor = ProfileSurface),
                    shape = RoundedCornerShape(20.dp)
                ) {
                    Column(Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Surface(
                                color = ProfileGold.copy(alpha = 0.15f),
                                shape = CircleShape,
                                modifier = Modifier.padding(end = 12.dp)
                            ) {
                                Text("KC", color = ProfileGold, fontSize = 18.sp, fontWeight = FontWeight.ExtraBold,
                                    modifier = Modifier.padding(17.dp))
                            }
                            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                                Text("ACCOUNT CENTER", color = ProfileGold, fontSize = 10.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.4.sp)
                                Text("Your K-CYPHER account", color = ProfileText, fontSize = 18.sp, fontWeight = FontWeight.Bold)
                                Text("Sign-in and cloud profile are managed by the secure account module.", color = ProfileMuted, fontSize = 11.sp)
                            }
                        }
                        Button(
                            onClick = onManageAccount,
                            modifier = Modifier.fillMaxWidth(),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = ProfileGold,
                                contentColor = Color(0xFF111111)
                            ),
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Text("Open account & sign-in", fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
            item {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(containerColor = ProfileSurface),
                    shape = RoundedCornerShape(16.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 13.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                            Text("APP APPEARANCE", color = ProfileGold, fontSize = 10.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.2.sp)
                            Text(if (isLightTheme) "Light Mode" else "Dark Mode", color = ProfileText, fontSize = 14.sp, fontWeight = FontWeight.Bold)
                            Text("Choose the appearance for native Android and the in-app web dashboard.", color = ProfileMuted, fontSize = 11.sp)
                        }
                        Switch(checked = isLightTheme, onCheckedChange = onThemeChanged)
                    }
                }
            }
            item {
                ProfileSection(
                    title = "MARKET PREFERENCES",
                    subtitle = "Your saved market favourites on this Android device.",
                    rows = listOf(
                        "Saved watchlist" to "Manage starred coins from the Markets tab.",
                        "Market discovery" to "Search the Top 100 list and filter gainers or losers."
                    )
                )
            }
            item {
                ProfileSection(
                    title = "CONNECTED K-CYPHER",
                    subtitle = "Web and Android use one account experience.",
                    rows = listOf(
                        "Community & chat" to "Open the unified community with your existing signed-in session.",
                        "K-MIND" to "Research and learning tools remain connected to the K-CYPHER workspace."
                    )
                )
            }
            item {
                Card(
                    colors = CardDefaults.cardColors(containerColor = ProfileSurface),
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text("PRIVACY & SECURITY", color = ProfileGold, fontSize = 10.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.2.sp)
                        Text("Keep account controls in one trusted place.", color = ProfileText, fontSize = 14.sp, fontWeight = FontWeight.Bold)
                        Text(
                            "Password changes, profile details, sign-out and privacy options open in the existing authenticated account module. The native app does not create a second password store.",
                            color = ProfileMuted,
                            fontSize = 11.sp,
                            lineHeight = 16.sp
                        )
                        Spacer(Modifier.height(2.dp))
                        Button(
                            onClick = onManageAccount,
                            modifier = Modifier.fillMaxWidth(),
                            colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF252B35), contentColor = ProfileGold),
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Text("Manage secure account")
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ProfileSection(
    title: String,
    subtitle: String,
    rows: List<Pair<String, String>>
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = ProfileSurface),
        shape = RoundedCornerShape(16.dp)
    ) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Text(title, color = ProfileGold, fontSize = 10.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.2.sp)
            Text(subtitle, color = ProfileMuted, fontSize = 11.sp)
            rows.forEachIndexed { index, row ->
                Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                    Text(row.first, color = ProfileText, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                    Text(row.second, color = ProfileMuted, fontSize = 11.sp)
                }
                if (index != rows.lastIndex) {
                    Spacer(Modifier.height(1.dp))
                }
            }
        }
    }
}
