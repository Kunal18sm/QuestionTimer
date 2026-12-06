package com.questiontimer.app.service

import android.content.Context
import android.os.SystemClock
import android.provider.Settings
import com.questiontimer.app.data.repository.SessionRepository
import com.questiontimer.app.model.CompletedSessionSummary
import com.questiontimer.app.model.TimerStatus
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

interface ClockProvider {
    fun elapsedRealtimeMs(): Long
    fun currentEpochMs(): Long
    fun bootCount(): Int
}

class AndroidClockProvider(private val context: Context) : ClockProvider {
    override fun elapsedRealtimeMs(): Long = SystemClock.elapsedRealtime()
    override fun currentEpochMs(): Long = System.currentTimeMillis()
    override fun bootCount(): Int {
        return runCatching {
            Settings.Global.getInt(context.contentResolver, Settings.Global.BOOT_COUNT, -1)
        }.getOrDefault(-1)
    }
}

interface TimerStateStorage {
    fun saveRunningState(startEpochMs: Long, startElapsedMs: Long, bootCount: Int)
    fun loadRunningState(): PersistedRunningState?
    fun clearRunningState()
}

data class PersistedRunningState(
    val startEpochMs: Long,
    val startElapsedMs: Long,
    val bootCount: Int
)

class SharedPrefsTimerStateStorage(context: Context) : TimerStateStorage {
    private val prefs = context.getSharedPreferences("timer_engine_state", Context.MODE_PRIVATE)

    override fun saveRunningState(startEpochMs: Long, startElapsedMs: Long, bootCount: Int) {
        prefs.edit()
            .putBoolean(KEY_RUNNING, true)
            .putLong(KEY_START_EPOCH, startEpochMs)
            .putLong(KEY_START_ELAPSED, startElapsedMs)
            .putInt(KEY_BOOT_COUNT, bootCount)
            .apply()
    }

    override fun loadRunningState(): PersistedRunningState? {
        if (!prefs.getBoolean(KEY_RUNNING, false)) return null
        val startEpoch = prefs.getLong(KEY_START_EPOCH, -1L)
        val startElapsed = prefs.getLong(KEY_START_ELAPSED, -1L)
        val bootCount = prefs.getInt(KEY_BOOT_COUNT, -1)
        if (startEpoch <= 0L || startElapsed <= 0L) return null
        return PersistedRunningState(startEpoch, startElapsed, bootCount)
    }

    override fun clearRunningState() {
        prefs.edit().clear().apply()
    }

    private companion object {
        const val KEY_RUNNING = "is_running"
        const val KEY_START_EPOCH = "start_epoch_ms"
        const val KEY_START_ELAPSED = "start_elapsed_ms"
        const val KEY_BOOT_COUNT = "boot_count"
    }
}

