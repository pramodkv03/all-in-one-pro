package com.allinonepro.app

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowDropDown
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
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
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

@Composable
fun AppCard(
    modifier: Modifier = Modifier,
    padding: Dp = 16.dp,
    container: Color = C.Card,
    borderColor: Color = C.Border,
    content: @Composable ColumnScope.() -> Unit
) {
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp),
        color = container,
        border = BorderStroke(1.dp, borderColor),
        shadowElevation = 1.dp
    ) {
        Column(Modifier.padding(padding), content = content)
    }
}

@Composable
fun SmallButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    primary: Boolean = true,
    enabled: Boolean = true,
    height: Dp = 38.dp,
    onDark: Boolean = false
) {
    if (primary) {
        Button(
            onClick = onClick,
            enabled = enabled,
            modifier = modifier.height(height),
            shape = RoundedCornerShape(10.dp),
            contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 14.dp, vertical = 0.dp),
            colors = ButtonDefaults.buttonColors(containerColor = C.Blue, contentColor = Color.White, disabledContainerColor = C.Muted2, disabledContentColor = Color.White)
        ) {
            Text(text, fontSize = 12.sp, fontWeight = FontWeight.SemiBold, maxLines = 1)
        }
    } else {
        OutlinedButton(
            onClick = onClick,
            enabled = enabled,
            modifier = modifier.height(height),
            shape = RoundedCornerShape(10.dp),
            contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 12.dp, vertical = 0.dp),
            border = BorderStroke(1.dp, if (onDark) Color(0x55FFFFFF) else C.Border),
            colors = ButtonDefaults.outlinedButtonColors(
                containerColor = if (onDark) Color(0x1AFFFFFF) else Color.Transparent,
                contentColor = if (onDark) Color.White else C.Text
            )
        ) {
            Text(text, fontSize = 12.sp, fontWeight = FontWeight.Medium, maxLines = 1)
        }
    }
}

@Composable
fun LinkButton(text: String, color: Color = C.Blue, onClick: () -> Unit) {
    Text(
        text,
        color = color,
        fontSize = 12.sp,
        fontWeight = FontWeight.SemiBold,
        modifier = Modifier
            .clip(RoundedCornerShape(8.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 6.dp, vertical = 6.dp)
    )
}

@Composable
fun ServiceBadge(emoji: String, tint: Long, size: Dp = 44.dp, fontSize: Int = 20) {
    Box(
        modifier = Modifier
            .size(size)
            .clip(RoundedCornerShape(size / 3.2f))
            .background(Color(tint).copy(alpha = 0.14f)),
        contentAlignment = Alignment.Center
    ) {
        Text(emoji, fontSize = fontSize.sp)
    }
}

@Composable
fun Chip(text: String, selected: Boolean, onClick: () -> Unit) {
    Surface(
        shape = RoundedCornerShape(10.dp),
        color = if (selected) C.Blue else Color.White,
        border = BorderStroke(1.dp, if (selected) C.Blue else C.Border),
        modifier = Modifier
            .clip(RoundedCornerShape(10.dp))
            .clickable(onClick = onClick)
    ) {
        Text(
            text,
            color = if (selected) Color.White else C.Text,
            fontSize = 12.sp,
            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
            modifier = Modifier.padding(horizontal = 13.dp, vertical = 7.dp)
        )
    }
}

@Composable
fun Tag(text: String, bg: Color, fg: Color) {
    Surface(shape = RoundedCornerShape(50), color = bg) {
        Text(
            text,
            color = fg,
            fontSize = 10.sp,
            fontWeight = FontWeight.SemiBold,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
            maxLines = 1
        )
    }
}

@Composable
fun NoticeBox(text: String, modifier: Modifier = Modifier, info: Boolean = false) {
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(14.dp),
        color = if (info) C.BlueSoft else C.OrangeSoft,
        border = BorderStroke(1.dp, if (info) Color(0xFFBFDBFE) else C.OrangeBorder)
    ) {
        Row(Modifier.padding(horizontal = 12.dp, vertical = 11.dp)) {
            Text(if (info) "ℹ" else "⚠", fontSize = 14.sp, color = if (info) C.Blue else C.Orange)
            Spacer(Modifier.width(8.dp))
            Text(
                text,
                fontSize = 12.sp,
                lineHeight = 17.sp,
                color = if (info) Color(0xFF1E3A8A) else C.OrangeText
            )
        }
    }
}

@Composable
fun StatCard(
    label: String,
    value: String,
    sub: String,
    emoji: String,
    modifier: Modifier = Modifier,
    highlight: Boolean = false
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(18.dp),
        color = if (highlight) C.Blue else C.Card,
        border = if (highlight) null else BorderStroke(1.dp, C.Border),
        shadowElevation = if (highlight) 3.dp else 1.dp
    ) {
        Column(Modifier.padding(14.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(emoji, fontSize = 13.sp)
                Spacer(Modifier.width(6.dp))
                Text(
                    label,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Medium,
                    color = if (highlight) Color(0xFFDBEAFE) else C.Muted
                )
            }
            Spacer(Modifier.height(8.dp))
            Text(
                value,
                fontSize = 26.sp,
                fontWeight = FontWeight.ExtraBold,
                color = if (highlight) Color.White else C.Text
            )
            Spacer(Modifier.height(2.dp))
            Text(
                sub,
                fontSize = 10.sp,
                color = if (highlight) Color(0xFFBFDBFE) else C.Muted2
            )
        }
    }
}

