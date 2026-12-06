package com.questiontimer.app.data.local

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(
    tableName = "question_sessions",
    indices = [
        Index(value = ["startDate"]),
        Index(value = ["startTimestampMs"])
    ]
)
data class SessionEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0L,
    val sessionNumber: Int,
    val startDate: String,
    val startTime: String,
    val endTime: String,
    val dayOfWeek: String,
    val startTimestampMs: Long,
    val endTimestampMs: Long,
    val durationMs: Long
)
