package com.example.cpen321application.ui.main

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.cpen321application.data.RouteOption
import com.example.cpen321application.data.Trip
import com.example.cpen321application.data.TripStatus
import com.example.cpen321application.ui.planning.RoutePreview
import com.example.cpen321application.ui.theme.tabular
import com.example.cpen321application.ui.theme.trailmixColors
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.time.temporal.ChronoUnit
import java.util.Locale
import kotlin.math.abs

private const val CENTS_PER_DOLLAR = 100.0
private const val SECONDS_PER_MINUTE = 60
private const val MINUTES_PER_HOUR = 60

enum class TripHistoryPeriod(val label: String, val days: Long?) {
    LAST_14_DAYS("Last 14 days", 14),
    LAST_30_DAYS("Last 30 days", 30),
    ALL_TIME("All time", null),
}

enum class TripHistorySort(val label: String) {
    NEWEST("Newest"),
    LOWEST_COST("Lowest cost"),
    HIGHEST_COST("Highest cost"),
}

internal fun filterTrips(
    trips: List<Trip>,
    period: TripHistoryPeriod,
    now: Instant = Instant.now(),
): List<Trip> {
    val days = period.days ?: return trips
    val cutoff = now.minus(days, ChronoUnit.DAYS)
    return trips.filter { trip -> trip.tripDate.toInstantOrNull()?.isBefore(cutoff) == false }
}

internal fun sortTrips(trips: List<Trip>, sort: TripHistorySort): List<Trip> = when (sort) {
    TripHistorySort.NEWEST -> trips.sortedByDescending { it.tripDate.toInstantOrNull() ?: Instant.MIN }
    TripHistorySort.LOWEST_COST -> trips.sortedBy { it.totalCostCents }
    TripHistorySort.HIGHEST_COST -> trips.sortedByDescending { it.totalCostCents }
}

/** Formats a duration for the History tab, like "1h 5m" or "12 min". */
internal fun formatDuration(seconds: Long): String {
    val minutes = seconds / SECONDS_PER_MINUTE
    val hours = minutes / MINUTES_PER_HOUR
    return if (hours > 0) "${hours}h ${minutes % MINUTES_PER_HOUR}m" else "$minutes min"
}

/** Formats cents as dollars for the History tab, like "$3.40", or "-$1.20" when negative. */
internal fun formatCents(cents: Int): String =
    String.format(Locale.getDefault(), "%s$%.2f", if (cents < 0) "-" else "", abs(cents) / CENTS_PER_DOLLAR)

private fun String.toInstantOrNull(): Instant? = try {
    Instant.parse(this)
} catch (_: RuntimeException) {
    null
}

/** The two views of the History tab, both built from the same saved trips. */
enum class HistoryView(val label: String) {
    TRIPS("Trip history"),
    INSIGHTS("Commute insights"),
}

/**
 * The History tab: the user's saved trips, or commute insights computed from them.
 */