@Composable
fun ToggleRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    onChange: (Boolean) -> Unit
) {
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Column(Modifier.weight(1f)) {
            Text(title, fontSize = 13.sp, fontWeight = FontWeight.SemiBold, color = C.Text)
            Spacer(Modifier.height(2.dp))
            Text(subtitle, fontSize = 11.sp, color = C.Muted, lineHeight = 15.sp)
        }
        Spacer(Modifier.width(10.dp))
        Switch(checked = checked, onCheckedChange = onChange)
    }
}

@Composable
fun SelectField(
    label: String,
    value: String,
    options: List<String>,
    onSelect: (String) -> Unit,
    placeholder: String = "Select"
) {
    var expanded by remember { mutableStateOf(false) }
    Column {
        Text(label, fontSize = 11.sp, color = C.Muted, fontWeight = FontWeight.Medium)
        Spacer(Modifier.height(4.dp))
        Box(Modifier.fillMaxWidth()) {
            OutlinedButton(
                onClick = { expanded = true },
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(12.dp),
                border = BorderStroke(1.dp, C.Border),
                colors = ButtonDefaults.outlinedButtonColors(containerColor = C.Field, contentColor = C.Text),
                contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 12.dp, vertical = 0.dp)
            ) {
                Text(
                    value.ifBlank { placeholder },
                    modifier = Modifier.weight(1f),
                    fontSize = 13.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Icon(Icons.Default.ArrowDropDown, null, tint = C.Muted)
            }
            DropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
                options.forEach { opt ->
                    DropdownMenuItem(
                        text = { Text(opt, fontSize = 13.sp) },
                        onClick = {
                            onSelect(opt)
                            expanded = false
                        }
                    )
                }
            }
        }
    }
}

@Composable
fun AppTextField(
    value: String,
    onValueChange: (String) -> Unit,
    label: String,
    modifier: Modifier = Modifier,
    placeholder: String = "",
    singleLine: Boolean = true,
    minLines: Int = 1,
    helper: String? = null,
    isPassword: Boolean = false
) {
    Column(modifier = modifier) {
        OutlinedTextField(
            value = value,
            onValueChange = onValueChange,
            modifier = Modifier.fillMaxWidth(),
            placeholder = { if (placeholder.isNotBlank()) Text(placeholder, fontSize = 13.sp, color = C.Muted2) },
            label = { Text(label, fontSize = 12.sp) },
            singleLine = singleLine,
            minLines = minLines,
            visualTransformation = if (isPassword) androidx.compose.ui.text.input.PasswordVisualTransformation() else androidx.compose.ui.text.input.VisualTransformation.None,
            textStyle = androidx.compose.ui.text.TextStyle(fontSize = 14.sp, color = C.Text),
            shape = RoundedCornerShape(12.dp),
            colors = OutlinedTextFieldDefaults.colors(
                focusedBorderColor = C.Blue,
                unfocusedBorderColor = C.Border,
                focusedContainerColor = C.Field,
                unfocusedContainerColor = C.Field,
                cursorColor = C.Blue
            )
        )
        if (helper != null) {
            Spacer(Modifier.height(4.dp))
            Text(helper, fontSize = 11.sp, color = C.Muted, lineHeight = 15.sp)
        }
    }
}

@Composable
fun EmptyState(
    emoji: String,
    title: String,
    text: String,
    buttonText: String? = null,
    onButton: (() -> Unit)? = null,
    tint: Long = 0xFF2563EB
) {
    AppCard {
        Column(
            modifier = Modifier.fillMaxWidth().padding(vertical = 10.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Box(
                modifier = Modifier
                    .size(52.dp)
                    .clip(CircleShape)
                    .background(C.BlueSoft),
                contentAlignment = Alignment.Center
            ) {
                Text(emoji, fontSize = 22.sp)
            }
            Spacer(Modifier.height(12.dp))
            Text(title, fontSize = 15.sp, fontWeight = FontWeight.Bold, color = C.Text)
            Spacer(Modifier.height(4.dp))
            Text(
                text,
                fontSize = 12.sp,
                color = C.Muted,
                lineHeight = 17.sp,
                modifier = Modifier.padding(horizontal = 16.dp),
                textAlign = androidx.compose.ui.text.style.TextAlign.Center
            )
            if (buttonText != null && onButton != null) {
                Spacer(Modifier.height(14.dp))
                Button(
                    onClick = onButton,
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = C.Blue, contentColor = Color.White),
                    contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 18.dp, vertical = 10.dp)
                ) {
                    Text(buttonText, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                }
            }
        }
    }
}

@Composable
fun DividerLine() {
    Box(
        Modifier
            .fillMaxWidth()
            .height(1.dp)
            .background(C.Border)
    )
}

@Composable
fun KV(label: String, value: String) {
    Column(Modifier.padding(vertical = 4.dp)) {
        Text(label.uppercase(), fontSize = 9.sp, letterSpacing = 0.8.sp, color = C.Muted2, fontWeight = FontWeight.SemiBold)
        Spacer(Modifier.height(4.dp))
        Text(value, fontSize = 13.sp, fontWeight = FontWeight.SemiBold, color = C.Text, lineHeight = 17.sp)
    }
}

@Composable
fun VSpace(h: Dp) {
    Spacer(Modifier.height(h))
}

@Composable
fun HRow(arrangement: Arrangement.Horizontal = Arrangement.spacedBy(10.dp), content: @Composable () -> Unit) {
    Row(horizontalArrangement = arrangement, verticalAlignment = Alignment.CenterVertically) { content() }
}
