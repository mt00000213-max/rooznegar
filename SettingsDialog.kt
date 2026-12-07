package com.rooznegar.app.ui.components

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.rooznegar.app.calendar.TripleCalendar
import com.rooznegar.app.model.AppSettings

@Composable
fun SettingsDialog(
    settings: AppSettings,
    onUpdateSettings: (AppSettings) -> Unit,
    onAddQuote: (String) -> Unit,
    onRemoveQuote: (String) -> Unit,
    onDismiss: () -> Unit
) {
    var newQuote by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text("تنظیمات و اعلان‌ها", fontWeight = FontWeight.Bold, fontSize = 18.sp)
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                // Task notifications master toggle
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("نوتیفیکیشن وظایف", fontWeight = FontWeight.SemiBold, fontSize = 14.sp)
                        Text(
                            "ارسال یادآور برای کارهایی که زمان دارند",
                            fontSize = 11.sp,
                            color = Color(0xFF64748B)
                        )
                    }
                    Switch(
                        checked = settings.taskNotificationsEnabled,
                        onCheckedChange = {
                            onUpdateSettings(settings.copy(taskNotificationsEnabled = it))
                        }
                    )
                }

                HorizontalDivider()

                // Motivational notifications toggle (default 08:00 when enabled)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("نوتیفیکیشن انگیزشی روزانه", fontWeight = FontWeight.SemiBold, fontSize = 14.sp)
                        val timeText = "%02d:%02d".format(settings.motivationalHour, settings.motivationalMinute)
                        Text(
                            "ارسال خودکار روزانه ساعت ${TripleCalendar.toPersianDigits(timeText)}",
                            fontSize = 11.sp,
                            color = Color(0xFF64748B)
                        )
                    }
                    Switch(
                        checked = settings.motivationalEnabled,
                        onCheckedChange = {
                            onUpdateSettings(settings.copy(motivationalEnabled = it))
                        }
                    )
                }

                // Custom quotes
                if (settings.motivationalEnabled) {
                    OutlinedTextField(
                        value = newQuote,
                        onValueChange = { newQuote = it },
                        label = { Text("افزودن جمله انگیزشی دلخواه") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Button(
                        onClick = {
                            if (newQuote.isNotBlank()) {
                                onAddQuote(newQuote)
                                newQuote = ""
                            }
                        },
                        modifier = Modifier.align(Alignment.End)
                    ) {
                        Text("افزودن جمله")
                    }

                    settings.customQuotes.forEach { q ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "• $q",
                                fontSize = 12.sp,
                                modifier = Modifier.weight(1f)
                            )
                            IconButton(onClick = { onRemoveQuote(q) }, modifier = Modifier.size(28.dp)) {
                                Icon(
                                    Icons.Default.Delete,
                                    contentDescription = "حذف",
                                    tint = Color(0xFFEF4444),
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                        }
                    }
                }

                HorizontalDivider()

                // Hijri Offset
                Text("تنظیم دقیق تقویم قمری (روز)", fontWeight = FontWeight.SemiBold, fontSize = 14.sp)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    listOf(-2, -1, 0, 1, 2).forEach { off ->
                        FilterChip(
                            selected = settings.hijriOffsetDays == off,
                            onClick = { onUpdateSettings(settings.copy(hijriOffsetDays = off)) },
                            label = {
                                val txt = if (off > 0) "+${TripleCalendar.toPersianDigits(off)}" else TripleCalendar.toPersianDigits(off)
                                Text(txt, fontSize = 12.sp)
                            }
                        )
                    }
                }
            }
        },
        confirmButton = {
            Button(onClick = onDismiss) {
                Text("بستن")
            }
        }
    )
}
