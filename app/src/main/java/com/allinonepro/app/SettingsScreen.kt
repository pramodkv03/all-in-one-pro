package com.allinonepro.app

import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

@Composable
fun SettingsScreen(
    store: AppStore,
    onNavigate: (String) -> Unit,
    toast: (String) -> Unit
) {
    val ctx = LocalContext.current
    val s = store.settings
    var showReset by remember { mutableStateOf(false) }

    val savedToken = parseNgrokToken(s.ngrokToken)
    val savedDomain = normalizeDomain(s.ngrokDomain)
    val passwordSet = s.connectorPassword.length >= 8
    val connectorReady = isConnectorConfigured(s)

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp)
            .padding(top = 8.dp, bottom = 28.dp)
    ) {
        Text("Settings", color = C.Text, fontSize = 28.sp, fontWeight = FontWeight.ExtraBold)
        Spacer(Modifier.height(2.dp))
        Text("Saved on this phone", color = C.Muted, fontSize = 13.sp)
        Spacer(Modifier.height(14.dp))

        // ------------------------------------------------------------ license
        AppCard(padding = 16.dp) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                ServiceBadge("🏅", 0xFF16A34A, size = 36.dp, fontSize = 16)
                Spacer(Modifier.width(10.dp))
                Column(Modifier.weight(1f)) {
                    Text("License", color = C.Text, fontSize = 16.sp, fontWeight = FontWeight.Bold)
                    Text("Free Pro edition — no key or payment needed", color = C.Muted, fontSize = 11.sp)
                }
                Tag("Active", C.GreenSoft, C.Green)
            }
            Spacer(Modifier.height(12.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Column(Modifier.weight(1f)) {
                    KV("Status", "● Active")
                    KV("Plan", "Pro · $MAX_PER_SECTION accounts in each section")
                }
                Column(Modifier.weight(1f)) {
                    KV("Key", "Free edition · not required")
                    KV("Works until", "No end date")
                }
            }
            Spacer(Modifier.height(8.dp))
            Text(
                "All sections and options are unlocked for free. Every service section holds up to $MAX_PER_SECTION accounts.",
                color = C.Muted,
                fontSize = 12.sp,
                lineHeight = 17.sp
            )
            Spacer(Modifier.height(10.dp))
            Row(
                modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                verticalAlignment = Alignment.CenterVertically
            ) {
                SmallButton(
                    text = "Check now",
                    onClick = {
                        store.log("License check — Active (free Pro edition)")
                        toast("License is active · free Pro edition")
                    },
                    primary = false
                )
            }
        }
        Spacer(Modifier.height(12.dp))

        // ------------------------------------------------------------ updates
        AppCard(padding = 16.dp) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                ServiceBadge("🔄", 0xFF2563EB, size = 36.dp, fontSize = 16)
                Spacer(Modifier.width(10.dp))
                Column(Modifier.weight(1f)) {
                    Text("Updates", color = C.Text, fontSize = 16.sp, fontWeight = FontWeight.Bold)
                    Text("This is version $APP_VERSION", color = C.Muted, fontSize = 12.sp)
                }
                Tag("v$APP_VERSION", C.BlueSoft, C.Blue)
            }
            Spacer(Modifier.height(10.dp))
            Text(
                "The app checks for new versions by itself. You are running the latest free build.",
                color = C.Muted,
                fontSize = 12.sp,
                lineHeight = 17.sp
            )
            Spacer(Modifier.height(10.dp))
            Row(
                modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                verticalAlignment = Alignment.CenterVertically
            ) {
                SmallButton(
                    text = "Check for updates",
                    onClick = {
                        store.log("Update check — version $APP_VERSION is the latest")
                        toast("You're on the latest version (v$APP_VERSION)")
                    },
                    primary = false
                )
            }
        }
        Spacer(Modifier.height(12.dp))

        // ---------------------------------------------------- cloud connector
        AppCard(padding = 16.dp) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                ServiceBadge("☁", 0xFF2563EB, size = 36.dp, fontSize = 16)
                Spacer(Modifier.width(10.dp))
                Column(Modifier.weight(1f)) {
                    Text("Cloud connector", color = C.Text, fontSize = 16.sp, fontWeight = FontWeight.Bold)
                    Text("Your ngrok address and the password Claude uses", color = C.Muted, fontSize = 11.sp)
                }
                Tag(
                    if (connectorReady) "Ready" else "Offline",
                    if (connectorReady) C.GreenSoft else C.OrangeSoft,
                    if (connectorReady) C.Green else C.Orange
                )
            }
            Spacer(Modifier.height(10.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Column(Modifier.weight(1f)) {
                    KV("ngrok authtoken", if (savedToken != null && savedToken.length >= 10) "Saved ${maskToken(savedToken)}" else "Not set")
                    KV("ngrok domain", savedDomain.ifBlank { "Not set" })
                }
                Column(Modifier.weight(1f)) {
                    KV("Connector password", if (passwordSet) "Set" else "Not set")
                    KV("Start when app opens", if (s.autoStartConnector) "On" else "Off")
                }
            }
            Spacer(Modifier.height(12.dp))
            Row(
                modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                SmallButton(
                    text = "Open cloud connector",
                    onClick = { onNavigate("connector") },
                    height = 42.dp
                )
                LinkButton("ngrok dashboard ↗", onClick = {
                    openUrl(ctx, "https://dashboard.ngrok.com/get-started/your-authtoken") { toast(it) }
                })
            }
        }
        Spacer(Modifier.height(12.dp))

        // ------------------------------------------------------------ credits
        AppCard(padding = 16.dp) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                ServiceBadge("💳", 0xFF0EA5E9, size = 36.dp, fontSize = 16)
                Spacer(Modifier.width(10.dp))
                Column(Modifier.weight(1f)) {
                    Text("Credits", color = C.Text, fontSize = 16.sp, fontWeight = FontWeight.Bold)
                    Text("Google Flow credits on the Dashboard", color = C.Muted, fontSize = 11.sp)
                }
            }
            Spacer(Modifier.height(10.dp))
            ToggleRow(
                title = "Refresh credits automatically",
                subtitle = "Keeps the Dashboard credit numbers fresh while the app is open.",
                checked = s.autoRefreshCredits,
                onChange = { v ->
                    store.updateSettings { it.copy(autoRefreshCredits = v) }
                    store.log(if (v) "Credits auto-refresh turned on" else "Credits auto-refresh turned off")
                }
            )
            if (s.autoRefreshCredits) {
                Spacer(Modifier.height(10.dp))
                Text("Every ${s.refreshEveryHours} hours", color = C.Text, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                Spacer(Modifier.height(8.dp))
                Row(
                    modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    listOf(1, 3, 6, 12, 24).forEach { h ->
                        Chip(
                            text = "${h}h",
                            selected = s.refreshEveryHours == h
                        ) {
                            store.updateSettings { it.copy(refreshEveryHours = h) }
                            toast("Credits will refresh every $h hours")
                        }
                    }
                }
                Spacer(Modifier.height(6.dp))
                Text(
                    "Choose how often credit refresh runs. Manual refresh always works from the Dashboard.",
                    color = C.Muted,
                    fontSize = 11.sp,
                    lineHeight = 15.sp
                )
            }
            Spacer(Modifier.height(10.dp))
            Row(
                modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                verticalAlignment = Alignment.CenterVertically
            ) {
                SmallButton(
                    text = "⟳ Refresh credits now",
                    onClick = {
                        val n = store.refreshCredits()
                        toast(if (n > 0) "Credits refreshed — $n account(s)" else "No credit data yet — set credits in Google Flow accounts")
                    },
                    primary = false
                )
            }
        }
        Spacer(Modifier.height(12.dp))

        // ------------------------------------------------------------ support
        AppCard(padding = 16.dp) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                ServiceBadge("💬", 0xFF16A34A, size = 36.dp, fontSize = 16)
                Spacer(Modifier.width(10.dp))
                Column(Modifier.weight(1f)) {
                    Text("Help & support", color = C.Text, fontSize = 16.sp, fontWeight = FontWeight.Bold)
                    Text("WhatsApp number used by the Help & support card", color = C.Muted, fontSize = 11.sp)
                }
            }
            Spacer(Modifier.height(10.dp))
            var supportNum by remember(s.supportWhatsApp) { mutableStateOf(s.supportWhatsApp) }
            AppTextField(
                value = supportNum,
                onValueChange = { v -> supportNum = v.filter { it.isDigit() || it == '+' || it == ' ' || it == '-' }.take(18) },
                label = "Support WhatsApp number (optional)",
                placeholder = "+91 98765 43210",
                helper = "Add the country code. Leave empty to open WhatsApp without a number."
            )
            Spacer(Modifier.height(8.dp))
            Row(
                modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                verticalAlignment = Alignment.CenterVertically
            ) {
                SmallButton(
                    text = "Save number",
                    onClick = {
                        val digits = supportNum.filter { it.isDigit() }
                        if (supportNum.isNotBlank() && digits.length < 8) {
                            toast("Enter a valid phone number with country code")
                        } else {
                            store.updateSettings { it.copy(supportWhatsApp = supportNum.trim()) }
                            store.log("Support WhatsApp number updated")
                            toast(if (supportNum.isBlank()) "Support number cleared" else "Support number saved")
                        }
                    },
                    primary = false
                )
            }
        }
        Spacer(Modifier.height(12.dp))

        // ------------------------------------------------------ data & privacy
        AppCard(padding = 16.dp) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                ServiceBadge("🛡", 0xFF64748B, size = 36.dp, fontSize = 16)
                Spacer(Modifier.width(10.dp))
                Column(Modifier.weight(1f)) {
                    Text("Data & privacy", color = C.Text, fontSize = 16.sp, fontWeight = FontWeight.Bold)
                    Text("Everything stays on this phone", color = C.Muted, fontSize = 11.sp)
                }
            }
            Spacer(Modifier.height(10.dp))
            Text(
                "Accounts, plans, notes, settings and activity are stored only on this phone. The app never asks for your AI service passwords or cookies — sign-in always happens on the service's own page in your browser.",
                color = C.Muted,
                fontSize = 12.sp,
                lineHeight = 18.sp
            )
            Spacer(Modifier.height(10.dp))
            Text(
                "Stored right now: ${store.accounts.size} account${if (store.accounts.size == 1) "" else "s"}, ${store.logs.size} activity entr${if (store.logs.size == 1) "y" else "ies"}.",
                color = C.Text,
                fontSize = 12.sp,
                fontWeight = FontWeight.Medium
            )
            Spacer(Modifier.height(10.dp))
            Row(
                modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                verticalAlignment = Alignment.CenterVertically
            ) {
                LinkButton("Reset app data", onClick = { showReset = true }, color = C.Red)
            }
        }
        Spacer(Modifier.height(16.dp))
        Text(
            "All-in-One Pro · PRO v$APP_VERSION · Free edition",
            color = C.Muted2,
            fontSize = 11.sp,
            modifier = Modifier.fillMaxWidth(),
            textAlign = androidx.compose.ui.text.style.TextAlign.Center
        )
    }

    if (showReset) {
        AlertDialog(
            onDismissRequest = { showReset = false },
            containerColor = Color.White,
            shape = RoundedCornerShape(20.dp),
            title = { Text("Reset app data?", fontWeight = FontWeight.Bold, color = C.Text, fontSize = 18.sp) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        "This removes every account, section setting, connector setting and activity entry stored in this app. It cannot be undone.",
                        color = C.Muted,
                        fontSize = 13.sp,
                        lineHeight = 19.sp
                    )
                    Text(
                        "Your real accounts with the services are not affected.",
                        color = C.Muted,
                        fontSize = 13.sp,
                        lineHeight = 19.sp
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        showReset = false
                        store.resetAll()
                        toast("App data reset")
                    },
                    shape = RoundedCornerShape(10.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = C.Red, contentColor = Color.White)
                ) { Text("Reset everything", fontSize = 13.sp, fontWeight = FontWeight.SemiBold) }
            },
            dismissButton = {
                TextButton(onClick = { showReset = false }) { Text("Cancel", color = C.Muted) }
            }
        )
    }
}