@Composable
fun TripHistoryScreen(viewModel: TripHistoryViewModel, onPlanAgain: (RouteOption) -> Unit, onUnauthorized: () -> Unit) {
    var view by rememberSaveable { mutableStateOf(HistoryView.TRIPS) }
    var historyPeriod by rememberSaveable { mutableStateOf(TripHistoryPeriod.LAST_14_DAYS) }
    var insightsPeriod by rememberSaveable { mutableStateOf(TripHistoryPeriod.LAST_14_DAYS) }
    var historySort by rememberSaveable { mutableStateOf(TripHistorySort.NEWEST) }
    var previewId by rememberSaveable { mutableStateOf<String?>(null) }
    LaunchedEffect(viewModel) { viewModel.load(onUnauthorized) }

    val previewing = viewModel.trips?.find { it.id == previewId }
    val route = previewing?.route
    if (route != null) {
        BackHandler { previewId = null }
        RoutePreview(
            route, previewing.arriveBy,
            label = if (previewing.status == TripStatus.CANCELLED) "Planned route" else null,
            onBack = { previewId = null },
            endLocation = previewing.cancellationProgress?.endLocation,
        ) {
            Button(
                onClick = { onPlanAgain(route) },
                shape = CircleShape,
                modifier = Modifier.weight(1f).height(48.dp),
            ) { Text("Plan again") }
        }
        return
    }
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp, vertical = 20.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        Text(
            "History",
            style = MaterialTheme.typography.headlineMedium,
            color = MaterialTheme.colorScheme.onSurface,
        )
        HistorySegmentedSwitch(selected = view, onSelect = { view = it })
        when (view) {
            HistoryView.TRIPS -> TripHistoryContent(
                viewModel = viewModel,
                options = HistoryOptions(historyPeriod, historySort, { historyPeriod = it }, { historySort = it }),
                onOpen = { previewId = it.id },
                onUnauthorized = onUnauthorized,
            )
            HistoryView.INSIGHTS ->
                CommuteInsightsContent(viewModel, insightsPeriod, { insightsPeriod = it }, onUnauthorized)
        }
    }
}

