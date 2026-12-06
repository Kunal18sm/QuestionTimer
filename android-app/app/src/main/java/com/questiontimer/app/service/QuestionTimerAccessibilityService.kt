package com.questiontimer.app.service

import android.accessibilityservice.AccessibilityService
import android.view.accessibility.AccessibilityEvent
import com.questiontimer.app.QuestionTimerApp

/**
 * Privacy-first AccessibilityService used strictly to detect when the user taps
 * a UI element outside Question Timer while a question timer is actively running.
 *
 * Notice: android:canRetrieveWindowContent="false" in accessibility_service_config.xml.
 * This service never reads screen text, view hierarchies, passwords, or personal data.
 */
class QuestionTimerAccessibilityService : AccessibilityService() {

    override fun onAccessibilityEvent(event: AccessibilityEvent?) {
        if (event == null) return
        if (event.eventType != AccessibilityEvent.TYPE_VIEW_CLICKED) return

        val eventPkg = event.packageName?.toString()
        if (eventPkg == packageName) return

        val app = application as? QuestionTimerApp ?: return
        app.timerEngine.onExternalTapDetected()
    }

    override fun onInterrupt() {
        // No-op: stateless tap observer
    }
}
