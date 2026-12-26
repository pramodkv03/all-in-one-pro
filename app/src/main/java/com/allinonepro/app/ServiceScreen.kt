package com.allinonepro.app

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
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
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

@Composable
fun ServiceScreen(
    store: AppStore,
    def: ServiceDef,
    onNavigate: (String) -> Unit,
    toast: (String) -> Unit
) {
    val ctx = LocalContext.current

    // Gemini runs inside the Google Flow browsers, so its accounts and the
    // "At once" window setting both live in the Google Flow section.
    val windowDef = if (def.usesGoogleFlow) serviceById("googleflow") ?: def else def
    val accounts = store.accountsFor(windowDef.id)
    val browserState = store.state(windowDef.id)
    val urlState = store.state(def.id)
    val urlValue = urlState.url
    val signedIn = accounts.count { it.signedIn }

    var showAdd by remember { mutableStateOf(false) }
    var showAddMany by remember { mutableStateOf(false) }
    var editAccount by remember { mutableStateOf<AiAccount?>(null) }
    var creditsAccount by remember { mutableStateOf<AiAccount?>(null) }
    var deleteTarget by remember { mutableStateOf<AiAccount?>(null) }
    var showVpnHelp by remember { mutableStateOf(false) }
    var query by remember { mutableStateOf("") }

    val vpnPicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri: Uri? ->
        if (uri != null) {
            val name = displayNameOf(ctx, uri) ?: uri.lastPathSegment ?: "vpn-config.ovpn"
            store.updateState(def.id) { it.copy(vpnFile = name) }
            store.log("Selected VPN file \"$name\" for ${def.navLabel}")
            toast("VPN file selected: $name")
        }
    }

    fun doRun(background: Boolean) {
        if (accounts.isEmpty()) {
            toast(if (def.usesGoogleFlow) "Add a Google Flow account first" else "Add a ${def.navLabel} account first")
            return
        }
        val n = store.runCheck(def, background)
        val signedNow = accounts.count { it.signedIn }
        toast(if (background) "Checking $n account(s) in the background · $signedNow signed in" else "Checked $n account(s) · $signedNow signed in")
    }

    fun openSignIn() {
        openUrl(ctx, urlValue.ifBlank { def.defaultUrl }) { toast(it) }
    }

    val filtered = if (query.isBlank()) accounts else accounts.filter {
        it.label.contains(query.trim(), ignoreCase = true) ||
            it.email.contains(query.trim(), ignoreCase = true) ||
            it.plan.contains(query.trim(), ignoreCase = true)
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
            ServiceBadge(def.emoji, def.tint, size = 52.dp, fontSize = 24)
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Text(def.title, color = C.Text, fontSize = 22.sp, fontWeight = FontWeight.ExtraBold, lineHeight = 26.sp)
                Spacer(Modifier.height(3.dp))
                Text(def.desc, color = C.Muted, fontSize = 12.sp, lineHeight = 16.sp)
            }
        }
        Spacer(Modifier.height(14.dp))

        // --------------------------------------------------------- stat cards
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            StatCard(
                label = "Accounts",
                value = accounts.size.toString(),
                sub = "in this section",
                emoji = "👤",
                modifier = Modifier.weight(1f)
            )
            StatCard(
                label = "Signed in",
                value = "$signedIn / ${accounts.size}",
                sub = if (signedIn > 0) "ready to use" else "sign in once per account",
                emoji = "✓",
                modifier = Modifier.weight(1f),
                highlight = signedIn > 0
            )
        }
        Spacer(Modifier.height(14.dp))

        // ------------------------------------------------------------ browsers
        AppCard(padding = 14.dp) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                ServiceBadge("🖥", 0xFF2563EB, size = 34.dp, fontSize = 15)
                Spacer(Modifier.width(9.dp))
                Column(Modifier.weight(1f)) {
                    Text("Browsers", color = C.Text, fontSize = 15.sp, fontWeight = FontWeight.Bold)
                    Text("Run one, or all accounts at once", color = C.Muted, fontSize = 11.sp)
                }
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    Tag("${browserState.checks} run${if (browserState.checks == 1) "" else "s"}", C.BlueSoft, C.Blue)
                }
            }
            Spacer(Modifier.height(10.dp))
            Text(
                def.helperOverride
                    ?: "At most ${windowDef.maxWindows} browser windows stay open; the oldest one closes when Claude opens another.",
                color = C.Muted,
                fontSize = 12.sp,
                lineHeight = 17.sp
            )
            Spacer(Modifier.height(10.dp))

            Row(
                modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("At once", color = C.Muted, fontSize = 11.sp, fontWeight = FontWeight.Medium)
                windowDef.atOnceOptions.forEach { n ->
                    Chip(
                        text = n.toString(),
                        selected = browserState.atOnceFor(windowDef) == n
                    ) {
                        store.updateState(windowDef.id) { it.copy(atOnce = n) }
                    }
                }
            }
            Spacer(Modifier.height(12.dp))

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                SmallButton(
                    text = "▶ Run",
                    onClick = { doRun(false) },
                    modifier = Modifier.weight(1f)
                )
                SmallButton(
                    text = "In background",
                    onClick = { doRun(true) },
                    modifier = Modifier.weight(1f),
                    primary = false
                )
            }
            Spacer(Modifier.height(12.dp))

            AppTextField(
                value = urlValue,
                onValueChange = { v -> store.updateState(def.id) { it.copy(url = v) } },
                label = "Website · ${def.urlLabel.ifBlank { def.defaultUrl }}",
                placeholder = def.defaultUrl,
                helper = "The page that opens when you sign in to an account."
            )
            Spacer(Modifier.height(6.dp))
            Row(
                modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                verticalAlignment = Alignment.CenterVertically
            ) {
                LinkButton("Open this page ↗", onClick = { openUrl(ctx, urlValue.ifBlank { def.defaultUrl }) { toast(it) } })
                LinkButton("Use default page", onClick = {
                    store.updateState(def.id) { it.copy(url = "") }
                    toast("Website reset to default")
                })
                LinkButton("Last run: ${timeAgo(browserState.lastRun)}", onClick = { }, color = C.Muted2)
            }
        }
        Spacer(Modifier.height(12.dp))

        // ---------------------------------------------------------------- plan
        AppCard(padding = 14.dp) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text("PLAN", color = C.Muted2, fontSize = 9.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.sp)
                    Spacer(Modifier.height(2.dp))
                    Text("${def.defaultPlan} plan", color = C.Text, fontSize = 16.sp, fontWeight = FontWeight.Bold)
                }
                Column(horizontalAlignment = Alignment.End) {
                    Text("${accounts.size} of $MAX_PER_SECTION accounts", color = C.Text, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                    Spacer(Modifier.height(2.dp))
                    Text("in this section", color = C.Muted, fontSize = 11.sp)
                }
            }
            Spacer(Modifier.height(10.dp))
            Box(
                Modifier
                    .fillMaxWidth()
                    .height(6.dp)
                    .clip(RoundedCornerShape(50))
                    .background(C.BlueSoft)
            ) {
                if (accounts.size > 0) {
                    Box(
                        Modifier
                            .fillMaxWidth((accounts.size.toFloat() / MAX_PER_SECTION).coerceIn(0.02f, 1f))
                            .fillMaxHeight()
                            .background(C.Blue)
                    )
                }
            }
            if (def.usesGoogleFlow) {
                Spacer(Modifier.height(10.dp))
                Row(
                    modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    LinkButton("Open Google Flow accounts →", onClick = { onNavigate("googleflow") })
                }
            }
        }

        if (def.warning != null) {
            Spacer(Modifier.height(12.dp))
            NoticeBox(text = def.warning)
        }

        // ----------------------------------------------------------- VPN/proxy
        if (def.vpnControls) {
            Spacer(Modifier.height(12.dp))
            VpnCard(
                def = def,
                proxy = store.state(def.id).proxy,
                vpnFile = store.state(def.id).vpnFile,
                onProxyChange = { v -> store.updateState(def.id) { it.copy(proxy = v) } },
                onGetFreeVpn = { showVpnHelp = true },
                onPickVpnFile = {
                    try {
                        vpnPicker.launch(arrayOf("*/*"))
                    } catch (_: Exception) {
                        toast("No file picker available on this phone")
                    }
                },
                onClearVpnFile = {
                    store.updateState(def.id) { it.copy(vpnFile = "") }
                    toast("VPN file removed")
                }
            )
        }

        // ---------------------------------------------------------------- steps
        if (def.steps.isNotEmpty()) {
            Spacer(Modifier.height(12.dp))
            AppCard(padding = 14.dp) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    ServiceBadge("📋", 0xFF0EA5E9, size = 32.dp, fontSize = 14)
                    Spacer(Modifier.width(9.dp))
                    Text("How to set up this section", color = C.Text, fontSize = 15.sp, fontWeight = FontWeight.Bold)
                }
                Spacer(Modifier.height(10.dp))
                def.steps.forEachIndexed { index, step ->
                    if (index > 0) Spacer(Modifier.height(10.dp))
                    Row {
                        Box(
                            modifier = Modifier
                                .width(24.dp)
                                .height(24.dp)
                                .clip(RoundedCornerShape(50))
                                .background(C.Blue)
                                .padding(top = 2.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text("${index + 1}", color = Color.White, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                        }
                        Spacer(Modifier.width(10.dp))
                        Column(Modifier.weight(1f)) {
                            Text(step.first, color = C.Text, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                            Spacer(Modifier.height(2.dp))
                            Text(step.second, color = C.Muted, fontSize = 12.sp, lineHeight = 17.sp)
                        }
                    }
                }
            }
        }

        // ------------------------------------------------------------ accounts
        Spacer(Modifier.height(16.dp))
        Row(verticalAlignment = Alignment.CenterVertically) {
            ServiceBadge(def.emoji, def.tint, size = 34.dp, fontSize = 15)
            Spacer(Modifier.width(9.dp))
            Text(if (def.usesGoogleFlow) "Google Flow accounts" else "Accounts", color = C.Text, fontSize = 16.sp, fontWeight = FontWeight.Bold)
            Spacer(Modifier.width(8.dp))
            Tag(accounts.size.toString(), C.BlueSoft, C.Blue)
        }

        if (def.topCheckAll || def.topAddMany || def.topAddBrowser) {
            Spacer(Modifier.height(10.dp))
            Row(
                modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                SmallButton(text = "Open sign-in ↗", onClick = { openSignIn() }, primary = false)
                if (def.topCheckAll) {
                    SmallButton(text = "✓ Check all", onClick = { doRun(false) }, primary = false)
                }
                if (def.topAddMany) {
                    SmallButton(text = "＋ Add many", onClick = {
                        if (accounts.size >= MAX_PER_SECTION) toast("Section full — $MAX_PER_SECTION accounts already added") else showAddMany = true
                    })
                }
                if (def.topAddBrowser) {
                    SmallButton(text = "＋ Add browser", onClick = {
                        if (accounts.size >= MAX_PER_SECTION) toast("Section full — $MAX_PER_SECTION accounts already added") else showAdd = true
                    })
                }
            }
        }

        if (accounts.size > 3) {
            Spacer(Modifier.height(10.dp))
            AppTextField(
                value = query,
                onValueChange = { query = it },
                label = "Search account, email or label",
                placeholder = "Type to filter your accounts"
            )
        }

        Spacer(Modifier.height(10.dp))

        if (accounts.isEmpty()) {
            EmptyState(
                emoji = def.emoji,
                title = if (def.usesGoogleFlow) "No Google Flow accounts" else "No ${def.navLabel} accounts",
                text = if (def.usesGoogleFlow) {
                    "Gemini runs in your Google Flow browsers, so the accounts are added once in Google Flow and work here too."
                } else {
                    "Add an account, then sign in once from this page. The app keeps only a checklist note — never your password or cookies."
                },
                buttonText = if (def.usesGoogleFlow) "＋ Add Google Flow account" else "＋ Add account",
                onButton = {
                    if (def.usesGoogleFlow) onNavigate("googleflow")
                    else if (accounts.size >= MAX_PER_SECTION) toast("Section full — $MAX_PER_SECTION accounts already added")
                    else showAdd = true
                },
                tint = def.tint
            )
        } else {
            if (filtered.isEmpty()) {
                AppCard(padding = 14.dp) {
                    Text(
                        "No account matches \"${query.trim()}\".",
                        color = C.Muted,
                        fontSize = 13.sp,
                        modifier = Modifier.fillMaxWidth(),
                        textAlign = TextAlign.Center
                    )
                }
            } else {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    filtered.forEach { a ->
                        AccountCard(
                            def = def,
                            a = a,
                            onOpenSignIn = { openSignIn() },
                            onToggleSignedIn = {
                                store.updateAccount(a.copy(signedIn = !a.signedIn))
                                toast(if (!a.signedIn) "'${a.label}' marked as signed in" else "'${a.label}' marked as not signed in")
                            },
                            onEdit = { editAccount = a },
                            onCredits = if (def.tracksCredits) {
                                { creditsAccount = a }
                            } else null,
                            onDelete = { deleteTarget = a }
                        )
                    }
                }
            }

            Spacer(Modifier.height(12.dp))
            if (def.usesGoogleFlow) {
                EmptyState(
                    emoji = "🎬",
                    title = "Add Google accounts in Google Flow",
                    text = "Gemini shares the Google Flow browser profiles. Any Google account signed in there works here.",
                    buttonText = "Open Google Flow accounts",
                    onButton = { onNavigate("googleflow") },
                    tint = def.tint
                )
            } else {
                SmallButton(
                    text = "＋ Add account",
                    onClick = {
                        if (accounts.size >= MAX_PER_SECTION) toast("Section full — $MAX_PER_SECTION accounts already added") else showAdd = true
                    },
                    modifier = Modifier.fillMaxWidth(),
                    height = 44.dp
                )
                if (def.id == "elevenlabs") {
                    Spacer(Modifier.height(8.dp))
                    SmallButton(
                        text = "＋ Add many at once",
                        onClick = {
                            if (accounts.size >= MAX_PER_SECTION) toast("Section full — $MAX_PER_SECTION accounts already added") else showAddMany = true
                        },
                        modifier = Modifier.fillMaxWidth(),
                        primary = false
                    )
                }
            }
            Spacer(Modifier.height(10.dp))
            Text(
                "Tip: sign-in always opens the service's own page in your browser. When you're done there, come back and tap \"Mark as signed in\".",
                color = C.Muted2,
                fontSize = 11.sp,
                lineHeight = 15.sp
            )
        }
    }

    // ------------------------------------------------------------- dialogs
    if (showAdd && !def.usesGoogleFlow) {
        AddAccountDialog(
            def = def,
            initial = null,
            nextId = store.nextId(),
            existingCount = accounts.size,
            onDismiss = { showAdd = false },
            onSave = { acc, openAfter ->
                showAdd = false
                store.addAccount(acc)
                toast("Added \"${acc.label}\" to ${def.navLabel}")
                if (openAfter) {
                    openUrl(ctx, urlValue.ifBlank { def.defaultUrl }) { toast(it) }
                }
            }
        )
    }

    editAccount?.let { acc ->
        AddAccountDialog(
            def = def,
            initial = acc,
            nextId = acc.id,
            existingCount = accounts.size,
            onDismiss = { editAccount = null },
            onSave = { updated, _ ->
                editAccount = null
                store.updateAccount(updated)
                toast("Saved \"${updated.label}\"")
            }
        )
    }

    if (showAddMany) {
        AddManyDialog(
            def = def,
            existingCount = accounts.size,
            startId = store.nextId(),
            onDismiss = { showAddMany = false },
            onAdd = { list ->
                showAddMany = false
                store.addAccounts(list)
                toast("Added ${list.size} account${if (list.size == 1) "" else "s"} to ${def.navLabel}")
            }
        )
    }

    creditsAccount?.let { acc ->
        CreditsDialog(
            account = acc,
            onDismiss = { creditsAccount = null },
            onSave = { credits, used ->
                creditsAccount = null
                store.updateAccount(acc.copy(credits = credits, usedCycle = used, lastChecked = System.currentTimeMillis()))
                store.log("Updated credits for \"${acc.label}\"")
                toast(if (credits == null) "Credit data cleared for \"${acc.label}\"" else "Credits saved for \"${acc.label}\"")
            }
        )
    }

    deleteTarget?.let { acc ->
        AlertDialog(
            onDismissRequest = { deleteTarget = null },
            containerColor = Color.White,
            shape = RoundedCornerShape(20.dp),
            title = { Text("Remove account?", fontWeight = FontWeight.Bold, color = C.Text, fontSize = 18.sp) },
            text = {
                Text(
                    "Remove \"${acc.label}\" from ${def.navLabel}? Its saved note and credit data in this app will be deleted. This does not delete your real account with the service.",
                    color = C.Muted,
                    fontSize = 13.sp,
                    lineHeight = 19.sp
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        val label = acc.label
                        deleteTarget = null
                        store.deleteAccount(acc.id)
                        toast("Removed \"$label\"")
                    },
                    shape = RoundedCornerShape(10.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = C.Red, contentColor = Color.White)
                ) { Text("Remove", fontSize = 13.sp, fontWeight = FontWeight.SemiBold) }
            },
            dismissButton = {
                TextButton(onClick = { deleteTarget = null }) { Text("Cancel", color = C.Muted) }
            }
        )
    }

    if (showVpnHelp) {
        AlertDialog(
            onDismissRequest = { showVpnHelp = false },
            containerColor = Color.White,
            shape = RoundedCornerShape(20.dp),
            title = { Text("Get a free USA VPN", fontWeight = FontWeight.Bold, color = C.Text, fontSize = 18.sp) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        "1. Install any free VPN app from the Play Store that offers United States locations.\n\n2. Connect it to a US server before you sign in or run ${def.navLabel}.\n\n3. If ${def.navLabel} needs a separate connection for each account, type a proxy address above or import your VPN file into your VPN app.",
                        color = C.Muted,
                        fontSize = 13.sp,
                        lineHeight = 19.sp
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        showVpnHelp = false
                        openVpnSettings(ctx) { toast(it) }
                    },
                    shape = RoundedCornerShape(10.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = C.Blue, contentColor = Color.White)
                ) { Text("Open VPN settings", fontSize = 13.sp) }
            },
            dismissButton = {
                TextButton(onClick = { showVpnHelp = false }) { Text("Close", color = C.Muted) }
            }
        )
    }
}

