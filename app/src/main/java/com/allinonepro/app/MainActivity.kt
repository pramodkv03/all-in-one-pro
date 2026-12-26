package com.allinonepro.app

import android.net.Uri
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Menu
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DrawerValue
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalDrawerSheet
import androidx.compose.material3.ModalNavigationDrawer
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.lightColorScheme
import androidx.compose.material3.rememberDrawerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val store = AppStore(applicationContext)
        setContent {
            MaterialTheme(
                colorScheme = lightColorScheme(
                    primary = C.Blue,
                    onPrimary = Color.White,
                    secondary = C.Blue,
                    background = C.Bg,
                    onBackground = C.Text,
                    surface = C.Card,
                    onSurface = C.Text,
                    surfaceVariant = C.BlueSoft,
                    onSurfaceVariant = C.Muted,
                    outline = C.Border,
                    error = C.Red
                )
            ) {
                AllInOneApp(store)
            }
        }
    }
}

@Composable
fun AllInOneApp(store: AppStore) {
    val ctx = LocalContext.current
    val scope = rememberCoroutineScope()
    val snack = remember { SnackbarHostState() }
    var current by rememberSaveable { mutableStateOf("dashboard") }
    val drawerState = rememberDrawerState(DrawerValue.Closed)
    var showHelp by remember { mutableStateOf(false) }

    val toast: (String) -> Unit = { msg ->
        scope.launch {
            snack.currentSnackbarData?.dismiss()
            snack.showSnackbar(msg)
        }
    }

    // Credits auto-refresh while the app is open. It runs on the chosen
    // schedule (every 6 hours by default) as soon as Google Flow has accounts.
    LaunchedEffect(store.settings.autoRefreshCredits, store.settings.refreshEveryHours) {
        if (!store.settings.autoRefreshCredits) return@LaunchedEffect
        val intervalMs = store.settings.refreshEveryHours.coerceAtLeast(1) * 3_600_000L
        while (true) {
            val flowAccounts = store.accountsFor("googleflow")
            val last = store.state("googleflow").lastRun
            if (flowAccounts.isNotEmpty() && (last == 0L || System.currentTimeMillis() - last >= intervalMs)) {
                store.refreshCredits()
            }
            delay(60_000L)
        }
    }

    fun navigate(id: String) {
        current = id
        scope.launch { drawerState.close() }
    }

    BackHandler(enabled = drawerState.isOpen || current != "dashboard") {
        if (drawerState.isOpen) {
            scope.launch { drawerState.close() }
        } else {
            current = "dashboard"
        }
    }

    val pageName = when (current) {
        "dashboard" -> "Dashboard"
        "connector" -> "Cloud connector"
        "settings" -> "Settings"
        "activity" -> "Activity"
        else -> serviceById(current)?.navLabel ?: "Dashboard"
    }

    ModalNavigationDrawer(
        drawerState = drawerState,
        gesturesEnabled = drawerState.isOpen,
        drawerContent = {
            Sidebar(
                store = store,
                current = current,
                onSelect = { navigate(it) },
                onHelp = {
                    showHelp = true
                    scope.launch { drawerState.close() }
                }
            )
        }
    ) {
        Scaffold(
            containerColor = C.Bg,
            snackbarHost = { SnackbarHost(snack) }
        ) { padding ->
            Column(Modifier.fillMaxSize().padding(padding)) {
                TopBar(
                    pageName = pageName,
                    onMenu = { scope.launch { drawerState.open() } }
                )
                Box(Modifier.fillMaxSize()) {
                    when (current) {
                        "dashboard" -> DashboardScreen(
                            store = store,
                            onOpenService = { navigate(it) },
                            toast = toast
                        )
                        "connector" -> ConnectorScreen(
                            store = store,
                            onOpenSettings = { navigate("settings") },
                            toast = toast
                        )
                        "settings" -> SettingsScreen(store = store, onNavigate = { navigate(it) }, toast = toast)
                        "activity" -> ActivityScreen(store = store, toast = toast)
                        else -> {
                            val def = serviceById(current)
                            if (def == null) {
                                DashboardScreen(store, onOpenService = { navigate(it) }, toast = toast)
                            } else {
                                key(def.id) {
                                    ServiceScreen(
                                        store = store,
                                        def = def,
                                        onNavigate = { navigate(it) },
                                        toast = toast
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showHelp) {
        HelpDialog(
            store = store,
            onDismiss = { showHelp = false },
            onOpenWhatsApp = {
                val digits = store.settings.supportWhatsApp.filter { it.isDigit() }
                val text = Uri.encode("Hi, I need help with All-in-One Pro")
                val url = if (digits.isNotBlank()) "https://wa.me/$digits?text=$text" else "https://wa.me/?text=$text"
                showHelp = false
                openUrl(ctx, url) { toast(it) }
            }
        )
    }
}

@Composable
private fun TopBar(pageName: String, onMenu: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(C.Bg)
            .padding(start = 6.dp, end = 14.dp, top = 8.dp, bottom = 4.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        IconButton(onClick = onMenu) {
            Icon(Icons.Default.Menu, contentDescription = "Menu", tint = C.Navy)
        }
        Row(Modifier.weight(1f), verticalAlignment = Alignment.CenterVertically) {
            Text("All-in-One Pro", fontSize = 12.sp, color = C.Muted, fontWeight = FontWeight.Medium)
            Text("  /  ", fontSize = 12.sp, color = C.Muted2)
            Text(pageName, fontSize = 14.sp, color = C.Text, fontWeight = FontWeight.Bold)
        }
        Surface(color = C.Navy, shape = RoundedCornerShape(8.dp)) {
            Text(
                "PRO",
                color = Color.White,
                fontSize = 10.sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = 1.sp,
                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
            )
        }
    }
}

@Composable
private fun Sidebar(
    store: AppStore,
    current: String,
    onSelect: (String) -> Unit,
    onHelp: () -> Unit
) {
    ModalDrawerSheet(
        modifier = Modifier.width(304.dp).fillMaxHeight(),
        drawerShape = RoundedCornerShape(topEnd = 24.dp, bottomEnd = 24.dp),
        drawerContainerColor = C.Navy,
        drawerContentColor = C.SidebarText
    ) {
        Column(Modifier.fillMaxHeight()) {
            // Brand
            Row(
                modifier = Modifier.padding(start = 18.dp, end = 16.dp, top = 14.dp, bottom = 8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .clip(RoundedCornerShape(11.dp))
                        .background(C.Blue),
                    contentAlignment = Alignment.Center
                ) {
                    Text("▶", color = Color.White, fontSize = 16.sp)
                }
                Spacer(Modifier.width(12.dp))
                Column {
                    Text("All-in-One Pro", color = Color.White, fontSize = 16.sp, fontWeight = FontWeight.Bold)
                    Text("PRO", color = C.SidebarMuted, fontSize = 10.sp, fontWeight = FontWeight.Bold, letterSpacing = 2.sp)
                }
            }

            Column(
                modifier = Modifier
                    .weight(1f)
                    .verticalScroll(rememberScrollState())
                    .padding(bottom = 8.dp)
            ) {
                DrawerItem("Dashboard", "▦", current == "dashboard", null, Modifier.padding(top = 6.dp)) { onSelect("dashboard") }

                DrawerHeader("Accounts")
                SERVICES.forEach { def ->
                    val count = store.accountsFor(if (def.usesGoogleFlow) "googleflow" else def.id).size
                    DrawerItem(
                        label = def.navLabel,
                        emoji = def.emoji,
                        selected = current == def.id,
                        badge = if (count > 0) count.toString() else null
                    ) { onSelect(def.id) }
                }

                DrawerHeader("Connect")
                DrawerItem("Cloud connector", "☁", current == "connector", null) { onSelect("connector") }

                DrawerHeader("System")
                DrawerItem("Settings", "⚙", current == "settings", null) { onSelect("settings") }
                DrawerItem("Activity", "📈", current == "activity", null) { onSelect("activity") }
            }

            // Pinned footer
            Column(Modifier.padding(horizontal = 12.dp).padding(bottom = 10.dp)) {
                Box(Modifier.fillMaxWidth().height(1.dp).background(Color(0x22FFFFFF)))
                Spacer(Modifier.height(10.dp))
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(14.dp))
                        .background(C.NavyCard)
                        .clickable(onClick = onHelp)
                        .padding(horizontal = 12.dp, vertical = 11.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier.size(34.dp).clip(CircleShape).background(Color(0x332563EB)),
                        contentAlignment = Alignment.Center
                    ) { Text("💬", fontSize = 15.sp) }
                    Spacer(Modifier.width(10.dp))
                    Column {
                        Text("Help & support", color = Color.White, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                        Text("Chat on WhatsApp", color = C.SidebarMuted, fontSize = 11.sp)
                    }
                }
                Spacer(Modifier.height(8.dp))
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(14.dp))
                        .background(C.NavyDeep)
                        .padding(horizontal = 12.dp, vertical = 11.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    val connectorReady = isConnectorConfigured(store.settings)
                    Box(
                        Modifier
                            .size(9.dp)
                            .clip(CircleShape)
                            .background(if (connectorReady) Color(0xFF34D399) else Color(0xFF60A5FA))
                    )
                    Spacer(Modifier.width(10.dp))
                    Column {
                        Text(
                            if (connectorReady) "Connector configured" else "Connector offline",
                            color = Color.White,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                        Text(
                            if (connectorReady) "Start the PC bridge to go online" else "Claude can't reach this PC yet",
                            color = C.SidebarMuted,
                            fontSize = 11.sp
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun DrawerHeader(text: String) {
    Text(
        text.uppercase(),
        color = C.SidebarMuted,
        fontSize = 10.sp,
        fontWeight = FontWeight.Bold,
        letterSpacing = 1.6.sp,
        modifier = Modifier.padding(start = 20.dp, top = 16.dp, bottom = 5.dp)
    )
}

@Composable
private fun DrawerItem(
    label: String,
    emoji: String,
    selected: Boolean,
    badge: String?,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 10.dp, vertical = 1.dp)
            .clip(RoundedCornerShape(12.dp))
            .background(if (selected) C.NavyActive else Color.Transparent)
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(Modifier.width(28.dp), contentAlignment = Alignment.CenterStart) {
            Text(emoji, fontSize = 15.sp)
        }
        Text(
            label,
            color = if (selected) Color.White else C.SidebarText,
            fontSize = 14.sp,
            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
            modifier = Modifier.weight(1f)
        )
        if (badge != null) {
            Surface(color = Color(0x22FFFFFF), shape = RoundedCornerShape(50)) {
                Text(
                    badge,
                    color = C.SidebarText,
                    fontSize = 10.sp,
                    modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                )
            }
        }
    }
}

@Composable
private fun HelpDialog(store: AppStore, onDismiss: () -> Unit, onOpenWhatsApp: () -> Unit) {
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = Color.White,
        shape = RoundedCornerShape(20.dp),
        title = { Text("Help & support", fontWeight = FontWeight.Bold, color = C.Text, fontSize = 18.sp) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Chat on WhatsApp", color = C.Text, fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
                Text(
                    "Support can help you add accounts, understand the per-service options and keep your data safe.",
                    color = C.Muted,
                    fontSize = 13.sp,
                    lineHeight = 19.sp
                )
                Text(
                    "This app never asks for your AI service passwords. Sign-in always happens on the service's own page in your browser.",
                    color = C.Muted,
                    fontSize = 13.sp,
                    lineHeight = 19.sp
                )
                val num = store.settings.supportWhatsApp.trim()
                if (num.isNotBlank()) {
                    Text("Support number: $num", color = C.Blue, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                } else {
                    Text("Tip: you can set a support WhatsApp number in Settings.", color = C.Muted2, fontSize = 11.sp)
                }
            }
        },
        confirmButton = {
            Button(
                onClick = onOpenWhatsApp,
                shape = RoundedCornerShape(10.dp),
                colors = ButtonDefaults.buttonColors(containerColor = C.Blue, contentColor = Color.White)
            ) { Text("Open WhatsApp", fontSize = 13.sp) }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Close", color = C.Muted) }
        }
    )
}
