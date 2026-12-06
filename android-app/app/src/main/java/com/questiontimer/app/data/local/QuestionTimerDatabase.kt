package com.questiontimer.app.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

@Database(
    entities = [SessionEntity::class],
    version = 1,
    exportSchema = true
)
abstract class QuestionTimerDatabase : RoomDatabase() {

    abstract fun sessionDao(): SessionDao

    companion object {
        @Volatile
        private var INSTANCE: QuestionTimerDatabase? = null

        fun getInstance(context: Context): QuestionTimerDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    QuestionTimerDatabase::class.java,
                    "question_timer.db"
                )
                    .build()
                    .also { INSTANCE = it }
            }
        }
    }
}
