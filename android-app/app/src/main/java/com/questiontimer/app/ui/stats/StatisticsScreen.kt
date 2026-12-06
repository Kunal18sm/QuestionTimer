package com.questiontimer.app.ui.stats

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AvTimer
import androidx.compose.material.icons.rounded.Quiz
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.questiontimer.app.model.StatsPeriod
import com.questiontimer.app.ui.components.CleanBarChart
import com.questiontimer.app.ui.components.CleanTrendLineChart
import com.questiontimer.app.ui.components.MetricCard
import com.questiontimer.app.ui.theme.EmeraldAccent
import com.questiontimer.app.util.TimeFormatter

@Composable
fun StatisticsScreen(
    viewModel: StatisticsViewModel,
    modifier: Modifier = Modifier
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 20.dp, vertical = 16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item {
            Column {
                Text(
                    text = "Statistics",
                    style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold),
                    color = MaterialTheme.colorScheme.onBackground
                )
                Text(
                    text = "Performance insights & solving speed trends",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        // Period Segmented Selector
        item {
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = MaterialTheme.colorScheme.surfaceVariant,
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(4.dp),
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    StatsPeriod.entries.forEach { period ->
                        val selected = state.selectedPeriod == period
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = if (selected) MaterialTheme.colorScheme.surface else MaterialTheme.colorScheme.surfaceVariant,
                            modifier = Modifier
                                .weight(1f)
                                .clickable { viewModel.selectPeriod(period) }
                        ) {
                            Text(
                                text = period.label,
                                style = MaterialTheme.typography.labelMedium.copy(
                                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
                                ),
                                color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                                textAlign = TextAlign.Center,
                                modifier = Modifier.padding(vertical = 10.dp)
                            )
                        }
                    }
                }
            }
        }

        // Summary Strip
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                MetricCard(
                    title = "Questions",
                    value = state.totalQuestions.toString(),
                    icon = Icons.Rounded.Quiz,
                    modifier = Modifier.weight(1f)
                )
                MetricCard(
                    title = "Avg Speed",
                    value = if (state.totalQuestions > 0) {
                        TimeFormatter.formatDurationReadable(state.averageTimeMs)
                    } else {
                        "—"
                    },
                    icon = Icons.Rounded.AvTimer,
                    accentColor = EmeraldAccent,
                    modifier = Modifier.weight(1f)
                )
                MetricCard(
                    title = "Total Time",
                    value = if (state.totalTimeMs > 0) {
                        TimeFormatter.formatDurationReadable(state.totalTimeMs)
                    } else {
                        "0s"
                    },
                    icon = Icons.Rounded.Schedule,
                    accentColor = MaterialTheme.colorScheme.secondary,
                    modifier = Modifier.weight(1f)
                )
            }
        }

        // Questions Solved Bar Chart
        item {
            ChartCard(
                title = "${state.selectedPeriod.label} Questions Solved",
                subtitle = "Number of questions completed"
            ) {
                CleanBarChart(
                    buckets = state.periodBuckets,
                    valueSelector = { it.questionCount.toFloat() },
                    valueFormatter = { it.questionCount.toString() },
                    barColor = MaterialTheme.colorScheme.primary
                )
            }
        }

        // Average Solving Time Bar Chart
        item {
            ChartCard(
                title = "${state.selectedPeriod.label} Average Time",
                subtitle = "Average seconds per question"
            ) {
                CleanBarChart(
                    buckets = state.periodBuckets,
                    valueSelector = { (it.averageTimeMs / 1000f) },
                    valueFormatter = { "${(it.averageTimeMs / 1000f).toInt()}s" },
                    barColor = EmeraldAccent
                )
            }
        }

        // Trend Over Recent Questions
        item {
            ChartCard(
                title = "Recent Time Trend",
                subtitle = "Last ${state.recentTrend.size} questions vs overall average"
            ) {
                CleanTrendLineChart(
                    points = state.recentTrend,
                    averageMs = state.averageTimeMs,
                    lineColor = MaterialTheme.colorScheme.secondary,
                    avgLineColor = MaterialTheme.colorScheme.primary
                )
            }
        }
    }
}

@Composable
private fun ChartCard(
    title: String,
    subtitle: String,
    content: @Composable () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.65f)),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(
                        text = title,
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = subtitle,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
            Spacer(modifier = Modifier.height(14.dp))
            content()
        }
    }
}
