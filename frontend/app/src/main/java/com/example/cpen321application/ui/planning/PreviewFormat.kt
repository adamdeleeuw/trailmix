package com.example.cpen321application.ui.planning

import com.example.cpen321application.data.PlanLeg
import com.example.cpen321application.data.RouteOption
import com.example.cpen321application.data.TripMode
import com.google.android.gms.maps.model.LatLng
import java.time.Instant
import java.time.ZoneId

/*
 * The text of Trip Preview's summary and timeline, kept out of the composables so it
 * can be unit tested.
 */

private const val METRES_PER_KM = 1000.0

/** The leg after [index] that isn't a walk, skipping the walks between (e.g. bike → walk → transit), or `null`. */
fun nextRide(legs: List<PlanLeg>, index: Int): PlanLeg? = legs.drop(index + 1).firstOrNull { it.mode != TripMode.WALK }

/**
 * Whether the bike comes along on transit: a bike leg both before and after a transit leg, so it rides the bus rack
 * or the train instead of being locked at the stop. Worked out from the legs, so saved trips show it too.
 */
fun carriesBikeOnTransit(route: RouteOption): Boolean {
    val firstBike = route.legs.indexOfFirst { it.mode == TripMode.BICYCLE }
    val lastBike = route.legs.indexOfLast { it.mode == TripMode.BICYCLE }
    return firstBike in 0 until lastBike && route.legs.subList(firstBike, lastBike).any { it.mode == TripMode.TRANSIT }
}

/**
 * The note for a trip that brings the bike on transit: TransLink doesn't promise space for it
 * (https://www.translink.ca/rider-guide/bike-and-ride-on-transit/bikes-on-transit, checked 2026-11-29). `null` otherwise.
 */
fun bikeOnTransitNote(route: RouteOption): String? = if (carriesBikeOnTransit(route)) BIKE_SPACE_NOTE else null

const val BIKE_SPACE_NOTE = "Bike space isn't guaranteed: bus racks hold 2 bikes, and SkyTrain and SeaBus limit bikes at busy times."

/** What kind of step a timeline row is, which sets its icon. */
enum class RowKind { LEAVE, DRIVE, BICYCLE, BICYCLE_TRANSFER, PARK, WALK, BOARD, ALIGHT, ARRIVE }

/**
 * One row of the Trip Preview timeline.
 *
 * @property at Where the row happens, so tapping it can pan the map there.
 * @property colour A transit line's "#RRGGBB" colour, for board and get-off rows.
 */
data class TimelineRow(
    val kind: RowKind,
    val title: String,
    val detail: String?,
    val time: String?,
    val at: LatLng,
    val colour: String? = null,
    val endAt: LatLng? = null,
)

/**
 * The trip top to bottom: leave, each leg (drive, park, walk, board, get off), arrive.
 * A park row follows a drive that hands off to another mode. Where a bike meets transit (walks between skipped),
 * a row says what happens to it: locked and picked up again, or, when it comes along ([carriesBikeOnTransit]),
 * put on the rack or brought aboard and taken off.
 */
fun timelineRows(route: RouteOption, arriveBy: Instant?, zone: ZoneId = ZoneId.systemDefault()): List<TimelineRow> {
    val legs = route.legs
    if (legs.isEmpty()) return emptyList()
    val bikeAboard = carriesBikeOnTransit(route)
    val rows = mutableListOf(
        TimelineRow(RowKind.LEAVE, "Leave ${legs.first().from.label}", null, clockText(route.leaveAt, zone), legs.first().from.location),
    )
    legs.forEachIndexed { i, leg ->
        when (leg.mode) {
            TripMode.DRIVE -> {
                // the leg's cost also holds parking, so fuel comes from the route's breakdown (CP2 routes drive once)
                val fuel = route.costBreakdown.fuelCents
                val detail = "${minutes(leg.durationSeconds)} min · ${kmText(leg.distanceMeters)} · ${costText(fuel)} fuel"
                rows += TimelineRow(RowKind.DRIVE, "Drive to ${leg.to.label}", detail, null, leg.from.location)
                if (i < legs.lastIndex) rows += TimelineRow(RowKind.PARK, "Park at ${leg.to.label}", parkingText(route), clockText(leg.arriveAt, zone), leg.to.location)
            }
            TripMode.BICYCLE -> {
                val detail = "${minutes(leg.durationSeconds)} min · ${kmText(leg.distanceMeters)}"
                rows += TimelineRow(
                    RowKind.BICYCLE,
                    "Bike to ${leg.to.label}",
                    detail,
                    null,
                    leg.from.location,
                    endAt = leg.to.location,
                )
                if (nextRide(legs, i)?.mode == TripMode.TRANSIT) {
                    val title = if (bikeAboard) "Put bike on rack / bring bike aboard at ${leg.to.label}" else "Lock bike at ${leg.to.label}"
                    rows += TimelineRow(RowKind.BICYCLE_TRANSFER, title, null, clockText(leg.arriveAt, zone), leg.to.location)
                }
            }
            TripMode.WALK -> {
                val destination = leg.to.label.takeIf { it.isNotBlank() && it != "Transit connection" }
                val detail = "${minutes(leg.durationSeconds)} min · ${kmText(leg.distanceMeters)}"
                rows += TimelineRow(
                    RowKind.WALK,
                    destination?.let { "Walk to $it" } ?: "Walk · $detail",
                    detail.takeIf { destination != null },
                    null,
                    leg.from.location,
                )
            }
            TripMode.TRANSIT -> rows += transitRows(legs, i, bikeAboard, zone)
        }
    }
    val arrival = lateText(route, arriveBy, zone) ?: punctualityText(route, arriveBy)
    rows += TimelineRow(RowKind.ARRIVE, "Arrive at ${legs.last().to.label}", arrival, clockText(route.arriveAt, zone), legs.last().to.location)
    return rows
}

