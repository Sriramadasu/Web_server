package com.transform.tracker

import android.app.Application
import android.content.Context
import android.media.AudioManager
import android.media.ToneGenerator
import android.os.Build
import android.os.SystemClock
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.transform.tracker.data.*
import kotlinx.coroutines.*
import kotlinx.coroutines.flow.*
import java.time.LocalDate
import java.time.LocalTime
import java.time.format.DateTimeFormatter

data class RestTimer(val totalMs: Long, val remainingMs: Long, val label: String)

@OptIn(FlowPreview::class)
class AppViewModel(app: Application) : AndroidViewModel(app) {
    private val repo = Repository(app)
    private val _data = MutableStateFlow(repo.load())
    val data: StateFlow<AppData> = _data.asStateFlow()

    private val _date = MutableStateFlow(LocalDate.now())
    val date: StateFlow<LocalDate> = _date.asStateFlow()

    /** Bumped when data is replaced wholesale (import), so editors reload their text. */
    private val _epoch = MutableStateFlow(0)
    val epoch: StateFlow<Int> = _epoch.asStateFlow()

    private val _timer = MutableStateFlow<RestTimer?>(null)
    val timer: StateFlow<RestTimer?> = _timer.asStateFlow()
    private var timerJob: Job? = null
    private var endAt = 0L
    private var totalMs = 0L
    private var timerLabel = ""

    init {
        viewModelScope.launch {
            _data.drop(1).debounce(300).collect { d -> withContext(Dispatchers.IO) { repo.save(d) } }
        }
    }

    fun flush() = runCatching { repo.save(_data.value) }

    // ---------- generic updates ----------
    fun update(f: (AppData) -> AppData) = _data.update(f)
    fun updatePlan(f: (Plan) -> Plan) = _data.update { it.copy(plan = f(it.plan)) }
    fun updateDay(date: LocalDate, f: (DayLog) -> DayLog) = _data.update { d ->
        val k = date.toString()
        d.copy(days = d.days + (k to f(d.days[k] ?: DayLog())))
    }

    fun selectDate(d: LocalDate) { _date.value = d }
    fun setTheme(t: String) = update { it.copy(theme = t) }

    // ---------- workout ----------
    fun toggleSet(date: LocalDate, w: Workout, ex: Exercise, index: Int) {
        val before = _data.value.log(date).sets[ex.id] ?: 0
        val now = if (index < before) index else index + 1
        updateDay(date) { l ->
            val sets = l.sets + (ex.id to now)
            l.copy(sets = sets, workoutDone = w.exercises.all { (sets[it.id] ?: 0) >= it.sets })
        }
        val allDone = _data.value.log(date).workoutDone
        if (now > before && !allDone && date == LocalDate.now()) {
            val next = if (now < ex.sets) "Set ${now + 1} · ${ex.name}"
            else w.exercises.getOrNull(w.exercises.indexOf(ex) + 1)?.let { "Next: ${it.name}" } ?: "Finish up"
            startTimer(ex.restSec, next)
        }
        if (allDone) skipTimer()
    }

    fun setWorkoutDone(date: LocalDate, done: Boolean) = updateDay(date) { it.copy(workoutDone = done) }
    fun overrideWorkout(date: LocalDate, id: String?) = updateDay(date) { it.copy(workoutOverride = id, sets = emptyMap(), workoutDone = false) }

    // ---------- timer ----------
    fun startTimer(sec: Int, label: String) {
        if (sec <= 0) return
        totalMs = sec * 1000L
        endAt = SystemClock.elapsedRealtime() + totalMs
        timerLabel = label
        timerJob?.cancel()
        timerJob = viewModelScope.launch {
            while (isActive) {
                val rem = endAt - SystemClock.elapsedRealtime()
                if (rem <= 0) { _timer.value = null; alert(); break }
                _timer.value = RestTimer(totalMs, rem, timerLabel)
                delay(100)
            }
        }
    }

    fun addTime(sec: Int) {
        if (_timer.value == null) return
        endAt += sec * 1000L
        val rem = endAt - SystemClock.elapsedRealtime()
        if (rem > totalMs) totalMs = rem
        if (rem <= 0) skipTimer()
    }

    fun skipTimer() { timerJob?.cancel(); _timer.value = null }

    private fun alert() {
        val ctx = getApplication<Application>()
        runCatching {
            val vib: Vibrator = if (Build.VERSION.SDK_INT >= 31)
                (ctx.getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as VibratorManager).defaultVibrator
            else @Suppress("DEPRECATION") (ctx.getSystemService(Context.VIBRATOR_SERVICE) as Vibrator)
            vib.vibrate(VibrationEffect.createWaveform(longArrayOf(0, 220, 120, 220, 120, 360), -1))
        }
        runCatching {
            val tg = ToneGenerator(AudioManager.STREAM_NOTIFICATION, 70)
            tg.startTone(ToneGenerator.TONE_PROP_BEEP2, 500)
            viewModelScope.launch { delay(800); tg.release() }
        }
    }

    // ---------- meals ----------
    fun addMeal(date: LocalDate, name: String, kcal: Int, protein: Int) = updateDay(date) {
        it.copy(meals = it.meals + Meal(name = name, kcal = kcal, protein = protein,
            time = LocalTime.now().format(DateTimeFormatter.ofPattern("HH:mm"))))
    }
    fun removeMeal(date: LocalDate, id: String) = updateDay(date) { it.copy(meals = it.meals.filterNot { m -> m.id == id }) }

    // ---------- skin / water / sleep ----------
    fun toggleSkin(date: LocalDate, morning: Boolean, id: String) = updateDay(date) {
        if (morning) it.copy(skinAm = if (id in it.skinAm) it.skinAm - id else it.skinAm + id)
        else it.copy(skinPm = if (id in it.skinPm) it.skinPm - id else it.skinPm + id)
    }
    fun setWater(date: LocalDate, n: Int) = updateDay(date) { it.copy(water = n.coerceIn(0, 40)) }
    fun setSleep(date: LocalDate, h: Double?) = updateDay(date) { it.copy(sleepH = h?.coerceIn(0.0, 16.0)) }

    // ---------- check-ins / money ----------
    fun saveCheckIn(c: CheckIn) = update { d ->
        val list = d.checkIns.filterNot { it.id == c.id } + c
        d.copy(checkIns = list.sortedBy { it.date })
    }
    fun deleteCheckIn(id: String) = update { d -> d.copy(checkIns = d.checkIns.filterNot { it.id == id }) }

    fun addSaving(amount: Double, note: String) = update { d ->
        d.copy(savings = d.savings + Saving(date = LocalDate.now().toString(), amount = amount, note = note))
    }
    fun deleteSaving(id: String) = update { d -> d.copy(savings = d.savings.filterNot { it.id == id }) }

    fun addExpense(e: Expense) = update { d -> d.copy(expenses = d.expenses + e) }
    fun deleteExpense(id: String) = update { d -> d.copy(expenses = d.expenses.filterNot { it.id == id }) }

    // ---------- backup ----------
    fun exportJson(): String = repo.export(_data.value)
    fun importJson(text: String): Boolean = runCatching { val d = repo.import(text); _data.value = d; repo.save(d); _epoch.value++ }.isSuccess
}
