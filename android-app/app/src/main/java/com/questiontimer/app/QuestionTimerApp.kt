package com.questiontimer.app

import android.app.Application
import com.questiontimer.app.data.local.PreferencesManager
import com.questiontimer.app.data.local.QuestionTimerDatabase
import com.questiontimer.app.data.repository.SessionRepository
import com.questiontimer.app.service.AndroidClockProvider
import com.questiontimer.app.service.SharedPrefsTimerStateStorage
import com.questiontimer.app.service.TimerEngine
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob

class QuestionTimerApp : Application() {

    val applicationScope = CoroutineScope(SupervisorJob() + Dispatchers.Default)

    val database: QuestionTimerDatabase by lazy {
        QuestionTimerDatabase.getInstance(this)
    }

    val sessionRepository: SessionRepository by lazy {
        SessionRepository(database.sessionDao())
    }

    val preferencesManager: PreferencesManager by lazy {
        PreferencesManager(this)
    }

    val timerEngine: TimerEngine by lazy {
        TimerEngine(
            repository = sessionRepository,
            clock = AndroidClockProvider(this),
            stateStorage = SharedPrefsTimerStateStorage(this),
            scope = applicationScope
        )
    }
}