// ------------------------------------------------------------------ VPN card

@Composable
private fun VpnCard(
    def: ServiceDef,
    proxy: String,
    vpnFile: String,
    onProxyChange: (String) -> Unit,
    onGetFreeVpn: () -> Unit,
    onPickVpnFile: () -> Unit,
    onClearVpnFile: () -> Unit
) {
    AppCard(padding = 14.dp) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            ServiceBadge("🌐", 0xFF0EA5E9, size = 34.dp, fontSize = 15)
            Spacer(Modifier.width(9.dp))
            Column(Modifier.weight(1f)) {
                Text("VPN / proxy", color = C.Text, fontSize = 15.sp, fontWeight = FontWeight.Bold)
                Text(
                    if (proxy.isBlank() && vpnFile.isBlank()) {
                        "${def.navLabel} uses this phone's own internet. Add a VPN or proxy so each account opens with its own connection."
                    } else {
                        "A connection is saved for ${def.navLabel}."
                    },
                    color = C.Muted,
                    fontSize = 12.sp,
                    lineHeight = 17.sp
                )
            }
        }
        Spacer(Modifier.height(8.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
            Tag(if (proxy.isNotBlank()) "Use a proxy" else "VPN off", if (proxy.isNotBlank() || vpnFile.isNotBlank()) C.GreenSoft else C.OrangeSoft, if (proxy.isNotBlank() || vpnFile.isNotBlank()) C.Green else C.Orange)
            if (vpnFile.isNotBlank()) Tag("VPN file saved", C.BlueSoft, C.Blue)
        }
        Spacer(Modifier.height(10.dp))
        AppTextField(
            value = proxy,
            onValueChange = onProxyChange,
            label = "Use a proxy",
            placeholder = "host:port or user:pass@host:port",
            helper = "Optional. Saved for this section only; leave empty to use the phone's normal internet."
        )
        if (vpnFile.isNotBlank()) {
            Spacer(Modifier.height(6.dp))
            Row(
                modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("VPN file: $vpnFile", color = C.Text, fontSize = 12.sp, fontWeight = FontWeight.Medium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                LinkButton("Remove", onClick = onClearVpnFile, color = C.Red)
            }
        }
        Spacer(Modifier.height(8.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            SmallButton(text = "Get a free USA VPN", onClick = onGetFreeVpn, modifier = Modifier.weight(1f), primary = false)
            SmallButton(text = "I have a VPN file", onClick = onPickVpnFile, modifier = Modifier.weight(1f), primary = false)
        }
        Spacer(Modifier.height(6.dp))
        Text(
            "Picked a VPN file? Import it into your VPN app to connect. The file name is saved here as a reminder.",
            color = C.Muted2,
            fontSize = 11.sp,
            lineHeight = 15.sp
        )
    }
}

// -------------------------------------------------------------- account card

@Composable
private fun AccountCard(
    def: ServiceDef,
    a: AiAccount,
    onOpenSignIn: () -> Unit,
    onToggleSignedIn: () -> Unit,
    onEdit: () -> Unit,
    onCredits: (() -> Unit)?,
    onDelete: () -> Unit
) {
    var menu by remember { mutableStateOf(false) }
    AppCard(padding = 12.dp) {
        Row(verticalAlignment = Alignment.Top) {
            ServiceBadge(def.emoji, def.tint, size = 40.dp, fontSize = 18)
            Spacer(Modifier.width(10.dp))
            Column(Modifier.weight(1f)) {
                Text(a.label, color = C.Text, fontSize = 14.sp, fontWeight = FontWeight.Bold, maxLines = 2, overflow = TextOverflow.Ellipsis)
                if (a.email.isNotBlank()) {
                    Spacer(Modifier.height(1.dp))
                    Text(a.email, color = C.Muted, fontSize = 12.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
                if (a.loginMethod.isNotBlank()) {
                    Spacer(Modifier.height(1.dp))
                    Text("Signs in with ${a.loginMethod}", color = C.Muted2, fontSize = 11.sp, maxLines = 1)
                }
                Spacer(Modifier.height(6.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                    if (a.plan.isNotBlank()) Tag(a.plan, C.BlueSoft, C.Blue)
                    Tag(
                        if (a.signedIn) "Signed in" else "Not signed in",
                        if (a.signedIn) C.GreenSoft else C.OrangeSoft,
                        if (a.signedIn) C.Green else C.Orange
                    )
                }
                if (a.notes.isNotBlank()) {
                    Spacer(Modifier.height(6.dp))
                    Text(a.notes, color = C.Muted, fontSize = 11.sp, lineHeight = 15.sp)
                }
                Spacer(Modifier.height(6.dp))
                Text(
                    "Added ${fmtDate(a.addedAt)} · Checked ${timeAgo(a.lastChecked)}",
                    color = C.Muted2,
                    fontSize = 10.sp,
                    maxLines = 1
                )
            }
            if (def.tracksCredits) {
                Spacer(Modifier.width(6.dp))
                Column(horizontalAlignment = Alignment.End) {
                    Text((a.credits ?: 0).toString(), color = C.Blue, fontSize = 20.sp, fontWeight = FontWeight.ExtraBold)
                    Text(if (a.credits == null) "no data" else "credits", color = C.Muted2, fontSize = 10.sp)
                }
            }
            Box {
                Text(
                    "⋮",
                    fontSize = 22.sp,
                    color = C.Muted,
                    modifier = Modifier
                        .clip(RoundedCornerShape(8.dp))
                        .clickable { menu = true }
                        .padding(horizontal = 8.dp, vertical = 0.dp)
                )
                DropdownMenu(expanded = menu, onDismissRequest = { menu = false }) {
                    DropdownMenuItem(
                        text = { Text("Open sign-in page", fontSize = 13.sp) },
                        onClick = { menu = false; onOpenSignIn() }
                    )
                    DropdownMenuItem(
                        text = { Text(if (a.signedIn) "Mark as not signed in" else "Mark as signed in", fontSize = 13.sp) },
                        onClick = { menu = false; onToggleSignedIn() }
                    )
                    if (onCredits != null) {
                        DropdownMenuItem(
                            text = { Text("Set credits…", fontSize = 13.sp) },
                            onClick = { menu = false; onCredits() }
                        )
                    }
                    DropdownMenuItem(
                        text = { Text("Edit account", fontSize = 13.sp) },
                        onClick = { menu = false; onEdit() }
                    )
                    DropdownMenuItem(
                        text = { Text("Delete account", fontSize = 13.sp, color = C.Red) },
                        onClick = { menu = false; onDelete() }
                    )
                }
            }
        }
        Spacer(Modifier.height(8.dp))
        Row(
            modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            LinkButton("Open sign-in ↗", onClick = onOpenSignIn)
            LinkButton(
                text = if (a.signedIn) "✓ Signed in — undo" else "Mark as signed in",
                onClick = onToggleSignedIn,
                color = if (a.signedIn) C.Green else C.Blue
            )
            if (onCredits != null) {
                LinkButton(if (a.credits == null) "Set credits" else "Edit credits", onClick = onCredits)
            }
            LinkButton("Edit", onClick = onEdit)
            LinkButton("Delete", onClick = onDelete, color = C.Red)
        }
    }
}

// ----------------------------------------------------------- add/edit dialog

@Composable
fun AddAccountDialog(
    def: ServiceDef,
    initial: AiAccount?,
    nextId: Int,
    existingCount: Int,
    onDismiss: () -> Unit,
    onSave: (AiAccount, Boolean) -> Unit
) {
    val isEdit = initial != null
    var label by remember { mutableStateOf(initial?.label ?: "") }
    var email by remember { mutableStateOf(initial?.email ?: "") }
    var plan by remember { mutableStateOf(initial?.plan?.ifBlank { def.defaultPlan } ?: def.defaultPlan) }
    var loginMethod by remember { mutableStateOf(initial?.loginMethod ?: def.loginMethods.firstOrNull() ?: "") }
    var notes by remember { mutableStateOf(initial?.notes ?: "") }
    var signedIn by remember { mutableStateOf(initial?.signedIn ?: false) }
    var openAfter by remember { mutableStateOf(!isEdit) }
    var error by remember { mutableStateOf<String?>(null) }
    val limitReached = !isEdit && existingCount >= MAX_PER_SECTION

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = Color.White,
        shape = RoundedCornerShape(20.dp),
        title = {
            Text(
                if (isEdit) "Edit ${def.navLabel} account" else "Add ${def.navLabel} account",
                fontWeight = FontWeight.Bold,
                color = C.Text,
                fontSize = 17.sp
            )
        },
        text = {
            Column(
                modifier = Modifier.fillMaxWidth().verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                if (limitReached) {
                    NoticeBox("This section is full — $MAX_PER_SECTION of $MAX_PER_SECTION accounts. Remove one to add another.")
                }
                Text(
                    "Store a name and a note so you can recognise this account. Sign-in happens later on the service's own page.",
                    color = C.Muted,
                    fontSize = 12.sp,
                    lineHeight = 17.sp
                )
                AppTextField(
                    value = label,
                    onValueChange = { label = it; if (error != null) error = null },
                    label = "Account name *",
                    placeholder = "e.g. ${def.navLabel} 1"
                )
                AppTextField(
                    value = email,
                    onValueChange = { email = it },
                    label = if (def.id == "fbinsta" || def.id == "metaai") "Email or phone (optional)" else "Email or username (optional)",
                    placeholder = "name@example.com"
                )
                SelectField(label = "Plan", value = plan, options = def.plans, onSelect = { plan = it })
                if (def.loginMethods.isNotEmpty()) {
                    SelectField(
                        label = "Signs in with",
                        value = loginMethod.ifBlank { def.loginMethods.first() },
                        options = def.loginMethods,
                        onSelect = { loginMethod = it }
                    )
                }
                AppTextField(
                    value = notes,
                    onValueChange = { notes = it },
                    label = "Notes (optional)",
                    placeholder = "Anything you want to remember about this account",
                    singleLine = false,
                    minLines = 2
                )
                ToggleRow(
                    title = if (signedIn) "Signed in on this device" else "Already signed in?",
                    subtitle = "Turn on once you have signed in to this account in your browser. The app stores only yes/no — never your password or cookies.",
                    checked = signedIn,
                    onChange = { signedIn = it }
                )
                if (!isEdit) {
                    ToggleRow(
                        title = "Open sign-in page after saving",
                        subtitle = "Opens ${def.urlLabel.ifBlank { def.defaultUrl }} in your browser so you can sign in straight away.",
                        checked = openAfter && !limitReached,
                        onChange = { openAfter = it }
                    )
                }
                error?.let {
                    Text(it, color = C.Red, fontSize = 12.sp, fontWeight = FontWeight.Medium)
                }
                Text(
                    "Never type your AI service password into this app. It opens the official page for sign-in and keeps nothing but this checklist.",
                    color = C.Muted2,
                    fontSize = 11.sp,
                    lineHeight = 15.sp
                )
            }
        },
        confirmButton = {
            Button(
                enabled = !limitReached,
                onClick = {
                    if (label.isBlank()) {
                        error = "Give this account a name first"
                    } else {
                        val acc = AiAccount(
                            id = initial?.id ?: nextId,
                            serviceId = def.id,
                            label = label.trim(),
                            email = email.trim(),
                            plan = plan.trim(),
                            loginMethod = if (def.loginMethods.isEmpty()) "" else loginMethod.trim(),
                            notes = notes.trim(),
                            signedIn = signedIn,
                            credits = initial?.credits,
                            usedCycle = initial?.usedCycle ?: 0,
                            addedAt = initial?.addedAt ?: System.currentTimeMillis(),
                            lastChecked = initial?.lastChecked ?: 0L
                        )
                        onSave(acc, openAfter && !isEdit)
                    }
                },
                shape = RoundedCornerShape(10.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = C.Blue,
                    contentColor = Color.White,
                    disabledContainerColor = C.Muted2,
                    disabledContentColor = Color.White
                )
            ) {
                Text(if (isEdit) "Save changes" else "Add account", fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel", color = C.Muted) }
        }
    )
}

// ----------------------------------------------------------- add many dialog

@Composable
fun AddManyDialog(
    def: ServiceDef,
    existingCount: Int,
    startId: Int,
    onDismiss: () -> Unit,
    onAdd: (List<AiAccount>) -> Unit
) {
    var text by remember { mutableStateOf("") }
    val remaining = (MAX_PER_SECTION - existingCount).coerceAtLeast(0)
    val lines = text.lines().map { it.trim() }.filter { it.isNotEmpty() }.distinct()
    val willAdd = lines.take(remaining)
    val excess = (lines.size - willAdd.size).coerceAtLeast(0)

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = Color.White,
        shape = RoundedCornerShape(20.dp),
        title = {
            Text("Add many ${def.navLabel} accounts", fontWeight = FontWeight.Bold, color = C.Text, fontSize = 17.sp)
        },
        text = {
            Column(
                modifier = Modifier.fillMaxWidth().verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    "Paste one account per line. Each line becomes its own browser account, and email addresses are detected automatically. You sign in to each one from the list after adding.",
                    color = C.Muted,
                    fontSize = 12.sp,
                    lineHeight = 17.sp
                )
                AppTextField(
                    value = text,
                    onValueChange = { text = it },
                    label = "Accounts (one per line)",
                    placeholder = "one@example.com\ntwo@example.com",
                    singleLine = false,
                    minLines = 5
                )
                if (remaining == 0) {
                    NoticeBox("This section is full — $MAX_PER_SECTION of $MAX_PER_SECTION accounts.")
                } else if (willAdd.isNotEmpty()) {
                    NoticeBox(
                        text = "Ready to add ${willAdd.size} account${if (willAdd.size == 1) "" else "s"}." +
                            if (excess > 0) " $excess line(s) go over the $MAX_PER_SECTION limit and will be skipped." else "",
                        info = true
                    )
                }
                Text(
                    "Only names and emails you paste are stored. Never paste passwords, cookies or session tokens here.",
                    color = C.Muted2,
                    fontSize = 11.sp,
                    lineHeight = 15.sp
                )
            }
        },
        confirmButton = {
            Button(
                enabled = willAdd.isNotEmpty(),
                onClick = {
                    val now = System.currentTimeMillis()
                    val used = HashSet<String>()
                    val list = willAdd.mapIndexed { i, line ->
                        val isEmail = line.contains("@") && !line.contains(" ") && line.indexOf("@") > 0
                        val base = if (isEmail) line.substringBefore("@") else line
                        var candidate = base
                        var k = 2
                        while (!used.add(candidate)) {
                            candidate = "$base (${k})"
                            k++
                        }
                        AiAccount(
                            id = startId + i,
                            serviceId = def.id,
                            label = candidate,
                            email = if (isEmail) line else "",
                            plan = def.defaultPlan,
                            addedAt = now
                        )
                    }
                    onAdd(list)
                },
                shape = RoundedCornerShape(10.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = C.Blue,
                    contentColor = Color.White,
                    disabledContainerColor = C.Muted2,
                    disabledContentColor = Color.White
                )
            ) {
                Text(
                    "Add ${willAdd.size} account${if (willAdd.size == 1) "" else "s"}",
                    fontSize = 13.sp,
                    fontWeight = FontWeight.SemiBold
                )
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel", color = C.Muted) }
        }
    )
}

// ------------------------------------------------------------- credits dialog

@Composable
fun CreditsDialog(
    account: AiAccount,
    onDismiss: () -> Unit,
    onSave: (Int?, Int) -> Unit
) {
    var creditsText by remember { mutableStateOf(account.credits?.toString() ?: "") }
    var usedText by remember { mutableStateOf(account.usedCycle.toString()) }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = Color.White,
        shape = RoundedCornerShape(20.dp),
        title = {
            Text("Flow credits · ${account.label}", fontWeight = FontWeight.Bold, color = C.Text, fontSize = 17.sp, maxLines = 2, overflow = TextOverflow.Ellipsis)
        },
        text = {
            Column(
                modifier = Modifier.fillMaxWidth().verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    "Type the credits showing in this Google Flow account so the Dashboard can add them up. Leave \"Credits left\" empty to clear old credit data.",
                    color = C.Muted,
                    fontSize = 12.sp,
                    lineHeight = 17.sp
                )
                AppTextField(
                    value = creditsText,
                    onValueChange = { v -> creditsText = v.filter { it.isDigit() }.take(7) },
                    label = "Credits left",
                    placeholder = "e.g. 125"
                )
                AppTextField(
                    value = usedText,
                    onValueChange = { v -> usedText = v.filter { it.isDigit() }.take(7) },
                    label = "Used this cycle (optional)",
                    placeholder = "0"
                )
            }
        },
        confirmButton = {
            Button(
                onClick = { onSave(creditsText.toIntOrNull(), usedText.toIntOrNull() ?: 0) },
                shape = RoundedCornerShape(10.dp),
                colors = ButtonDefaults.buttonColors(containerColor = C.Blue, contentColor = Color.White)
            ) {
                Text("Save credits", fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel", color = C.Muted) }
        }
    )
}
