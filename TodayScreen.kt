package com.rooznegar.app.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.rooznegar.app.calendar.CalendarDate
import com.rooznegar.app.calendar.TripleCalendar
import com.rooznegar.app.model.TaskItem
import com.rooznegar.app.model.TaskLabel
import com.rooznegar.app.ui.components.LabelFilterRow
import com.rooznegar.app.ui.components.TaskCard

@Composable
fun TodayScreen(
    today: CalendarDate,
    hijriOffsetDays: Int,
    tasks: List<TaskItem>,
    labels: List<TaskLabel>,
    onToggleTask: (String, String) -> Unit,
    onEditTask: (TaskItem) -> Unit,
    onDeleteTask: (String) -> Unit,
    onOpenSettings: () -> Unit
) {
    var selectedLabelId by remember { mutableStateOf<String?>(null) }
    val todayKey = today.toKey()
    val triple = TripleCalendar.getTripleInfo(today, hijriOffsetDays)

    val dueToday = tasks.filter { it.isDueOn(today) }
    val filtered = if (selectedLabelId == null) dueToday else dueToday.filter { it.labelId == selectedLabelId }
    val sorted = filtered.sortedBy { it.isCompletedOn(todayKey) }

    val completedCount = dueToday.count { it.isCompletedOn(todayKey) }
    val totalCount = dueToday.size

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp)
    ) {
        Spacer(modifier = Modifier.height(12.dp))

        // Header Card
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(20.dp))
                .background(MaterialTheme.colorScheme.primary)
                .padding(16.dp)
        ) {
            Column {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text(
                            text = "${TripleCalendar.weekDaysFull[triple.dayOfWeekIndex]}، ${TripleCalendar.formatJalaliFull(triple.jalali)}",
                            color = Color.White,
                            fontSize = 18.sp,
                            fontWeight = FontWeight.Bold
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = "${TripleCalendar.formatGregorianFull(triple.gregorian)}  •  ${TripleCalendar.formatHijriFull(triple.hijri)}",
                            color = Color.White.copy(alpha = 0.85f),
                            fontSize = 12.sp
                        )
                    }
                    IconButton(onClick = onOpenSettings) {
                        Icon(Icons.Default.Settings, contentDescription = "تنظیمات", tint = Color.White)
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))
                val progress = if (totalCount == 0) 0f else completedCount.toFloat() / totalCount
                LinearProgressIndicator(
                    progress = { progress },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(8.dp)
                        .clip(RoundedCornerShape(4.dp)),
                    color = Color(0xFF5EEAD4),
                    trackColor = Color.White.copy(alpha = 0.25f)
                )
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = "${TripleCalendar.toPersianDigits(completedCount)} از ${TripleCalendar.toPersianDigits(totalCount)} کار امروز انجام شده",
                    color = Color.White,
                    fontSize = 12.sp
                )
            }
        }

        Spacer(modifier = Modifier.height(8.dp))
        LabelFilterRow(labels = labels, selectedLabelId = selectedLabelId, onSelect = { selectedLabelId = it })
        Spacer(modifier = Modifier.height(6.dp))

        if (sorted.isEmpty()) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f),
                contentAlignment = Alignment.Center
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Icon(
                        Icons.Default.CheckCircle,
                        contentDescription = null,
                        tint = Color(0xFF94A3B8),
                        modifier = Modifier.size(48.dp)
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = "برای امروز کاری ثبت نشده است",
                        color = Color(0xFF64748B),
                        fontSize = 14.sp
                    )
                }
            }
        } else {
            LazyColumn(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(10.dp),
                contentPadding = PaddingValues(bottom = 84.dp)
            ) {
                items(sorted, key = { it.id }) { task ->
                    val lbl = labels.find { it.id == task.labelId }
                    TaskCard(
                        task = task,
                        label = lbl,
                        dateKey = todayKey,
                        onToggle = { onToggleTask(task.id, todayKey) },
                        onEdit = { onEditTask(task) },
                        onDelete = { onDeleteTask(task.id) }
                    )
                }
            }
        }
    }
}
