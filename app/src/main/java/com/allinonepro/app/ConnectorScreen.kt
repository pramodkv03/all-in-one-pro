package com.allinonepro.app

import androidx.compose.foundation.BorderStroke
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
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.net.HttpURLConnection
import java.net.URL

@Composable
fun ConnectorScreen(
    store: AppStore,
    onOpenSettings: () -> Unit,
    toast: (String) -> Unit
) {
    val ctx = LocalContext.current
    val scope = rememberCoroutineScope()
    val s = store.settings

    // Fields keep what the user typed; they sync back when saved settings change.
    var tokenInput by remember(s.ngrokToken) { mutableStateOf(s.ngrokToken) }
    var domainInput by remember(s.ngrokDomain) { mutableStateOf(s.ngrokDomain) }
    var newPassword by remember { mutableStateOf("") }
    var confirmPassword by remember { mutableStateOf("") }
    var passwordError by remember { mutableStateOf<String?>(null) }
    var testing by remember { mutableStateOf(false) }
    var testResult by remember { mutableStateOf<String?>(null) }
    var testOk by remember { mutableStateOf<Boolean?>(null) }

    val savedToken = parseNgrokToken(s.ngrokToken)
    val savedDomain = normalizeDomain(s.ngrokDomain)
    val configured = isConnectorConfigured(s)
    val passwordSet = s.connectorPassword.length >= 8

    fun saveNgrok() {
        val parsed = parseNgrokToken(tokenInput)
        val domain = normalizeDomain(domainInput)
        if (parsed == null || parsed.length < 10) {
            toast("Paste a valid ngrok authtoken (or the whole add-authtoken line)")
            return
        }
        if (!isValidNgrokDomain(domain)) {
            toast("Enter a valid ngrok domain, like something.ngrok-free.dev")
            return
        }
        store.updateSettings { it.copy(ngrokToken = parsed, ngrokDomain = domain) }
        store.log("Saved ngrok settings · domain $domain")
        toast("ngrok settings saved")
    }

    fun savePassword() {
        val pw = newPassword.trim()
        if (pw.length < 8) {
            passwordError = "Use at least 8 characters"
            return
        }
        if (pw != confirmPassword.trim()) {
            passwordError = "Passwords do not match"
            return
        }
        passwordError = null
        store.updateSettings { it.copy(connectorPassword = pw) }
        store.log("Connector password changed")
        newPassword = ""
        confirmPassword = ""
        toast("Connector password set")
    }

    fun testTunnel() {
        val host = normalizeDomain(domainInput.ifBlank { s.ngrokDomain })
        if (!isValidNgrokDomain(host)) {
            toast("Save a valid ngrok domain first, then test the tunnel")
            return
        }
        if (testing) return
        testing = true
        testResult = null
        testOk = null
        scope.launch {
            val outcome = withContext(Dispatchers.IO) {
                try {
                    val conn = URL("https://$host").openConnection() as HttpURLConnection
                    conn.connectTimeout = 8000
                    conn.readTimeout = 8000
                    conn.requestMethod = "GET"
                    conn.instanceFollowRedirects = false
                    val code = conn.responseCode
                    conn.disconnect()
                    if (code == 200 || code == 204 || code == 301 || code == 302 || code == 307 || code == 308) {
                        Triple(true, "Tunnel is online", "https://$host answered with HTTP $code.")
                    } else if (code == 404 || code == 502 || code == 503) {
                        Triple(false, "Domain found, but no connector is answering", "HTTP $code means the ngrok address exists but nothing is connected yet. Start the desktop connector with these settings.")
                    } else {
                        Triple(true, "Domain answered", "https://$host replied with HTTP $code.")
                    }
                } catch (e: Exception) {
                    Triple(false, "Could not reach the tunnel", e.message ?: "Network error")
                }
            }
            testing = false
            testOk = outcome.first
            testResult = "${outcome.second} — ${outcome.third}"
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp)
            .padding(top = 8.dp, bottom = 28.dp)
    ) {
        // ------------------------------------------------------------- header
        Row(verticalAlignment = Alignment.CenterVertically) {
            ServiceBadge("☁", 0xFF2563EB, size = 52.dp, fontSize = 24)
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Text("Cloud connector", color = C.Text, fontSize = 24.sp, fontWeight = FontWeight.ExtraBold)
                Spacer(Modifier.height(2.dp))
                Text("Your ngrok address and the password Claude uses", color = C.Muted, fontSize = 12.sp, lineHeight = 16.sp)
            }
        }
        Spacer(Modifier.height(14.dp))

        // ------------------------------------------------------- status card
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(18.dp),
            color = C.Navy,
            border = BorderStroke(1.dp, C.Navy)
        ) {
            Column(Modifier.padding(16.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        Modifier
                            .size(10.dp)
                            .clip(CircleShape)
                            .background(if (configured) Color(0xFF34D399) else Color(0xFF60A5FA))
                    )
                    Spacer(Modifier.width(9.dp))
                    Column(Modifier.weight(1f)) {
                        Text(
                            if (configured) "Connector ready to pair" else "Connector offline",
                            color = Color.White,
                            fontSize = 15.sp,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            if (configured) "Settings saved on this phone" else "Fill in the three things below to finish setup",
                            color = C.SidebarMuted,
                            fontSize = 11.sp
                        )
                    }
                    Tag(if (configured) "Ready" else "Offline", if (configured) Color(0xFF14532D) else Color(0xFF1E3A8A), if (configured) Color(0xFF86EFAC) else Color(0xFFBFDBFE))
                }
                if (savedDomain.isNotBlank()) {
                    Spacer(Modifier.height(12.dp))
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(12.dp),
                        color = C.NavyDeep
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(Modifier.weight(1f)) {
                                Text("NGROK ADDRESS", color = C.SidebarMuted, fontSize = 9.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.sp)
                                Spacer(Modifier.height(2.dp))
                                Text("https://$savedDomain", color = Color.White, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                            }
                            LinkButton("Copy", onClick = {
                                val cm = ctx.getSystemService(android.content.Context.CLIPBOARD_SERVICE) as android.content.ClipboardManager
                                cm.setPrimaryClip(android.content.ClipData.newPlainText("ngrok address", "https://$savedDomain"))
                                toast("Address copied")
                            }, color = Color(0xFF93C5FD))
                        }
                    }
                }
                Spacer(Modifier.height(12.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    SmallButton(
                        text = if (testing) "Testing…" else "Test tunnel",
                        onClick = { testTunnel() },
                        modifier = Modifier.weight(1f),
                        enabled = !testing
                    )
                    SmallButton(
                        text = "Open address",
                        onClick = {
                            val host = savedDomain.ifBlank { "" }
                            if (host.isBlank()) toast("Save an ngrok domain first")
                            else openUrl(ctx, "https://$host") { toast(it) }
                        },
                        modifier = Modifier.weight(1f),
                        primary = false,
                        onDark = true
                    )
                }
                if (testResult != null) {
                    Spacer(Modifier.height(10.dp))
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(12.dp),
                        color = if (testOk == true) Color(0xFF0F2E24) else Color(0xFF3A2410)
                    ) {
                        Text(
                            testResult ?: "",
                            color = if (testOk == true) Color(0xFFA7F3D0) else Color(0xFFFCD9A8),
                            fontSize = 12.sp,
                            lineHeight = 17.sp,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp)
                        )
                    }
                }
            }
        }
        Spacer(Modifier.height(12.dp))

        // ------------------------------------------------------- how it works
        AppCard(padding = 14.dp) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                ServiceBadge("🔗", 0xFF0EA5E9, size = 32.dp, fontSize = 14)
                Spacer(Modifier.width(9.dp))
                Text("How the connector works", color = C.Text, fontSize = 15.sp, fontWeight = FontWeight.Bold)
            }
            Spacer(Modifier.height(10.dp))
            val steps = listOf(
                "Save your ngrok authtoken and ngrok domain below.",
                "Set a connector password of at least 8 characters.",
                "Run the desktop connector on your PC with the same settings. Claude connects through your ngrok address to reach the accounts on that PC."
            )
            steps.forEachIndexed { index, line ->
                if (index > 0) Spacer(Modifier.height(8.dp))
                Row {
                    Text("${index + 1}.", color = C.Blue, fontSize = 13.sp, fontWeight = FontWeight.Bold, modifier = Modifier.width(20.dp))
                    Text(line, color = C.Muted, fontSize = 12.sp, lineHeight = 17.sp, modifier = Modifier.weight(1f))
                }
            }
            Spacer(Modifier.height(10.dp))
            NoticeBox(
                text = "This phone saves the connector settings and your accounts. The tunnel itself is started by the desktop connector on your PC.",
                info = true
            )
        }
        Spacer(Modifier.height(12.dp))

        // -------------------------------------------------------- ngrok card
        AppCard(padding = 14.dp) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                ServiceBadge("🔑", 0xFF2563EB, size = 32.dp, fontSize = 14)
                Spacer(Modifier.width(9.dp))
                Column(Modifier.weight(1f)) {
                    Text("ngrok tunnel", color = C.Text, fontSize = 15.sp, fontWeight = FontWeight.Bold)
                    Text("Address and token for the tunnel", color = C.Muted, fontSize = 11.sp)
                }
                Tag(if (savedToken != null && isValidNgrokDomain(savedDomain)) "Saved" else "Not set", if (savedToken != null && isValidNgrokDomain(savedDomain)) C.GreenSoft else C.OrangeSoft, if (savedToken != null && isValidNgrokDomain(savedDomain)) C.Green else C.Orange)
            }
            Spacer(Modifier.height(12.dp))
            AppTextField(
                value = tokenInput,
                onValueChange = { tokenInput = it },
                label = "ngrok authtoken",
                placeholder = "Paste your ngrok authtoken",
                helper = "Paste either the token or the whole \"ngrok config add-authtoken ...\" line."
            )
            Spacer(Modifier.height(4.dp))
            Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), verticalAlignment = Alignment.CenterVertically) {
                LinkButton("Get it ↗", onClick = { openUrl(ctx, "https://dashboard.ngrok.com/get-started/your-authtoken") { toast(it) } })
                if (savedToken != null) {
                    Text("Saved token: ${maskToken(savedToken)}", color = C.Muted2, fontSize = 11.sp)
                }
            }
            Spacer(Modifier.height(6.dp))
            AppTextField(
                value = domainInput,
                onValueChange = { domainInput = it },
                label = "ngrok domain",
                placeholder = "something.ngrok-free.dev",
                helper = "The https:// address Claude will use to reach your connector."
            )
            Spacer(Modifier.height(4.dp))
            Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), verticalAlignment = Alignment.CenterVertically) {
                LinkButton("Domains ↗", onClick = { openUrl(ctx, "https://dashboard.ngrok.com/domains") { toast(it) } })
                if (savedDomain.isNotBlank()) {
                    Text("Saved domain: $savedDomain", color = C.Muted2, fontSize = 11.sp)
                }
            }
            Spacer(Modifier.height(10.dp))
            SmallButton(
                text = "Save ngrok settings",
                onClick = { saveNgrok() },
                modifier = Modifier.fillMaxWidth(),
                height = 42.dp
            )
        }
        Spacer(Modifier.height(12.dp))

        // ----------------------------------------------------- password card
        AppCard(padding = 14.dp) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                ServiceBadge("🔒", 0xFF7C3AED, size = 32.dp, fontSize = 14)
                Spacer(Modifier.width(9.dp))
                Column(Modifier.weight(1f)) {
                    Text("Connector password", color = C.Text, fontSize = 15.sp, fontWeight = FontWeight.Bold)
                    Text("Claude asks for it when it connects", color = C.Muted, fontSize = 11.sp)
                }
                Tag(if (passwordSet) "Set" else "Not set", if (passwordSet) C.GreenSoft else C.RedSoft, if (passwordSet) C.Green else C.Red)
            }
            Spacer(Modifier.height(12.dp))
            AppTextField(
                value = newPassword,
                onValueChange = { newPassword = it; passwordError = null },
                label = if (passwordSet) "New password" else "Password",
                placeholder = "At least 8 characters",
                isPassword = true
            )
            Spacer(Modifier.height(8.dp))
            AppTextField(
                value = confirmPassword,
                onValueChange = { confirmPassword = it; passwordError = null },
                label = "Confirm password",
                placeholder = "Type it again",
                isPassword = true
            )
            if (passwordError != null) {
                Spacer(Modifier.height(6.dp))
                Text(passwordError ?: "", color = C.Red, fontSize = 12.sp, fontWeight = FontWeight.Medium)
            }
            Spacer(Modifier.height(8.dp))
            Text(
                "At least 8 characters. Claude asks for it when it connects. Changing it signs Claude out until you connect again.",
                color = C.Muted,
                fontSize = 11.sp,
                lineHeight = 15.sp
            )
            Spacer(Modifier.height(10.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                SmallButton(
                    text = if (passwordSet) "Change password" else "Set password",
                    onClick = { savePassword() },
                    modifier = Modifier.weight(1f),
                    height = 42.dp
                )
                if (passwordSet) {
                    LinkButton("Remove password", onClick = {
                        store.updateSettings { it.copy(connectorPassword = "") }
                        store.log("Connector password removed")
                        toast("Connector password removed")
                    }, color = C.Red)
                }
            }
        }
        Spacer(Modifier.height(12.dp))

        // ------------------------------------------------------ auto-start
        AppCard(padding = 14.dp) {
            ToggleRow(
                title = "Start the connector when the app opens",
                subtitle = "So Claude can use your accounts as soon as the app is running. On this phone the setting is saved for when you connect to your PC bridge.",
                checked = s.autoStartConnector,
                onChange = { v ->
                    store.updateSettings { it.copy(autoStartConnector = v) }
                    store.log(if (v) "Auto-start connector turned on" else "Auto-start connector turned off")
                }
            )
            Spacer(Modifier.height(10.dp))
            Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), verticalAlignment = Alignment.CenterVertically) {
                LinkButton("Credits auto-refresh settings →", onClick = { onOpenSettings() })
            }
        }
    }
}
