package com.questiontimer.app.ui.dashboard

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AvTimer
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.HourglassBottom
import androidx.compose.material.icons.rounded.Layers
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Quiz
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material.icons.rounded.Today
import androidx.compose.material.icons.rounded.TouchApp
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.questiontimer.app.model.CompletedSessionSummary
import com.questiontimer.app.model.TimerStatus
import com.questiontimer.app.ui.components.MetricCard
import com.questiontimer.app.ui.theme.AmberAccent
import com.questiontimer.app.ui.theme.CoralDanger
import com.questiontimer.app.ui.theme.EmeraldAccent
import com.questiontimer.app.util.TimeFormatter
import kotlinx.coroutines.delay

@Composable
fun DashboardScreen(
    viewModel: DashboardViewModel,
    hasOverlayPermission: Boolean,
    isAccessibilityEnabled: Boolean,
    onToggleFloating: (Boolean) -> Unit,
    onRequestOverlayPermission: () -> Unit,
    onRequestAccessibilityConsent: () -> Unit,
    modifier: Modifier = Modifier
) {
    val stats by viewModel.stats.collectAsStateWithLifecycle()
    val timerStatus by viewModel.timerStatus.collectAsStateWithLifecycle()
    val floatingEnabled by viewModel.floatingEnabled.collectAsStateWithLifecycle()

    var recentSaved by remember { mutableStateOf<CompletedSessionSummary?>(null) }

    LaunchedEffect(Unit) {
        viewModel.lastCompletedSession.collect { summary ->
            recentSaved = summary
            delay(3500L)
            if (recentSaved == summary) {
                recentSaved = null
            }
        }
    }

    val isRunning = timerStatus is TimerStatus.Running
    val currentElapsedMs = (timerStatus as? TimerStatus.Running)?.elapsedMs ?: 0L
    val pillActive = floatingEnabled && hasOverlayPermission

    val actionButtonColor by animateColorAsState(
        targetValue = if (isRunning) CoralDanger else MaterialTheme.colorScheme.primary,
        label = "timerButtonColor"
    )

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 20.dp, vertical = 16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(
                        text = "Question Timer",
                        style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.onBackground
                    )
                    Text(
                        text = "Track every second accurately",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                FilledTonalButton(
                    onClick = {
                        if (!hasOverlayPermission) {
                            onRequestOverlayPermission()
                        } else {
                            onToggleFloating(!pillActive)
                        }
                    },
                    shape = CircleShape,
                    contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Layers,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp),
                        tint = if (pillActive) EmeraldAccent else MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = if (pillActive) "Pill On" else "Pill Off",
                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold)
                    )
                }
            }
        }

        // Stopwatch Hero Card
        item {
            Surface(
                shape = RoundedCornerShape(24.dp),
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(
                    width = if (isRunning) 1.5.dp else 1.dp,
                    color = if (isRunning) CoralDanger.copy(alpha = 0.7f) else MaterialTheme.colorScheme.outline.copy(alpha = 0.7f)
                )
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(20.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Surface(
                            shape = CircleShape,
                            color = if (isRunning) CoralDanger else MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(8.dp)
                        ) {}
                        Text(
                            text = if (isRunning) "SOLVING IN PROGRESS" else "READY FOR NEXT QUESTION",
                            style = MaterialTheme.typography.labelMedium,
                            color = if (isRunning) CoralDanger else MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }

                    Spacer(modifier = Modifier.height(12.dp))

                    Text(
                        text = TimeFormatter.formatStopwatch(currentElapsedMs),
                        style = MaterialTheme.typography.displaySmall.copy(
                            fontFamily = FontFamily.Monospace,
                            fontWeight = FontWeight.Bold
                        ),
                        color = MaterialTheme.colorScheme.onSurface
                    )

                    AnimatedVisibility(visible = recentSaved != null && !isRunning) {
                        recentSaved?.let { saved ->
                            Surface(
                                modifier = Modifier.padding(top = 10.dp),
                                shape = CircleShape,
                                color = EmeraldAccent.copy(alpha = 0.14f)
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.CheckCircle,
                                        contentDescription = null,
                                        tint = EmeraldAccent,
                                        modifier = Modifier.size(14.dp)
                                    )
                                    Text(
                                        text = "Session #${saved.sessionNumber} saved • ${TimeFormatter.formatDurationReadable(saved.durationMs)}",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = EmeraldAccent
                                    )
                                }
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(16.dp))

                    Button(
                        onClick = viewModel::toggleQuickTimer,
                        colors = ButtonDefaults.buttonColors(containerColor = actionButtonColor),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                    ) {
                        Icon(
                            imageVector = if (isRunning) Icons.Rounded.Stop else Icons.Rounded.PlayArrow,
                            contentDescription = null,
                            modifier = Modifier.size(20.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = if (isRunning) "STOP & SAVE" else "START TIMER",
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold)
                        )
                    }
                }
            }
        }

        // Permission Setup Banner when needed
        if (!hasOverlayPermission || !isAccessibilityEnabled) {
            item {
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.25f))
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            modifier = Modifier.weight(1f),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Icon(
                                imageVector = if (!hasOverlayPermission) Icons.Rounded.Layers else Icons.Rounded.TouchApp,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary
                            )
                            Column {
                                Text(
                                    text = if (!hasOverlayPermission) "Enable Floating Button" else "Enable Tap-Anywhere Stop",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Text(
                                    text = if (!hasOverlayPermission) {
                                        "Use stopwatch over PDFs, Chrome & test apps"
                                    } else {
                                        "Auto-stop when tapping answers in other apps"
                                    },
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }

                        TextButton(
                            onClick = {
                                if (!hasOverlayPermission) onRequestOverlayPermission()
                                else onRequestAccessibilityConsent()
                            }
                        ) {
                            Text("Setup")
                        }
                    }
                }
            }
        }

        // Today's Section
        item {
            Text(
                text = "Today",
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onBackground
            )
            Spacer(modifier = Modifier.height(10.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                MetricCard(
                    title = "Today's Questions",
                    value = stats.todayQuestions.toString(),
                    icon = Icons.Rounded.Today,
                    accentColor = MaterialTheme.colorScheme.primary,
                    subtitle = if (stats.todayTotalTimeMs > 0) {
                        "Total ${TimeFormatter.formatDurationReadable(stats.todayTotalTimeMs)}"
                    } else {
                        "No attempts yet"
                    },
                    modifier = Modifier.weight(1f)
                )
                MetricCard(
                    title = "Today's Avg",
                    value = if (stats.todayQuestions > 0) {
                        TimeFormatter.formatDurationReadable(stats.todayAverageTimeMs)
                    } else {
                        "—"
                    },
                    icon = Icons.Rounded.AvTimer,
                    accentColor = MaterialTheme.colorScheme.secondary,
                    subtitle = "Per question",
                    modifier = Modifier.weight(1f)
                )
            }
        }

        // Overall Performance Section
        item {
            Text(
                text = "Overall Summary",
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onBackground
            )
            Spacer(modifier = Modifier.height(10.dp))
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    MetricCard(
                        title = "Total Questions",
                        value = stats.totalQuestions.toString(),
                        icon = Icons.Rounded.Quiz,
                        accentColor = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.weight(1f)
                    )
                    MetricCard(
                        title = "Total Time",
                        value = if (stats.totalTimeMs > 0) {
                            TimeFormatter.formatDurationReadable(stats.totalTimeMs)
                        } else {
                            "0s"
                        },
                        icon = Icons.Rounded.Schedule,
                        accentColor = MaterialTheme.colorScheme.secondary,
                        modifier = Modifier.weight(1f)
                    )
                }

                MetricCard(
                    title = "Average Time per Question",
                    value = if (stats.totalQuestions > 0) {
                        TimeFormatter.formatDurationReadable(stats.averageTimeMs)
                    } else {
                        "—"
                    },
                    icon = Icons.Rounded.AvTimer,
                    accentColor = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.fillMaxWidth()
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    MetricCard(
                        title = "Fastest",
                        value = stats.fastestTimeMs?.let { TimeFormatter.formatDurationReadable(it) } ?: "—",
                        icon = Icons.Rounded.Bolt,
                        accentColor = EmeraldAccent,
                        modifier = Modifier.weight(1f)
                    )
                    MetricCard(
                        title = "Slowest",
                        value = stats.slowestTimeMs?.let { TimeFormatter.formatDurationReadable(it) } ?: "—",
                        icon = Icons.Rounded.HourglassBottom,
                        accentColor = AmberAccent,
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }
    }
}
