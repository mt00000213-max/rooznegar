package com.rooznegar.app.model

import com.rooznegar.app.calendar.CalendarDate
import com.rooznegar.app.calendar.TripleCalendar
import java.util.UUID

enum class RepeatType(val labelFa: String) {
    NONE("بدون تکرار"),
    DAILY("هر روز"),
    WEEKLY("روزهای هفته"),
    MONTHLY("ماهانه")
}

data class TaskLabel(
    val id: String = UUID.randomUUID().toString(),
    val name: String,
    val colorHex: Long
)

data class TaskItem(
    val id: String = UUID.randomUUID().toString(),
    val title: String,
    val note: String = "",
    val labelId: String,
    val startDateKey: String, // Jalali yyyy-MM-dd
    val repeatType: RepeatType = RepeatType.NONE,
    val repeatDaysOfWeek: Set<Int> = emptySet(), // 0=Sat ... 6=Fri
    val reminderEnabled: Boolean = false,
    val reminderHour: Int = 9,
    val reminderMinute: Int = 0,
    val completedDateKeys: Set<String> = emptySet()
) {
    fun isDueOn(date: CalendarDate): Boolean {
        val key = date.toKey()
        val start = CalendarDate.fromKey(startDateKey) ?: return false
        val targetJdn = TripleCalendar.jalaliToJdn(date.year, date.month, date.day)
        val startJdn = TripleCalendar.jalaliToJdn(start.year, start.month, start.day)
        if (targetJdn < startJdn) return false

        return when (repeatType) {
            RepeatType.NONE -> key == startDateKey
            RepeatType.DAILY -> true
            RepeatType.WEEKLY -> {
                val dow = TripleCalendar.getTripleInfo(date).dayOfWeekIndex
                repeatDaysOfWeek.contains(dow)
            }
            RepeatType.MONTHLY -> date.day == start.day
        }
    }

    fun isCompletedOn(dateKey: String): Boolean = completedDateKeys.contains(dateKey)
}

data class AppSettings(
    val taskNotificationsEnabled: Boolean = true,
    val motivationalEnabled: Boolean = false,
    val motivationalHour: Int = 8,
    val motivationalMinute: Int = 0,
    val hijriOffsetDays: Int = 0,
    val customQuotes: List<String> = emptyList()
)
