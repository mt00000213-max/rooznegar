package com.rooznegar.app.data

import android.content.Context
import com.rooznegar.app.calendar.CalendarDate
import com.rooznegar.app.calendar.TripleCalendar
import com.rooznegar.app.model.AppSettings
import com.rooznegar.app.model.RepeatType
import com.rooznegar.app.model.TaskItem
import com.rooznegar.app.model.TaskLabel
import com.rooznegar.app.notifications.NotificationScheduler
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import org.json.JSONArray
import org.json.JSONObject
import java.io.File

class TaskRepository(private val context: Context) {

    private val dataFile = File(context.filesDir, "rooznegar_data.json")

    private val defaultLabels = listOf(
        TaskLabel("lbl_learning", "یادگیری", 0xFF2563EB),
        TaskLabel("lbl_health", "سلامت", 0xFF16A34A),
        TaskLabel("lbl_family", "خانواده", 0xFFDB2777),
        TaskLabel("lbl_work", "کار", 0xFFD97706),
        TaskLabel("lbl_personal", "شخصی", 0xFF7C3AED)
    )

    val builtInQuotes = listOf(
        "هر روز یک قدم کوچک، تو را به هدف‌های بزرگ می‌رساند.",
        "انضباط یعنی انجام کار درست، حتی وقتی حوصله نداری.",
        "امروز بهترین فرصت برای ساختن فردایی است که می‌خواهی.",
        "پیشرفت آهسته هم پیشرفت است؛ ادامه بده!",
        "کارهای کوچکِ منظم، نتایج بزرگ می‌سازند.",
        "تمرکز امروزت، آرامش فردایت را می‌سازد.",
        "شروع کردن سخت‌ترین بخش است؛ تو همین الان در مسیری.",
        "به خودت افتخار کن که برای رشدت وقت می‌گذاری.",
        "هر تیکِ امروز، یک پیروزی کوچک است.",
        "موفقیت حاصل عادت‌های روزانه است، نه تصمیم‌های ناگهانی."
    )

    private val _tasks = MutableStateFlow<List<TaskItem>>(emptyList())
    val tasks: StateFlow<List<TaskItem>> = _tasks.asStateFlow()

    private val _labels = MutableStateFlow<List<TaskLabel>>(defaultLabels)
    val labels: StateFlow<List<TaskLabel>> = _labels.asStateFlow()

    private val _settings = MutableStateFlow(AppSettings())
    val settings: StateFlow<AppSettings> = _settings.asStateFlow()

    init {
        load()
    }

    fun allQuotes(): List<String> = (_settings.value.customQuotes + builtInQuotes).distinct()

    fun addOrUpdateTask(task: TaskItem) {
        val current = _tasks.value.toMutableList()
        val idx = current.indexOfFirst { it.id == task.id }
        if (idx >= 0) {
            current[idx] = task
        } else {
            current.add(0, task)
        }
        _tasks.value = current
        save()
        NotificationScheduler.rescheduleAll(context, current, _settings.value)
    }

    fun deleteTask(taskId: String) {
        _tasks.value = _tasks.value.filterNot { it.id == taskId }
        save()
        NotificationScheduler.cancelTaskAlarm(context, taskId)
    }

    fun toggleTaskCompletion(taskId: String, dateKey: String) {
        val current = _tasks.value.map { task ->
            if (task.id == taskId) {
                val updated = task.completedDateKeys.toMutableSet()
                if (updated.contains(dateKey)) updated.remove(dateKey) else updated.add(dateKey)
                task.copy(completedDateKeys = updated)
            } else task
        }
        _tasks.value = current
        save()
    }

    fun addLabel(name: String, colorHex: Long): TaskLabel {
        val newLabel = TaskLabel(name = name.trim(), colorHex = colorHex)
        _labels.value = _labels.value + newLabel
        save()
        return newLabel
    }

    fun updateSettings(newSettings: AppSettings) {
        _settings.value = newSettings
        save()
        NotificationScheduler.rescheduleAll(context, _tasks.value, newSettings)
    }

    fun addCustomQuote(quote: String) {
        val clean = quote.trim()
        if (clean.isEmpty()) return
        val s = _settings.value
        updateSettings(s.copy(customQuotes = listOf(clean) + s.customQuotes))
    }

    fun removeCustomQuote(quote: String) {
        val s = _settings.value
        updateSettings(s.copy(customQuotes = s.customQuotes.filterNot { it == quote }))
    }

    fun computeRoutineStreak(task: TaskItem, today: CalendarDate): Int {
        if (task.repeatType == RepeatType.NONE) return 0
        var streak = 0
        var jdn = TripleCalendar.jalaliToJdn(today.year, today.month, today.day)
        val start = CalendarDate.fromKey(task.startDateKey) ?: return 0
        val startJdn = TripleCalendar.jalaliToJdn(start.year, start.month, start.day)

        // If today is due and not yet completed, check from yesterday
        val todayDate = TripleCalendar.jdnToJalali(jdn)
        if (task.isDueOn(todayDate) && !task.isCompletedOn(todayDate.toKey())) {
            jdn -= 1
        }

        var guard = 0
        while (jdn >= startJdn && guard < 365) {
            val d = TripleCalendar.jdnToJalali(jdn)
            if (task.isDueOn(d)) {
                if (task.isCompletedOn(d.toKey())) {
                    streak++
                } else {
                    break
                }
            }
            jdn--
            guard++
        }
        return streak
    }

