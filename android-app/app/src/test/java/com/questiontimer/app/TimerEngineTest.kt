package com.questiontimer.app

import com.questiontimer.app.data.local.SessionDao
import com.questiontimer.app.data.local.SessionEntity
import com.questiontimer.app.data.repository.SessionRepository
import com.questiontimer.app.model.TimerStatus
import com.questiontimer.app.service.ClockProvider
import com.questiontimer.app.service.TimerEngine
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

private class FakeClock(
    var elapsedMs: Long = 10_000L,
    var epochMs: Long = 1_700_000_000_000L
) : ClockProvider {
    override fun elapsedRealtimeMs(): Long = elapsedMs
    override fun currentEpochMs(): Long = epochMs
    override fun bootCount(): Int = 1
}

private class InMemorySessionDao : SessionDao {
    private val items = MutableStateFlow<List<SessionEntity>>(emptyList())
    private var nextId = 1L

    override fun observeAllSessionsDesc(): Flow<List<SessionEntity>> =
        items.map { list -> list.sortedByDescending { it.id } }

    override fun observeAllSessionsAsc(): Flow<List<SessionEntity>> =
        items.map { list -> list.sortedBy { it.id } }

    override suspend fun getMaxSessionNumber(): Int? =
        items.value.maxOfOrNull { it.sessionNumber }

    override suspend fun insertSession(session: SessionEntity): Long {
        val assignedId = nextId++
        items.value = items.value + session.copy(id = assignedId)
        return assignedId
    }

    override suspend fun deleteSessionById(id: Long) {
        items.value = items.value.filterNot { it.id == id }
    }

    override suspend fun deleteSessionsByIds(ids: List<Long>) {
        items.value = items.value.filterNot { it.id in ids }
    }

    override suspend fun deleteAllSessions() {
        items.value = emptyList()
    }

    fun snapshot(): List<SessionEntity> = items.value
}

@OptIn(ExperimentalCoroutinesApi::class)
class TimerEngineTest {

    @Test
    fun externalTapWithinGracePeriod_doesNotStopTimer() = runTest {
        val clock = FakeClock()
        val dao = InMemorySessionDao()
        val repo = SessionRepository(dao)
        val dispatcher = UnconfinedTestDispatcher(testScheduler)
        val engineScope = TestScope(dispatcher)
        val engine = TimerEngine(repo, clock, null, engineScope, armingGraceMs = 350L, ioDispatcher = dispatcher)

        assertTrue(engine.startTimer())
        // Simulate accidental tap 100ms after START
        clock.elapsedMs += 100L
        clock.epochMs += 100L
        assertFalse(engine.onExternalTapDetected())
        assertTrue(engine.timerStatus.value is TimerStatus.Running)

        // Advance past grace period and tap elsewhere
        clock.elapsedMs += 12_000L
        clock.epochMs += 12_000L
        assertTrue(engine.onExternalTapDetected())
        assertTrue(engine.timerStatus.value is TimerStatus.Idle)

        val saved = dao.snapshot()
        assertEquals(1, saved.size)
        assertEquals(12_100L, saved.first().durationMs)
    }

    @Test
    fun doubleExternalTap_recordsOnlyOnce() = runTest {
        val clock = FakeClock()
        val dao = InMemorySessionDao()
        val repo = SessionRepository(dao)
        val dispatcher = UnconfinedTestDispatcher(testScheduler)
        val engineScope = TestScope(dispatcher)
        val engine = TimerEngine(repo, clock, null, engineScope, armingGraceMs = 350L, ioDispatcher = dispatcher)

        engine.startTimer()
        clock.elapsedMs += 5_000L
        clock.epochMs += 5_000L

        assertTrue(engine.onExternalTapDetected())
        assertFalse(engine.onExternalTapDetected())
        assertEquals(1, dao.snapshot().size)
    }
}
