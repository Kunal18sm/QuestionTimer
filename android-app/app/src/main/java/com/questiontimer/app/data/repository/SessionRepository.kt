package com.questiontimer.app.data.repository

import com.questiontimer.app.data.local.SessionDao
import com.questiontimer.app.data.local.SessionEntity
import com.questiontimer.app.util.TimeFormatter
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

class SessionRepository(private val sessionDao: SessionDao) {

    private val insertMutex = Mutex()

    fun observeAllSessionsDesc(): Flow<List<SessionEntity>> =
        sessionDao.observeAllSessionsDesc()

    fun observeAllSessionsAsc(): Flow<List<SessionEntity>> =
        sessionDao.observeAllSessionsAsc()

    suspend fun recordSession(
        startTimestampMs: Long,
        endTimestampMs: Long,
        durationMs: Long
    ): SessionEntity = insertMutex.withLock {
        val safeDurationMs = durationMs.coerceAtLeast(100L)
        val nextNumber = (sessionDao.getMaxSessionNumber() ?: 0) + 1
        val entity = SessionEntity(
            sessionNumber = nextNumber,
            startDate = TimeFormatter.formatIsoDate(startTimestampMs),
            startTime = TimeFormatter.formatClockTime(startTimestampMs),
            endTime = TimeFormatter.formatClockTime(endTimestampMs),
            dayOfWeek = TimeFormatter.formatDayOfWeek(startTimestampMs),
            startTimestampMs = startTimestampMs,
            endTimestampMs = endTimestampMs,
            durationMs = safeDurationMs
        )
        val rowId = sessionDao.insertSession(entity)
        entity.copy(id = rowId)
    }

    suspend fun deleteSession(id: Long) {
        sessionDao.deleteSessionById(id)
    }

    suspend fun deleteSessions(ids: List<Long>) {
        if (ids.isNotEmpty()) {
            sessionDao.deleteSessionsByIds(ids)
        }
    }

    suspend fun clearAllSessions() {
        sessionDao.deleteAllSessions()
    }
}
