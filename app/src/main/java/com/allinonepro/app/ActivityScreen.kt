package com.allinonepro.app

import androidx.compose.foundation.background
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

@Composable
fun ActivityScreen(store: AppStore, toast: (String) -> Unit) {
    var confirmClear by remember { mutableStateOf(false) }
    val logs = store.logs

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp)
            .padding(top = 8.dp, bottom = 28.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            ServiceBadge("📈", 0xFF2563EB, size = 48.dp, fontSize = 22)
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Text("Activity", color = C.Text, fontSize = 24.sp, fontWeight = FontWeight.ExtraBold)
                Spacer(Modifier.height(2.dp))
                Text("Everything this app has done on this phone", color = C.Muted, fontSize = 12.sp)
            }
            Tag("${logs.size} entr${if (logs.size == 1) "y" else "ies"}", C.BlueSoft, C.Blue)
        }
        Spacer(Modifier.height(14.dp))

        if (logs.isEmpty()) {
            EmptyState(
                emoji = "📈",
                title = "No activity yet",
                text = "Add an account, run a check, or save connector settings and it will show up here with the time it happened."
            )
        } else {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                logs.forEach { entry ->
                    AppCard(padding = 12.dp) {
                        Row(verticalAlignment = Alignment.Top) {
                            Box(
                                Modifier
                                    .padding(top = 5.dp)
                                    .size(8.dp)
                                    .clip(CircleShape)
                                    .background(C.Blue)
                            )
                            Spacer(Modifier.width(10.dp))
                            Column(Modifier.weight(1f)) {
                                Text(entry.text, color = C.Text, fontSize = 13.sp, fontWeight = FontWeight.Medium, lineHeight = 18.sp)
                                Spacer(Modifier.height(3.dp))
                                Text(fmtDateTime(entry.time), color = C.Muted2, fontSize = 11.sp)
                            }
                        }
                    }
                }
            }
            Spacer(Modifier.height(12.dp))
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.Center) {
                SmallButton(
                    text = "Clear activity",
                    onClick = { confirmClear = true },
                    primary = false
                )
            }
        }
    }

    if (confirmClear) {
        AlertDialog(
            onDismissRequest = { confirmClear = false },
            containerColor = Color.White,
            shape = RoundedCornerShape(20.dp),
            title = { Text("Clear activity?", fontWeight = FontWeight.Bold, color = C.Text, fontSize = 18.sp) },
            text = {
                Text(
                    "This removes the ${logs.size} activity entr${if (logs.size == 1) "y" else "ies"} from this phone. Your accounts and settings stay as they are.",
                    color = C.Muted,
                    fontSize = 13.sp,
                    lineHeight = 19.sp
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        confirmClear = false
                        store.clearLogs()
                        toast("Activity cleared")
                    },
                    shape = RoundedCornerShape(10.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = C.Red, contentColor = Color.White)
                ) { Text("Clear", fontSize = 13.sp, fontWeight = FontWeight.SemiBold) }
            },
            dismissButton = {
                TextButton(onClick = { confirmClear = false }) { Text("Cancel", color = C.Muted) }
            }
        )
    }
}
