package com.questiontimer.app.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface SessionDao {

    @Query("SELECT * FROM question_sessions ORDER BY startTimestampMs DESC, id DESC")
    fun observeAllSessionsDesc(): Flow<List<SessionEntity>>

    @Query("SELECT * FROM question_sessions ORDER BY startTimestampMs ASC, id ASC")
    fun observeAllSessionsAsc(): Flow<List<SessionEntity>>

    @Query("SELECT MAX(sessionNumber) FROM question_sessions")
    suspend fun getMaxSessionNumber(): Int?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertSession(session: SessionEntity): Long

    @Query("DELETE FROM question_sessions WHERE id = :id")
    suspend fun deleteSessionById(id: Long)

    @Query("DELETE FROM question_sessions WHERE id IN (:ids)")
    suspend fun deleteSessionsByIds(ids: List<Long>)

    @Query("DELETE FROM question_sessions")
    suspend fun deleteAllSessions()
}
