package com.rooznegar.app.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.rooznegar.app.calendar.CalendarDate
import com.rooznegar.app.calendar.TripleCalendar
import com.rooznegar.app.model.RepeatType
import com.rooznegar.app.model.TaskItem
import com.rooznegar.app.model.TaskLabel

@Composable
fun StatsScreen(
    today: CalendarDate,
    tasks: List<TaskItem>,
    labels: List<TaskLabel>,
    computeStreak: (TaskItem) -> Int
) {
    val todayJdn = TripleCalendar.jalaliToJdn(today.year, today.month, today.day)

    fun periodStats(days: Int): Pair<Int, Int> {
        var total = 0
        var done = 0
        for (i in 0 until days) {
            val d = TripleCalendar.jdnToJalali(todayJdn - i)
            val key = d.toKey()
            val due = tasks.filter { it.isDueOn(d) }
            total += due.size
            done += due.count { it.isCompletedOn(key) }
        }
        return done to total
    }

    val (todayDone, todayTotal) = periodStats(1)
    val (weekDone, weekTotal) = periodStats(7)
    val (monthDone, monthTotal) = periodStats(30)

    val routines = tasks.filter { it.repeatType != RepeatType.NONE }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
        contentPadding = PaddingValues(top = 16.dp, bottom = 24.dp)
    ) {
        item {
            Text("آمار پیشرفت", fontSize = 20.sp, fontWeight = FontWeight.Bold)
        }

        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                StatSummaryCard("امروز", todayDone, todayTotal, Modifier.weight(1f))
                StatSummaryCard("۷ روز اخیر", weekDone, weekTotal, Modifier.weight(1f))
                StatSummaryCard("۳۰ روز اخیر", monthDone, monthTotal, Modifier.weight(1f))
            }
        }

        item {
            Text("پیشرفت بر اساس لیبل (۳۰ روز اخیر)", fontSize = 15.sp, fontWeight = FontWeight.Bold)
        }

        items(labels) { lbl ->
            var lTotal = 0
            var lDone = 0
            for (i in 0 until 30) {
                val d = TripleCalendar.jdnToJalali(todayJdn - i)
                val key = d.toKey()
                val due = tasks.filter { it.labelId == lbl.id && it.isDueOn(d) }
                lTotal += due.size
                lDone += due.count { it.isCompletedOn(key) }
            }
            val pct = if (lTotal == 0) 0 else (lDone * 100) / lTotal
            val progress = if (lTotal == 0) 0f else lDone.toFloat() / lTotal

            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(14.dp),
                colors = CardDefaults.cardColors(containerColor = Color.White)
            ) {
                Column(modifier = Modifier.padding(12.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Box(
                                modifier = Modifier
                                    .size(10.dp)
                                    .clip(CircleShape)
                                    .background(Color(lbl.colorHex))
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(lbl.name, fontWeight = FontWeight.SemiBold, fontSize = 14.sp)
                        }
                        Text(
                            text = "${TripleCalendar.toPersianDigits(pct)}٪ (${TripleCalendar.toPersianDigits(lDone)}/${TripleCalendar.toPersianDigits(lTotal)})",
                            fontSize = 12.sp,
                            color = Color(0xFF475569)
                        )
                    }
                    Spacer(modifier = Modifier.height(6.dp))
                    LinearProgressIndicator(
                        progress = { progress },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(7.dp)
                            .clip(RoundedCornerShape(4.dp)),
                        color = Color(lbl.colorHex),
                        trackColor = Color(0xFFE2E8F0)
                    )
                }
            }
        }

        if (routines.isNotEmpty()) {
            item {
                Spacer(modifier = Modifier.height(4.dp))
                Text("استمرار روتین‌ها (Streak)", fontSize = 15.sp, fontWeight = FontWeight.Bold)
            }

            items(routines) { r ->
                val streak = computeStreak(r)
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(14.dp),
                    colors = CardDefaults.cardColors(containerColor = Color.White)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(12.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(r.title, fontWeight = FontWeight.SemiBold, fontSize = 14.sp)
                            Text(r.repeatType.labelFa, fontSize = 11.sp, color = Color(0xFF64748B))
                        }
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(10.dp))
                                .background(Color(0xFFCCFBF1))
                                .padding(horizontal = 10.dp, vertical = 4.dp)
                        ) {
                            Text(
                                text = "${TripleCalendar.toPersianDigits(streak)} روز پیاپی",
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold,
                                color = Color(0xFF0F766E)
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun StatSummaryCard(title: String, done: Int, total: Int, modifier: Modifier = Modifier) {
    val pct = if (total == 0) 0 else (done * 100) / total
    Card(
        modifier = modifier,
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = Color.White)
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(title, fontSize = 12.sp, color = Color(0xFF64748B))
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = "${TripleCalendar.toPersianDigits(pct)}٪",
                fontSize = 22.sp,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.primary
            )
            Text(
                text = "${TripleCalendar.toPersianDigits(done)} از ${TripleCalendar.toPersianDigits(total)}",
                fontSize = 11.sp,
                color = Color(0xFF475569)
            )
        }
    }
}