@Composable
private fun HistorySegmentedSwitch(selected: HistoryView, onSelect: (HistoryView) -> Unit) {
    val haptics = LocalHapticFeedback.current
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.surfaceContainer,
    ) {
        Row(Modifier.padding(4.dp), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
            HistoryView.entries.forEach { option ->
                val isSelected = option == selected
                Surface(
                    onClick = {
                        if (!isSelected) {
                            haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            onSelect(option)
                        }
                    },
                    modifier = Modifier.weight(1f),
                    shape = RoundedCornerShape(10.dp),
                    color = if (isSelected) MaterialTheme.colorScheme.surface else androidx.compose.ui.graphics.Color.Transparent,
                    shadowElevation = if (isSelected) 1.dp else 0.dp,
                    border = if (isSelected) BorderStroke(Dp.Hairline, MaterialTheme.colorScheme.outlineVariant) else null,
                ) {
                    Box(Modifier.padding(vertical = 10.dp), contentAlignment = Alignment.Center) {
                        Text(
                            option.label,
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Medium,
                            color = if (isSelected) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }
        }
    }
}

/** Shared calm outlined filter pill for History and Insights dropdown triggers. */
@Composable
internal fun FilterDropdownPill(label: String, onClick: () -> Unit) {
    Surface(
        onClick = onClick,
        shape = CircleShape,
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
    ) {
        Row(
            modifier = Modifier.padding(start = 14.dp, end = 10.dp, top = 9.dp, bottom = 9.dp),
            horizontalArrangement = Arrangement.spacedBy(4.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                label,
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.Medium,
                color = MaterialTheme.colorScheme.onSurface,
            )
            Icon(
                Icons.Filled.KeyboardArrowDown,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(18.dp),
            )
        }
    }
}

@Composable
internal fun EmptyStateCard(message: String) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(Dp.Hairline, MaterialTheme.colorScheme.outlineVariant),
    ) {
        Box(Modifier.padding(horizontal = 20.dp, vertical = 28.dp), contentAlignment = Alignment.Center) {
            Text(
                message,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

/** Shows the trip messages ("Saved to History", "Trip started") in a snackbar, wherever the user is. */
@Composable
internal fun rememberTripSnackbar(viewModel: TripHistoryViewModel): SnackbarHostState {
    val snackbar = remember { SnackbarHostState() }
    LaunchedEffect(viewModel.message) {
        viewModel.message?.let {
            snackbar.showSnackbar(it)
            viewModel.messageShown()
        }
    }
    return snackbar
}

/** Asks "End your current trip?" when the user starts a trip, from Trip Preview or History, while another one is active. */
@Composable
fun EndActiveTripDialog(viewModel: TripHistoryViewModel, onUnauthorized: () -> Unit) {
    if (!viewModel.isConfirmingEndActive) return
    AlertDialog(
        onDismissRequest = viewModel::keepActive,
        title = { Text("End your current trip?") },
        text = { Text("Your active trip will be cancelled, so it won't count in your totals.") },
        confirmButton = {
            TextButton(onClick = { viewModel.endActiveAndStart(onUnauthorized) }) { Text("End and start") }
        },
        dismissButton = { TextButton(onClick = viewModel::keepActive) { Text("Keep current trip") } },
    )
}

/** The trip list's date range and sort, and how to change them. */
private class HistoryOptions(
    val period: TripHistoryPeriod,
    val sort: TripHistorySort,
    val onPeriod: (TripHistoryPeriod) -> Unit,
    val onSort: (TripHistorySort) -> Unit,
)

@Composable
private fun TripHistoryContent(
    viewModel: TripHistoryViewModel,
    options: HistoryOptions,
    onOpen: (Trip) -> Unit,
    onUnauthorized: () -> Unit,
) {
    TripHistoryOptionsMenu(options.period, options.sort, options.onPeriod, options.onSort)
    val inPeriod = filterTrips(viewModel.trips.orEmpty(), options.period)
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
        viewModel.trips.isNullOrEmpty() -> EmptyStateCard("No trips yet.")
        inPeriod.isEmpty() -> EmptyStateCard("No trips in this period.")
        else -> {
            TripTotalsHeader(inPeriod)
            val sorted = sortTrips(inPeriod, options.sort)
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(18.dp),
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(Dp.Hairline, MaterialTheme.colorScheme.outlineVariant),
            ) {
                Column {
                    sorted.forEachIndexed { index, trip ->
                        if (index > 0) {
                            HorizontalDivider(
                                modifier = Modifier.padding(horizontal = 16.dp),
                                thickness = Dp.Hairline,
                                color = MaterialTheme.colorScheme.outlineVariant,
                            )
                        }
                        TripHistoryRow(trip, viewModel, onOpen, onUnauthorized)
                    }
                }
            }
        }
    }
}

@Composable
private fun TripHistoryOptionsMenu(
    selectedPeriod: TripHistoryPeriod,
    selectedSort: TripHistorySort,
    onPeriodSelected: (TripHistoryPeriod) -> Unit,
    onSortSelected: (TripHistorySort) -> Unit,
) {
    var expanded by rememberSaveable { mutableStateOf(false) }
    Box {
        FilterDropdownPill("${selectedPeriod.label} \u00B7 ${selectedSort.label}") { expanded = true }
        DropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
            DropdownMenuItem(text = { Text("Date range", style = MaterialTheme.typography.labelMedium) }, onClick = {}, enabled = false)
            TripHistoryPeriod.entries.forEach { period ->
                DropdownMenuItem(
                    text = { Text(if (period == selectedPeriod) "\u2713 ${period.label}" else period.label) },
                    onClick = {
                        onPeriodSelected(period)
                        expanded = false
                    },
                )
            }
            HorizontalDivider(thickness = Dp.Hairline, color = MaterialTheme.colorScheme.outlineVariant)
            DropdownMenuItem(text = { Text("Sort by", style = MaterialTheme.typography.labelMedium) }, onClick = {}, enabled = false)
            TripHistorySort.entries.forEach { sort ->
                DropdownMenuItem(
                    text = { Text(if (sort == selectedSort) "\u2713 ${sort.label}" else sort.label) },
                    onClick = {
                        onSortSelected(sort)
                        expanded = false
                    },
                )
            }
        }
    }
}

// Glanceable trip row: left has route, date & modes; right has aligned tabular cost, duration & status pill
@Composable
private fun TripHistoryRow(trip: Trip, viewModel: TripHistoryViewModel, onOpen: (Trip) -> Unit, onUnauthorized: () -> Unit) {
    val tap = if (trip.route != null) Modifier.clickable { onOpen(trip) } else Modifier
    Column(
        verticalArrangement = Arrangement.spacedBy(8.dp),
        modifier = Modifier.fillMaxWidth().then(tap).padding(16.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.Top,
        ) {
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                Text(
                    "${trip.origin.label} to ${trip.destination.label}",
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    formatTripDate(trip.tripDate),
                    style = MaterialTheme.typography.bodySmall.tabular(),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Detail(modeStrip(trip))
                trip.route?.transferPoints?.firstOrNull()?.let { Detail("Park at ${it.label}") }
            }
            Column(
                horizontalAlignment = Alignment.End,
                verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                val cancelled = remember(trip) { cancelledTripSummary(trip) }
                val plannedPrefix = if (trip.cancellationProgress != null && cancelled == null) "Planned " else ""
                Text(
                    cancelled?.let { "Est. ${formatCents(it.costCents)}" } ?: (plannedPrefix + formatCents(trip.totalCostCents)),
                    style = MaterialTheme.typography.titleMedium.tabular(),
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface,
                )
                Text(
                    cancelled?.let { formatDuration(it.durationSeconds) } ?: (plannedPrefix + formatDuration(trip.totalDurationSeconds.toLong())),
                    style = MaterialTheme.typography.bodySmall.tabular(),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                cancelled?.let {
                    Text(
                        "Est. ${formatKm(it.distanceMeters)}",
                        style = MaterialTheme.typography.bodySmall.tabular(),
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                StatusChip(trip.status)
            }
        }
        TripActions(trip, viewModel, onUnauthorized)
    }
}

// Start and Delete on a planned trip, nothing on others (the active one is ended in Navigation)
@Composable
private fun TripActions(trip: Trip, viewModel: TripHistoryViewModel, onUnauthorized: () -> Unit) {
    if (trip.status != TripStatus.PLANNED) return
    val enabled = !viewModel.isChanging
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
        Button(
            onClick = { viewModel.startPlanned(trip, onUnauthorized) },
            enabled = enabled,
            shape = CircleShape,
            contentPadding = PaddingValues(horizontal = 18.dp, vertical = 8.dp),
        ) { Text("Start") }
        TextButton(onClick = { viewModel.delete(trip, onUnauthorized) }, enabled = enabled) {
            Text("Delete", color = MaterialTheme.colorScheme.error)
        }
    }
}

/** The modes a trip takes in order, like "Driving → Walking → Transit". */
internal fun modeStrip(trip: Trip): String = trip.legs.joinToString(" \u2192 ") { it.mode.toModeLabel() }

// Semantic status pill: soft pine for Completed, cobalt for Planned, amber for Active, warm stone for Cancelled
@Composable
private fun StatusChip(status: TripStatus) {
    val tm = MaterialTheme.trailmixColors
    val (bg, fg) = when (status) {
        TripStatus.COMPLETED -> tm.savingsContainer to tm.onSavingsContainer
        TripStatus.PLANNED -> tm.driveContainer to tm.onDriveContainer
        TripStatus.ACTIVE -> tm.warningContainer to tm.onWarningContainer
        TripStatus.CANCELLED -> MaterialTheme.colorScheme.surfaceContainer to MaterialTheme.colorScheme.onSurfaceVariant
    }
    Surface(shape = CircleShape, color = bg) {
        Text(
            status.name.lowercase(Locale.getDefault()).replaceFirstChar { it.titlecase(Locale.getDefault()) },
            Modifier.padding(horizontal = 8.dp, vertical = 2.5.dp),
            style = MaterialTheme.typography.labelSmall,
            color = fg,
        )
    }
}

private fun formatTripDate(value: String): String = try {
    DateTimeFormatter.ofPattern("MMM d, yyyy \u00B7 h:mm a", Locale.getDefault())
        .withZone(ZoneId.systemDefault())
        .format(Instant.parse(value))
} catch (_: RuntimeException) {
    value
}
