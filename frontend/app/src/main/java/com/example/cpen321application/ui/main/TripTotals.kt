package com.example.cpen321application.ui.main

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.VerticalDivider
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.cpen321application.data.Trip
import com.example.cpen321application.data.TripLeg
import com.example.cpen321application.data.TripStatus
import com.example.cpen321application.ui.theme.tabular
import com.example.cpen321application.ui.theme.trailmixColors
import java.time.Duration
import java.util.Locale

private const val METERS_PER_KM = 1000.0

/**
 * The totals for a History period, from its completed trips only.
 */
internal data class TripTotals(
    val tripCount: Int,
    val costCents: Int,
    val fuelCents: Int,
    val parkingCents: Int,
    val fareCents: Int,
    val distanceByMode: Map<String, Long>,
    val durationByMode: Map<String, Long>,
    val waitingSeconds: Long,
    val savedVsDrivingCents: Int,
) {
    val distanceMeters: Long get() = distanceByMode.values.sum()

    // driving + transit + walking + waiting, so the parts always add up to it
    val durationSeconds: Long get() = durationByMode.values.sum() + waitingSeconds
}

/** Adds up the completed trips in [trips], since planned, active and cancelled ones weren't travelled. */
internal fun calculateTripTotals(trips: List<Trip>): TripTotals {
    val completed = trips.filter { it.status == TripStatus.COMPLETED }
    val legsByMode = completed.flatMap { it.legs }.groupBy { it.mode }
    return TripTotals(
        tripCount = completed.size,
        costCents = completed.sumOf { it.totalCostCents },
        fuelCents = completed.sumOf { it.fuelCents },
        parkingCents = completed.sumOf { it.parkingCents },
        fareCents = completed.sumOf { it.fareCents },
        distanceByMode = legsByMode.mapValues { (_, legs) -> legs.sumOf { it.distanceMeters.toLong() } },
        durationByMode = legsByMode.mapValues { (_, legs) -> legs.sumOf { it.durationSeconds.toLong() } },
        waitingSeconds = completed.sumOf { waitingSeconds(it.legs) },
        savedVsDrivingCents = completed.sumOf { trip ->
            trip.baselineDriveCostCents?.let { it - trip.totalCostCents } ?: 0
        },
    )
}

private fun waitingSeconds(legs: List<TripLeg>): Long = legs.zipWithNext { leg, next ->
    val arrived = leg.arriveAt
    val departs = next.departAt
    if (arrived == null || departs == null) 0L else Duration.between(arrived, departs).seconds.coerceAtLeast(0L)
}.sum()

/** Crisp 2×2 KPI summary grid for the period's completed trips. */
@Composable
internal fun TripTotalsHeader(trips: List<Trip>) {
    val totals = calculateTripTotals(trips)
    if (totals.tripCount == 0) {
        EmptyStateCard("No completed trips in this period.")
        return
    }
    val tm = MaterialTheme.trailmixColors
    val savingsColor = when {
        totals.savedVsDrivingCents > 0 -> tm.savings
        totals.savedVsDrivingCents < 0 -> MaterialTheme.colorScheme.error
        else -> MaterialTheme.colorScheme.onSurface
    }
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(Dp.Hairline, MaterialTheme.colorScheme.outlineVariant),
    ) {
        Column {
            val tripWord = if (totals.tripCount == 1) "trip" else "trips"
            Text(
                "Totals from ${totals.tripCount} completed $tripWord",
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
            )
            HorizontalDivider(thickness = Dp.Hairline, color = MaterialTheme.colorScheme.outlineVariant)
            Row(Modifier.fillMaxWidth().height(IntrinsicSize.Min)) {
                MetricCell(
                    label = "Cost",
                    value = formatCents(totals.costCents),
                    detail = "Fuel ${formatCents(totals.fuelCents)} \u00B7 Parking ${formatCents(totals.parkingCents)} \u00B7 Fares ${formatCents(totals.fareCents)}",
                    modifier = Modifier.weight(1f),
                )
                VerticalDivider(
                    modifier = Modifier.fillMaxHeight(),
                    thickness = Dp.Hairline,
                    color = MaterialTheme.colorScheme.outlineVariant,
                )
                MetricCell(
                    label = "Saved vs driving",
                    value = formatCents(totals.savedVsDrivingCents),
                    valueColor = savingsColor,
                    detail = if (totals.savedVsDrivingCents >= 0) "vs driving alone" else "more than driving",
                    modifier = Modifier.weight(1f),
                )
            }
            HorizontalDivider(thickness = Dp.Hairline, color = MaterialTheme.colorScheme.outlineVariant)
            Row(Modifier.fillMaxWidth().height(IntrinsicSize.Min)) {
                val waiting = "Waiting ${formatDuration(totals.waitingSeconds)}"
                MetricCell(
                    label = "Time",
                    value = formatDuration(totals.durationSeconds),
                    detail = (byMode(totals.durationByMode, ::formatDuration) + waiting).joinToString(" \u00B7 "),
                    modifier = Modifier.weight(1f),
                )
                VerticalDivider(
                    modifier = Modifier.fillMaxHeight(),
                    thickness = Dp.Hairline,
                    color = MaterialTheme.colorScheme.outlineVariant,
                )
                MetricCell(
                    label = "Distance",
                    value = formatKm(totals.distanceMeters),
                    detail = byMode(totals.distanceByMode, ::formatKm).joinToString(" \u00B7 ").ifEmpty { "\u2014" },
                    modifier = Modifier.weight(1f),
                )
            }
        }
    }
}

@Composable
private fun MetricCell(
    label: String,
    value: String,
    detail: String,
    modifier: Modifier = Modifier,
    valueColor: Color = MaterialTheme.colorScheme.onSurface,
) {
    Column(modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(3.dp)) {
        Text(label, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Text(value, style = MaterialTheme.typography.headlineSmall.tabular(), color = valueColor)
        Text(detail, style = MaterialTheme.typography.bodySmall.tabular(), color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

/** A small muted line of detail, like a History row's modes. */
@Composable
internal fun Detail(text: String) {
    Text(text, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
}

private fun byMode(amounts: Map<String, Long>, format: (Long) -> String) =
    amounts.toSortedMap().map { (mode, amount) -> "${mode.toModeLabel()} ${format(amount)}" }

internal fun formatKm(meters: Long) = String.format(Locale.getDefault(), "%.1f km", meters / METERS_PER_KM)
