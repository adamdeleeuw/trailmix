package com.example.cpen321application

import com.example.cpen321application.data.CancellationProgress
import com.example.cpen321application.data.TripStatus
import com.example.cpen321application.ui.main.cancelledTripSummary
import com.example.cpen321application.ui.main.endedEarlyTotals
import java.time.Instant
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class CancelledTripSummaryTest {
    private val route = testRoute().let { r -> r.copy(legs = r.legs.mapIndexed { i, leg -> leg.copy(costCents = (i + 1) * 100) }) }
    private val trip = testTrip().copy(route = route)

    @Test
    fun countsTheLegsBeforeTheCurrentOneAndUsesTheRealElapsedTime() {
        val cancelled = trip.copy(
            cancellationProgress = CancellationProgress(2, null),
            actualStart = ROUTE_LEAVES,
            actualEnd = ROUTE_LEAVES.plusSeconds(17 * 60),
        )

        val summary = cancelledTripSummary(cancelled)!!

        assertEquals(300, summary.costCents) // drive 100 + walk 200
        assertEquals(2000L, summary.distanceMeters)
        assertEquals(17L * 60, summary.durationSeconds)
    }

    @Test
    fun withoutSavedTimesTheTimeComesFromTheCompletedLegs() {
        val cancelled = trip.copy(cancellationProgress = CancellationProgress(1, null))

        assertEquals(10L * 60, cancelledTripSummary(cancelled)!!.durationSeconds)
    }

    @Test
    fun endedEarlyTotalsAddUpOnlyCancelledTripsWithProgress() {
        val early = trip.copy(status = TripStatus.CANCELLED, cancellationProgress = CancellationProgress(2, null))

        val totals = endedEarlyTotals(listOf(early, early, trip, trip.copy(status = TripStatus.CANCELLED)))!!

        assertEquals(2, totals.tripCount)
        assertEquals(600, totals.costCents)
        assertEquals(4000L, totals.distanceMeters)
        assertNull(endedEarlyTotals(listOf(trip)))
    }

    @Test
    fun hasNoSummaryWithoutProgressOrARoute() {
        assertNull(cancelledTripSummary(trip))
        assertNull(cancelledTripSummary(trip.copy(route = null, cancellationProgress = CancellationProgress(1, null))))
    }
}
