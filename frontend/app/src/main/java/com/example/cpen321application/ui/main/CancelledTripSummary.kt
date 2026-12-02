package com.example.cpen321application.ui.main

import com.example.cpen321application.data.Trip
import com.example.cpen321application.data.TripStatus
import com.example.cpen321application.ui.navigation.lineLength
import com.example.cpen321application.ui.navigation.linePosition
import com.example.cpen321application.ui.planning.legPoints
import java.time.Duration
import kotlin.math.roundToInt
import kotlin.math.roundToLong

/** What a trip cancelled part-way is estimated to have covered. [durationSeconds] is real when both times were saved. */
internal data class CancelledTripSummary(val costCents: Int, val distanceMeters: Long, val durationSeconds: Long)

/**
 * Estimates what [trip] covered before it was cancelled: its legs before the current one in full, plus the share of the
 * current leg that the last known location is along it. `null` when the trip has no saved progress or planned route
 * (trips saved before CP2), so the planned figures stay.
 */
internal fun cancelledTripSummary(trip: Trip): CancelledTripSummary? {
    val progress = trip.cancellationProgress ?: return null
    val legs = trip.route?.legs ?: return null
    val done = legs.take(progress.currentLegIndex)
    val current = legs.getOrNull(progress.currentLegIndex)
    val share = current?.let { leg ->
        val points = legPoints(leg)
        val length = lineLength(points)
        val along = progress.endLocation?.let { linePosition(points, it)?.alongMetres }
        if (along == null || length <= 0.0) 0.0 else (along / length).coerceIn(0.0, 1.0)
    } ?: 0.0
    val start = trip.actualStart
    val end = trip.actualEnd
    val elapsed = if (start != null && end != null) Duration.between(start, end).seconds.coerceAtLeast(0) else null
    return CancelledTripSummary(
        costCents = (done.sumOf { it.costCents } + share * (current?.costCents ?: 0)).roundToInt(),
        distanceMeters = (done.sumOf { it.distanceMeters.toLong() } + share * (current?.distanceMeters ?: 0)).roundToLong(),
        durationSeconds = elapsed ?: (done.sumOf { it.durationSeconds.toLong() } + share * (current?.durationSeconds ?: 0)).roundToLong(),
    )
}

/** The trips in a period that were ended early with saved progress, and what they're estimated to have covered. */
internal data class EndedEarlyTotals(val tripCount: Int, val costCents: Int, val distanceMeters: Long)

internal fun endedEarlyTotals(trips: List<Trip>): EndedEarlyTotals? {
    val summaries = trips.filter { it.status == TripStatus.CANCELLED }.mapNotNull(::cancelledTripSummary)
    if (summaries.isEmpty()) return null
    return EndedEarlyTotals(summaries.size, summaries.sumOf { it.costCents }, summaries.sumOf { it.distanceMeters })
}
