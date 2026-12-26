package com.allinonepro.app

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import java.util.Calendar

@Composable
fun DashboardScreen(
    store: AppStore,
    onOpenService: (String) -> Unit,
    toast: (String) -> Unit
) {
    val flow = store.accountsFor("googleflow")
    val withCredits = flow.filter { it.credits != null }
    val creditsLeft = withCredits.sumOf { it.credits ?: 0 }
    val usedCycle = flow.sumOf { it.usedCycle }
    val hour = remember { Calendar.getInstance().get(Calendar.HOUR_OF_DAY) }
    val greet = when {
        hour < 12 -> "Good morning"
        hour < 17 -> "Good afternoon"
        else -> "Good evening"
    }

    fun refresh() {
        val n = store.refreshCredits()
        if (n > 0) {
            toast("Credits refreshed — $n account(s)")
        } else {
            toast("No credit data yet — add credits in your Google Flow accounts")
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp)
            .padding(top = 6.dp, bottom = 28.dp)
    ) {
        Text(greet, color = C.Blue, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
        Spacer(Modifier.height(2.dp))
        Text("Dashboard", color = C.Text, fontSize = 28.sp, fontWeight = FontWeight.ExtraBold)
        Spacer(Modifier.height(2.dp))
        Text("Google Flow credits across all your accounts", color = C.Muted, fontSize = 13.sp)
        Spacer(Modifier.height(14.dp))

        NoticeBox(
            text = "Accounts are stored on this phone. Add an account in any service, then sign in to it once from that service page.",
            info = true
        )
        Spacer(Modifier.height(12.dp))

        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            StatCard(
                label = "Credits left",
                value = creditsLeft.toString(),
                sub = "across ${withCredits.size} checked account${if (withCredits.size == 1) "" else "s"}",
                emoji = "💳",
                modifier = Modifier.weight(1f),
                highlight = true
            )
            StatCard(
                label = "Used this cycle",
                value = usedCycle.toString(),
                sub = "shows after two checks",
                emoji = "⚡",
                modifier = Modifier.weight(1f)
            )
        }
        Spacer(Modifier.height(18.dp))

        Row(verticalAlignment = Alignment.CenterVertically) {
            ServiceBadge("💳", 0xFF2563EB, size = 34.dp, fontSize = 15)
            Spacer(Modifier.width(8.dp))
            Text("Credits by account", color = C.Text, fontSize = 16.sp, fontWeight = FontWeight.Bold)
        }
        Spacer(Modifier.height(10.dp))

        if (withCredits.isEmpty()) {
            EmptyState(
                emoji = "📊",
                title = "No credit data yet",
                text = "Check your signed-in accounts to see their Flow credits here.",
                buttonText = "Refresh credits",
                onButton = { refresh() }
            )
            Spacer(Modifier.height(4.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.Center,
                verticalAlignment = Alignment.CenterVertically
            ) {
                LinkButton("＋ Add or edit Google Flow accounts") { onOpenService("googleflow") }
            }
        } else {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                withCredits.forEach { a ->
                    AppCard(padding = 12.dp) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            ServiceBadge("🎬", 0xFF2563EB, size = 38.dp, fontSize = 17)
                            Spacer(Modifier.width(10.dp))
                            Column(Modifier.weight(1f)) {
                                Text(a.label, color = C.Text, fontSize = 14.sp, fontWeight = FontWeight.SemiBold, maxLines = 1)
                                if (a.email.isNotBlank()) {
                                    Text(a.email, color = C.Muted, fontSize = 11.sp, maxLines = 1)
                                }
                                Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                                    if (a.plan.isNotBlank()) Tag(a.plan, C.BlueSoft, C.Blue)
                                    Tag(if (a.signedIn) "Signed in" else "Not signed in", if (a.signedIn) C.GreenSoft else C.OrangeSoft, if (a.signedIn) C.Green else C.Orange)
                                }
                            }
                            Spacer(Modifier.width(8.dp))
                            Column(horizontalAlignment = Alignment.End) {
                                Text((a.credits ?: 0).toString(), color = C.Blue, fontSize = 20.sp, fontWeight = FontWeight.ExtraBold)
                                Text("used ${a.usedCycle}", color = C.Muted2, fontSize = 10.sp)
                            }
                        }
                    }
                }
            }
            Spacer(Modifier.height(12.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                SmallButton("⟳ Refresh credits", onClick = { refresh() }, primary = true)
                LinkButton("Manage accounts") { onOpenService("googleflow") }
            }
        }
    }
}