class TimerEngine(
    private val repository: SessionRepository,
    private val clock: ClockProvider,
    private val stateStorage: TimerStateStorage?,
    private val scope: CoroutineScope,
    private val armingGraceMs: Long = DEFAULT_ARMING_GRACE_MS,
    private val ioDispatcher: CoroutineDispatcher = Dispatchers.IO
) {
    private val stateLock = Any()

    private val _timerStatus = MutableStateFlow<TimerStatus>(TimerStatus.Idle)
    val timerStatus: StateFlow<TimerStatus> = _timerStatus.asStateFlow()

    private val _lastCompletedSession = MutableSharedFlow<CompletedSessionSummary>(extraBufferCapacity = 4)
    val lastCompletedSession: SharedFlow<CompletedSessionSummary> = _lastCompletedSession.asSharedFlow()

    private var tickerJob: Job? = null
    private var lastInternalInteractionElapsedMs: Long = 0L

    init {
        restoreIfSameBoot()
    }

    private fun restoreIfSameBoot() {
        val saved = stateStorage?.loadRunningState() ?: return
        val currentBoot = clock.bootCount()
        val nowElapsed = clock.elapsedRealtimeMs()
        val sameBoot = currentBoot == -1 || saved.bootCount == -1 || currentBoot == saved.bootCount
        if (sameBoot && nowElapsed >= saved.startElapsedMs) {
            val elapsed = nowElapsed - saved.startElapsedMs
            _timerStatus.value = TimerStatus.Running(
                startEpochMs = saved.startEpochMs,
                startElapsedMs = saved.startElapsedMs,
                elapsedMs = elapsed
            )
            lastInternalInteractionElapsedMs = nowElapsed
            startTicker()
        } else {
            stateStorage.clearRunningState()
        }
    }

    fun startTimer(): Boolean {
        synchronized(stateLock) {
            if (_timerStatus.value is TimerStatus.Running) return false
            val nowElapsed = clock.elapsedRealtimeMs()
            val nowEpoch = clock.currentEpochMs()
            lastInternalInteractionElapsedMs = nowElapsed
            _timerStatus.value = TimerStatus.Running(
                startEpochMs = nowEpoch,
                startElapsedMs = nowElapsed,
                elapsedMs = 0L
            )
            stateStorage?.saveRunningState(nowEpoch, nowElapsed, clock.bootCount())
            startTicker()
            return true
        }
    }

    fun markFloatingButtonInteraction() {
        synchronized(stateLock) {
            lastInternalInteractionElapsedMs = clock.elapsedRealtimeMs()
        }
    }

    fun stopTimerFromButton(): Boolean {
        return stopAndSaveInternal(checkGracePeriod = false)
    }

    fun onExternalTapDetected(): Boolean {
        return stopAndSaveInternal(checkGracePeriod = true)
    }

    private fun stopAndSaveInternal(checkGracePeriod: Boolean): Boolean {
        val snapshot: TimerStatus.Running
        val nowElapsed: Long
        val nowEpoch: Long

        synchronized(stateLock) {
            val current = _timerStatus.value
            if (current !is TimerStatus.Running) return false

            nowElapsed = clock.elapsedRealtimeMs()
            if (checkGracePeriod) {
                val sinceStart = nowElapsed - current.startElapsedMs
                val sinceInternal = nowElapsed - lastInternalInteractionElapsedMs
                if (sinceStart < armingGraceMs || sinceInternal < armingGraceMs) {
                    return false
                }
            }

            nowEpoch = clock.currentEpochMs()
            snapshot = current
            _timerStatus.value = TimerStatus.Idle
            tickerJob?.cancel()
            tickerJob = null
            stateStorage?.clearRunningState()
        }

        val durationMs = (nowElapsed - snapshot.startElapsedMs).coerceAtLeast(100L)
        val endEpochMs = if (nowEpoch >= snapshot.startEpochMs) {
            nowEpoch
        } else {
            snapshot.startEpochMs + durationMs
        }

        scope.launch {
            withContext(NonCancellable + ioDispatcher) {
                val saved = repository.recordSession(
                    startTimestampMs = snapshot.startEpochMs,
                    endTimestampMs = endEpochMs,
                    durationMs = durationMs
                )
                _lastCompletedSession.tryEmit(
                    CompletedSessionSummary(
                        sessionNumber = saved.sessionNumber,
                        durationMs = saved.durationMs,
                        endEpochMs = saved.endTimestampMs
                    )
                )
            }
        }
        return true
    }

    private fun startTicker() {
        tickerJob?.cancel()
        tickerJob = scope.launch {
            while (isActive) {
                val current = _timerStatus.value
                if (current !is TimerStatus.Running) break
                val elapsed = (clock.elapsedRealtimeMs() - current.startElapsedMs).coerceAtLeast(0L)
                _timerStatus.value = current.copy(elapsedMs = elapsed)
                delay(100L)
            }
        }
    }

    companion object {
        const val DEFAULT_ARMING_GRACE_MS = 350L
    }
}