// the board and get-off rows of the transit leg at [i], then what happens to the bike if one is ridden next
private fun transitRows(legs: List<PlanLeg>, i: Int, bikeAboard: Boolean, zone: ZoneId): List<TimelineRow> {
    val leg = legs[i]
    val line = leg.transitLines.firstOrNull()
    val rows = mutableListOf(
        TimelineRow(RowKind.BOARD, line?.badgeName ?: "Transit", boardDetail(leg), clockText(leg.departAt, zone), leg.from.location, line?.colour),
        TimelineRow(
            RowKind.ALIGHT,
            "Get off at ${line?.arrivalStop ?: leg.to.label}",
            null,
            clockText(leg.arriveAt, zone),
            leg.to.location,
            line?.colour,
        ),
    )
    val bike = nextRide(legs, i)?.takeIf { it.mode == TripMode.BICYCLE }
    if (bike != null && bikeAboard) {
        // off the bus or train where this ride ends
        rows += TimelineRow(RowKind.BICYCLE_TRANSFER, "Take bike off at ${leg.to.label}", null, clockText(leg.arriveAt, zone), leg.to.location)
    } else if (bike != null) {
        // where it was locked, which a walk may separate from the stop
        rows += TimelineRow(RowKind.BICYCLE_TRANSFER, "Pick up bike at ${bike.from.label}", null, clockText(bike.departAt, zone), bike.from.location)
    }
    return rows
}

/**
 * "toward Waterfront · Board at Sample Station · 9 stops". The direction is left out
 * when Google gives none, and the stop count when it's unknown.
 */
fun boardDetail(leg: PlanLeg): String {
    val line = leg.transitLines.firstOrNull()
    val parts = listOfNotNull(
        line?.headsign?.takeIf { it.isNotBlank() }?.let { "toward $it" },
        "Board at ${line?.departureStop?.takeIf { it.isNotBlank() } ?: leg.from.label}",
        line?.stopCount?.takeIf { it > 0 }?.let { if (it == 1) "1 stop" else "$it stops" },
    )
    return parts.joinToString(" \u00B7 ")
}

/** "9.2 km", or "200 m" under a kilometre. */
fun kmText(metres: Int): String = if (metres < METRES_PER_KM) "$metres m" else "%.1f km".format(metres / METRES_PER_KM)

/** "Parking $3.00", "Free parking", or "Parking cost unknown" when the spot's rate isn't known. */
fun parkingText(route: RouteOption): String {
    val cents = route.costBreakdown.parkingCents
    return when {
        cents > 0 -> "Parking ${costText(cents)}"
        route.costEstimated -> "Parking cost unknown"
        else -> "Free parking"
    }
}

/** "Fuel $1.18 + parking $0.00 + fare $2.40", leaving out parts that are zero; `null` for a free trip. */
fun costSplitText(route: RouteOption): String? {
    val parts = route.costBreakdown
    val shown = listOf("Fuel" to parts.fuelCents, "parking" to parts.parkingCents, "fare" to parts.fareCents)
        .filter { (_, cents) -> cents > 0 }
        .map { (name, cents) -> "$name ${costText(cents)}" }
    return shown.takeIf { it.isNotEmpty() }?.joinToString(" + ")?.replaceFirstChar { it.uppercase() }
}

/** "$0.32 cheaper than driving", or `null` when driving's cost is unknown or this isn't cheaper. */
fun savingsText(route: RouteOption): String? {
    val driving = route.baselineDriveCostCents ?: return null
    val saved = driving - route.totalCostCents
    return if (saved > 0) "${costText(saved)} cheaper than driving" else null
}

/** "Arrive 8:56 · 4 min early", "Arrive 9:07 · 7 min late for 9:00", or "Arrive 8:56". */
fun arrivalSummaryText(route: RouteOption, arriveBy: Instant?, zone: ZoneId = ZoneId.systemDefault()): String {
    val note = lateText(route, arriveBy, zone) ?: punctualityText(route, arriveBy)
    val arrive = "Arrive ${clockText(route.arriveAt, zone)}"
    return if (note == null) arrive else "$arrive · $note"
}
