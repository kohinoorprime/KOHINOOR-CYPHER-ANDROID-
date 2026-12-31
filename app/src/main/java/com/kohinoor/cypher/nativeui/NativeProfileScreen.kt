package com.kohinoor.cypher.nativeui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

private val ProfileGold = Color(0xFFD8B15A)
private val ProfileSurface = Color(0xFF171717)
private val ProfileText = Color(0xFFF5F0E6)
private val ProfileMuted = Color(0xFFAAA39A)

@Composable
fun NativeProfileScreen(
    modifier: Modifier = Modifier,
    onManageAccount: () -> Unit
) {
    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(20.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item {
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text("YOUR K-CYPHER", color = ProfileGold, fontSize = 12.sp, letterSpacing = 2.sp)
                Text("Profile & settings", color = ProfileText, style = MaterialTheme.typography.headlineMedium)
                Text(
                    "Manage your account and connected trading preferences from one place.",
                    color = ProfileMuted,
                    style = MaterialTheme.typography.bodyMedium
                )
            }
        }
        item {
            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(containerColor = ProfileSurface)
            ) {
                Column(
                    modifier = Modifier.padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text("SECURE ACCOUNT", color = ProfileGold, fontSize = 11.sp, letterSpacing = 1.5.sp)
                    Text("K-CYPHER Cloud", color = ProfileText, style = MaterialTheme.typography.titleLarge)
                    Text(
                        "Sign-in, account status and cloud data sync continue to use your existing authenticated K-CYPHER session.",
                        color = ProfileMuted,
                        style = MaterialTheme.typography.bodyMedium
                    )
                    Button(
                        onClick = onManageAccount,
                        modifier = Modifier.fillMaxWidth(),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = ProfileGold,
                            contentColor = Color(0xFF111111)
                        )
                    ) {
                        Text("Open account & sign-in")
                    }
                }
            }
        }
        item {
            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(containerColor = ProfileSurface)
            ) {
                Column(
                    modifier = Modifier.padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Text("CONNECTED PREFERENCES", color = ProfileGold, fontSize = 11.sp, letterSpacing = 1.5.sp)
                    ProfileRow("Watchlist", "Keep market favourites connected to your account.")
                    ProfileRow("Alerts", "Review your existing alert preferences.")
                    ProfileRow("Practice & journal", "Your saved practice activity stays with the current account.")
                    ProfileRow("Privacy", "Account and sign-in controls remain in the secure account panel.")
                }
            }
        }
    }
}

@Composable
private fun ProfileRow(title: String, detail: String) {
    Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
        Text(title, color = ProfileText, style = MaterialTheme.typography.titleMedium)
        Text(detail, color = ProfileMuted, style = MaterialTheme.typography.bodySmall)
    }
}