    private fun save() {
        try {
            val root = JSONObject()

            val labelsArr = JSONArray()
            for (lbl in _labels.value) {
                labelsArr.put(JSONObject().apply {
                    put("id", lbl.id)
                    put("name", lbl.name)
                    put("colorHex", lbl.colorHex)
                })
            }
            root.put("labels", labelsArr)

            val tasksArr = JSONArray()
            for (t in _tasks.value) {
                tasksArr.put(JSONObject().apply {
                    put("id", t.id)
                    put("title", t.title)
                    put("note", t.note)
                    put("labelId", t.labelId)
                    put("startDateKey", t.startDateKey)
                    put("repeatType", t.repeatType.name)
                    put("repeatDaysOfWeek", JSONArray(t.repeatDaysOfWeek.toList()))
                    put("reminderEnabled", t.reminderEnabled)
                    put("reminderHour", t.reminderHour)
                    put("reminderMinute", t.reminderMinute)
                    put("completedDateKeys", JSONArray(t.completedDateKeys.toList()))
                })
            }
            root.put("tasks", tasksArr)

            val s = _settings.value
            root.put("settings", JSONObject().apply {
                put("taskNotificationsEnabled", s.taskNotificationsEnabled)
                put("motivationalEnabled", s.motivationalEnabled)
                put("motivationalHour", s.motivationalHour)
                put("motivationalMinute", s.motivationalMinute)
                put("hijriOffsetDays", s.hijriOffsetDays)
                put("customQuotes", JSONArray(s.customQuotes))
            })

            dataFile.writeText(root.toString(), Charsets.UTF_8)
        } catch (_: Exception) {
        }
    }

    private fun load() {
        if (!dataFile.exists()) return
        try {
            val root = JSONObject(dataFile.readText(Charsets.UTF_8))

            root.optJSONArray("labels")?.let { arr ->
                val list = mutableListOf<TaskLabel>()
                for (i in 0 until arr.length()) {
                    val o = arr.getJSONObject(i)
                    list.add(
                        TaskLabel(
                            id = o.getString("id"),
                            name = o.getString("name"),
                            colorHex = o.getLong("colorHex")
                        )
                    )
                }
                if (list.isNotEmpty()) _labels.value = list
            }

            root.optJSONArray("tasks")?.let { arr ->
                val list = mutableListOf<TaskItem>()
                for (i in 0 until arr.length()) {
                    val o = arr.getJSONObject(i)
                    val dowArr = o.optJSONArray("repeatDaysOfWeek")
                    val dowSet = mutableSetOf<Int>()
                    if (dowArr != null) {
                        for (j in 0 until dowArr.length()) dowSet.add(dowArr.getInt(j))
                    }
                    val compArr = o.optJSONArray("completedDateKeys")
                    val compSet = mutableSetOf<String>()
                    if (compArr != null) {
                        for (j in 0 until compArr.length()) compSet.add(compArr.getString(j))
                    }
                    val rep = try {
                        RepeatType.valueOf(o.optString("repeatType", "NONE"))
                    } catch (_: Exception) {
                        RepeatType.NONE
                    }
                    list.add(
                        TaskItem(
                            id = o.getString("id"),
                            title = o.getString("title"),
                            note = o.optString("note", ""),
                            labelId = o.optString("labelId", "lbl_personal"),
                            startDateKey = o.getString("startDateKey"),
                            repeatType = rep,
                            repeatDaysOfWeek = dowSet,
                            reminderEnabled = o.optBoolean("reminderEnabled", false),
                            reminderHour = o.optInt("reminderHour", 9),
                            reminderMinute = o.optInt("reminderMinute", 0),
                            completedDateKeys = compSet
                        )
                    )
                }
                _tasks.value = list
            }

            root.optJSONObject("settings")?.let { s ->
                val qArr = s.optJSONArray("customQuotes")
                val quotes = mutableListOf<String>()
                if (qArr != null) {
                    for (i in 0 until qArr.length()) quotes.add(qArr.getString(i))
                }
                _settings.value = AppSettings(
                    taskNotificationsEnabled = s.optBoolean("taskNotificationsEnabled", true),
                    motivationalEnabled = s.optBoolean("motivationalEnabled", false),
                    motivationalHour = s.optInt("motivationalHour", 8),
                    motivationalMinute = s.optInt("motivationalMinute", 0),
                    hijriOffsetDays = s.optInt("hijriOffsetDays", 0),
                    customQuotes = quotes
                )
            }
        } catch (_: Exception) {
        }
    }
}
