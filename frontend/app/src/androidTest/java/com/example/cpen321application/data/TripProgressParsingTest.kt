package com.example.cpen321application.data

import androidx.test.ext.junit.runners.AndroidJUnit4
import com.google.android.gms.maps.model.LatLng
import java.time.Instant
import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class TripProgressParsingTest {
    private val at = Instant.parse("2026-01-15T16:21:00Z")

    @Test
    fun serializesCancellationProgressAndLeavesOtherChangesUnchanged() {
        val body = tripStatusChangeBody(TripStatus.CANCELLED, at, CancellationProgress(1, LatLng(49.2, -123.1)))
        val progress = body.getJSONObject("cancellationProgress")
        assertEquals(1, progress.getInt("currentLegIndex"))
        assertEquals(49.2, progress.getJSONObject("endLocation").getDouble("lat"), 0.0)
        assertEquals(-123.1, progress.getJSONObject("endLocation").getDouble("lng"), 0.0)
        assertEquals("2026-01-15T16:21:00Z", body.getString("actualEnd"))
        assertTrue(tripStatusChangeBody(TripStatus.CANCELLED, at, CancellationProgress(0, null))
            .getJSONObject("cancellationProgress").isNull("endLocation"))
        assertFalse(tripStatusChangeBody(TripStatus.COMPLETED, at, null).has("cancellationProgress"))
    }

    @Test
    fun parsesProgressAndOlderTripsWithoutIt() {
        val trip = JSONObject(
            """{"id":"a","status":"CANCELLED","origin":{"label":"A"},"destination":{"label":"B"},
               "legs":[{"mode":"WALK","durationSeconds":60}],"totalDurationSeconds":60,"totalCostCents":0,
               "costBreakdown":{"fuelCents":0,"parkingCents":0,"fareCents":0},"tripDate":"2026-01-15T16:00:00Z"}""",
        )
        assertNull(trip.toTrip().cancellationProgress)
        trip.put("cancellationProgress", JSONObject("""{"currentLegIndex":0,"endLocation":{"lat":49.2,"lng":-123.1}}"""))
        assertEquals(CancellationProgress(0, LatLng(49.2, -123.1)), trip.toTrip().cancellationProgress)
        trip.put("cancellationProgress", JSONObject("""{"currentLegIndex":0,"endLocation":null}"""))
        assertEquals(CancellationProgress(0, null), trip.toTrip().cancellationProgress)
    }
}
