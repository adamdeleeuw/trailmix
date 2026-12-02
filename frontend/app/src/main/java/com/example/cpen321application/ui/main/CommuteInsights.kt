package com.example.cpen321application.ui.main

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.cpen321application.data.Trip
import com.example.cpen321application.data.TripStatus
import com.example.cpen321application.ui.theme.tabular
import com.example.cpen321application.ui.theme.trailmixColors
import java.util.Locale

internal data class CommuteInsightSummary(
    val tripCount: Int,
    val averageDurationSeconds: Int,
    val averageCostCents: Int,
    val durationByMode: Map<String, Long>,
) {
    val totalModeDurationSeconds: Long get() = durationByMode.values.sum()
}

internal fun calculateCommuteInsights(trips: List<Trip>): CommuteInsightSummary {
    val durationsByMode = mutableMapOf<String, Long>()
    trips.forEach { trip ->
        trip.legs.forEach { leg ->
            durationsByMode[leg.mode] = (durationsByMode[leg.mode] ?: 0L) + leg.durationSeconds
        }
    }
    return CommuteInsightSummary(
        tripCount = trips.size,
        averageDurationSeconds = if (trips.isEmpty()) 0 else trips.sumOf { it.totalDurationSeconds } / trips.size,
        averageCostCents = if (trips.isEmpty()) 0 else trips.sumOf { it.totalCostCents } / trips.size,
        durationByMode = durationsByMode,
    )
}

internal fun modePercentages(durationByMode: Map<String, Long>): Map<String, Int> {
    val total = durationByMode.values.sum()
    if (total <= 0L) return durationByMode.keys.associateWith { 0 }

    val exactPercentages = durationByMode.mapValues { (_, seconds) -> seconds * 100.0 / total }
    val percentages = exactPercentages.mapValues { (_, percentage) -> kotlin.math.floor(percentage).toInt() }.toMutableMap()
    val pointsLeft = 100 - percentages.values.sum()
    exactPercentages.entries
        .sortedByDescending { it.value - kotlin.math.floor(it.value) }
        .take(pointsLeft)
        .forEach { entry -> percentages[entry.key] = percentages.getValue(entry.key) + 1 }
    return percentages
}

@Composable
internal fun CommuteInsightsContent(
    viewModel: TripHistoryViewModel,
    selectedPeriod: TripHistoryPeriod,
    onPeriodSelected: (TripHistoryPeriod) -> Unit,
    onUnauthorized: () -> Unit,
) {
    PeriodMenu(selectedPeriod, onPeriodSelected)
    when {
        viewModel.isLoading -> Box(Modifier.fillMaxWidth().padding(vertical = 32.dp), contentAlignment = Alignment.Center) {
            CircularProgressIndicator()
        }
        viewModel.loadError != null -> Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(18.dp),
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(Dp.Hairline, MaterialTheme.colorScheme.outlineVariant),
        ) {
            Column(Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(viewModel.loadError!!, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodyMedium)
                Button(onClick = { viewModel.load(onUnauthorized) }, shape = CircleShape) { Text("Retry") }
            }
        }
        else -> {
            // planned, active and cancelled trips weren't travelled, so they'd skew the averages
            val inPeriod = filterTrips(viewModel.trips.orEmpty(), selectedPeriod)
            val trips = inPeriod.filter { it.status == TripStatus.COMPLETED }
            if (trips.isEmpty()) {
                EmptyStateCard("No completed trips in this period.")
            } else {
                val summary = calculateCommuteInsights(trips)
                Text(
                    "Based on ${summary.tripCount} ${if (summary.tripCount == 1) "trip" else "trips"}",
                    style = MaterialTheme.typography.bodySmall.tabular(),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    InsightStatCard(
                        label = "Average time",
                        value = formatDuration(summary.averageDurationSeconds.toLong()),
                        modifier = Modifier.weight(1f),
                    )
                    InsightStatCard(
                        label = "Average cost",
                        value = formatCents(summary.averageCostCents),
                        modifier = Modifier.weight(1f),
                    )
                }
                if (summary.totalModeDurationSeconds > 0L) {
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(18.dp),
                        color = MaterialTheme.colorScheme.surface,
                        border = BorderStroke(Dp.Hairline, MaterialTheme.colorScheme.outlineVariant),
                    ) {
                        Column(Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
                            Text(
                                "Time by transportation",
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.onSurface,
                            )
                            ModeTimeDonutChart(summary)
                        }
                    }
                }
            }
            endedEarlyTotals(inPeriod)?.let { EndedEarlyCard(it) }
        }
    }
}

// kept apart from the averages above, since a trip ended early would look like a very short, cheap commute
@Composable
private fun EndedEarlyCard(totals: EndedEarlyTotals) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(Dp.Hairline, MaterialTheme.colorScheme.outlineVariant),
    ) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text("Ended early", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Text(
                "${totals.tripCount} ${if (totals.tripCount == 1) "trip" else "trips"}",
                style = MaterialTheme.typography.headlineSmall.tabular(),
                color = MaterialTheme.colorScheme.onSurface,
            )
            Text(
                "Est. ${formatKm(totals.distanceMeters)} and ${formatCents(totals.costCents)} before ending, not counted above",
                style = MaterialTheme.typography.bodySmall.tabular(),
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
private fun InsightStatCard(label: String, value: String, modifier: Modifier = Modifier) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(Dp.Hairline, MaterialTheme.colorScheme.outlineVariant),
    ) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(label, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Text(value, style = MaterialTheme.typography.headlineSmall.tabular(), color = MaterialTheme.colorScheme.onSurface)
        }
    }
}

@Composable
private fun PeriodMenu(selectedPeriod: TripHistoryPeriod, onPeriodSelected: (TripHistoryPeriod) -> Unit) {
    var expanded by rememberSaveable { mutableStateOf(false) }
    Box {
        FilterDropdownPill(selectedPeriod.label) { expanded = true }
        DropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
            TripHistoryPeriod.entries.forEach { period ->
                DropdownMenuItem(
                    text = { Text(if (period == selectedPeriod) "\u2713 ${period.label}" else period.label) },
                    onClick = {
                        onPeriodSelected(period)
                        expanded = false
                    },
                )
            }
        }
    }
}

@Composable
private fun modeSemanticColor(mode: String): Color {
    val tm = MaterialTheme.trailmixColors
    return when (mode) {
        "DRIVE" -> tm.drive
        "TRANSIT" -> tm.transitFallback
        "BICYCLE" -> tm.bicycle
        "WALK" -> tm.walk
        else -> MaterialTheme.colorScheme.secondary
    }
}

// Refined thick-ring donut chart with unified semantic mode colours and dominant share centred inside
@Composable
private fun ModeTimeDonutChart(summary: CommuteInsightSummary) {
    val sorted = summary.durationByMode.entries.sortedByDescending { it.value }
    val percentages = modePercentages(summary.durationByMode)
    val colors = sorted.associate { (mode, _) -> mode to modeSemanticColor(mode) }
    val dominant = sorted.firstOrNull()
    val gapDegrees = if (sorted.size > 1) 3f else 0f

    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(20.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            modifier = Modifier.weight(1f).aspectRatio(1f),
            contentAlignment = Alignment.Center,
        ) {
            Canvas(Modifier.fillMaxWidth().aspectRatio(1f).padding(12.dp)) {
                val stroke = Stroke(width = 20.dp.toPx(), cap = StrokeCap.Butt)
                var startAngle = -90f
                sorted.forEach { (mode, seconds) ->
                    val rawSweep = 360f * seconds / summary.totalModeDurationSeconds
                    val sweep = (rawSweep - gapDegrees).coerceAtLeast(1f)
                    drawArc(
                        color = colors.getValue(mode),
                        startAngle = startAngle + gapDegrees / 2f,
                        sweepAngle = sweep,
                        useCenter = false,
                        style = stroke,
                    )
                    startAngle += rawSweep
                }
            }
            if (dominant != null) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        "${percentages.getValue(dominant.key)}%",
                        style = MaterialTheme.typography.headlineSmall.tabular(),
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                    Text(
                        dominant.key.toModeLabel(),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        }
        Column(Modifier.weight(1.1f), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            sorted.forEach { (mode, _) ->
                val pct = percentages.getValue(mode)
                val color = colors.getValue(mode)
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Row(
                        Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                            Box(Modifier.size(9.dp).background(color, CircleShape))
                            Text(
                                mode.toModeLabel(),
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.Medium,
                                color = MaterialTheme.colorScheme.onSurface,
                            )
                        }
                        Text(
                            "$pct%",
                            style = MaterialTheme.typography.labelLarge.tabular(),
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                    }
                    Box(
                        Modifier
                            .fillMaxWidth()
                            .height(4.dp)
                            .clip(CircleShape)
                            .background(MaterialTheme.colorScheme.surfaceContainer),
                    ) {
                        Box(
                            Modifier
                                .fillMaxWidth((pct / 100f).coerceIn(0.03f, 1f))
                                .height(4.dp)
                                .clip(CircleShape)
                                .background(color),
                        )
                    }
                }
            }
        }
    }
}

/** Names a leg mode for the History tab, like "Driving" for DRIVE. */
internal fun String.toModeLabel() = when (this) {
    "DRIVE" -> "Driving"
    "TRANSIT" -> "Transit"
    "WALK" -> "Walking"
    "BICYCLE" -> "Cycling"
    else -> replaceFirstChar { it.titlecase(Locale.getDefault()) }
}
