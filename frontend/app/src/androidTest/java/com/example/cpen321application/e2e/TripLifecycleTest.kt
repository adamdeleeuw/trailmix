package com.example.cpen321application.e2e

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createEmptyComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.filters.SdkSuppress
import com.example.cpen321application.data.BackendApi
import com.example.cpen321application.data.Trip
import com.example.cpen321application.data.TripStatus
import com.example.cpen321application.ui.main.TRIP_CANCELLED
import com.example.cpen321application.ui.main.TRIP_CHANGE_OFFLINE
import com.example.cpen321application.ui.main.TRIP_SAVED
import com.example.cpen321application.ui.main.TRIP_STARTED
import com.example.cpen321application.support.E2E_DESTINATION
import com.example.cpen321application.support.E2E_HISTORY_TAB
import com.example.cpen321application.support.E2E_MAP_TAB
import com.example.cpen321application.support.E2E_LOAD_TIMEOUT_MS
import com.example.cpen321application.support.E2eApp
import com.google.android.gms.maps.model.LatLng
import java.time.Instant
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

private const val MAX_LEGS = 10 // more "Next leg" taps than any planned route has legs
private const val ARRIVE_STEP_DEGREES = 0.0002 // about 22 m of latitude

private val END_BUTTON = hasText("End") and hasClickAction()
private val NEXT_LEG = hasText("Next leg") and hasClickAction()
private val PREV_LEG = hasText("Prev leg") and hasClickAction()

/**
 * End-to-end tests for the Save Trip for Later and Navigate Trip use cases, against the real backend, Google Places
 * and Google Routes, with nothing mocked.
 *
 * Before running, sign in inside the app on the emulator (`scripts/run-frontend-e2e-tests` waits for this). The account
 * must be a test account: setUp cancels any active trip. The tests delete the planned trips they save and cancel any trip they leave active; the
 * trips they cancel stay in History, as cancelled trips always do, and don't count in the totals. The one trip
 * [arrivingAtTheDestinationCompletesTheTrip] completes stays in History and does count in the totals.
 */
@SdkSuppress(minSdkVersion = 30) // for `cmd connectivity airplane-mode`
@RunWith(AndroidJUnit4::class)
class TripLifecycleTest {
    @get:Rule
    val rule = createEmptyComposeRule()

    private lateinit var app: E2eApp
    private lateinit var tripsBefore: Set<String>

    @Before
    fun setUp() {
        app = E2eApp(rule)
        app.resetAccount() // cancels an active trip left behind by a run that stopped early
        tripsBefore = trips().map { it.id }.toSet()
        app.launch()
    }

    @After
    fun tearDown() {
        if (!::app.isInitialized) return // no session, so there's nothing to clean up
        app.tearDown()
        if (!::tripsBefore.isInitialized) return // setUp stopped before any trip was saved
        // leaves the account as it was: planned trips deleted, an active one cancelled
        runBlocking {
            for (trip in newTrips()) {
                when (trip.status) {
                    TripStatus.PLANNED -> BackendApi.deleteTrip(app.token, trip.id)
                    TripStatus.ACTIVE -> BackendApi.changeTripStatus(app.token, trip.id, TripStatus.CANCELLED, Instant.now())
                    else -> Unit
                }
            }
        }
    }

    /** Save Trip for Later, success: Save for later adds the previewed route to History as a planned trip. */
    @Test
    fun saveForLaterAddsAPlannedTripToHistory() {
        app.previewARoute()

        rule.onNodeWithText("Save for later").performClick()
        app.waitForText(TRIP_SAVED)

        val saved = newTrips()
        assertEquals(1, saved.size)
        assertEquals(TripStatus.PLANNED, saved.single().status)
        rule.onNode(E2E_HISTORY_TAB).performClick()
        app.waitFor(hasText(E2E_DESTINATION, substring = true))
        rule.onNode(hasText("Start") and hasClickAction()).assertIsDisplayed() // a planned trip's buttons
        rule.onNode(hasText("Delete") and hasClickAction()).assertIsDisplayed()
    }

    /** Save Trip for Later, failure: with no connection, the app says so, stays in Trip Preview and saves nothing. */
    @Test
    fun saveForLaterWithNoConnectionShowsTheMessage() {
        app.previewARoute()
        app.setOnline(false)

        rule.onNodeWithText("Save for later").performClick()
        app.waitForText(TRIP_CHANGE_OFFLINE)

        rule.onNodeWithText("Save for later").assertIsDisplayed()
        app.setOnline(true)
        assertEquals(emptyList<Trip>(), newTrips())
    }

    /**
     * Navigate Trip, success: Start opens Navigation on the first leg, Next leg moves through the legs, Prev leg moves
     * back one, and End away from the destination asks first: Keep going returns to Navigation, and End trip cancels
     * the trip.
     */
    @Test
    fun startNavigatesTheTripAndEndingEarlyCancelsIt() {
        app.previewARoute()

        rule.onNodeWithText("Start").performClick()
        app.waitFor(END_BUTTON) // Navigation
        app.waitForText(TRIP_STARTED)
        val started = newTrips().single()
        assertEquals(TripStatus.ACTIVE, started.status)
        // at the trip's start, far from the destination, whatever an earlier test left as the last known location
        // (arrivingAtTheDestinationCompletesTheTrip leaves it at the destination, where End wouldn't ask)
        app.sendMockLocations(started.route!!.legs.first().from.location)

        val legs = started.route!!.legs.size
        rule.onNode(PREV_LEG).assertDoesNotExist() // on the first leg
        repeat(MAX_LEGS) { if (app.exists(NEXT_LEG)) rule.onNode(NEXT_LEG).performClick() }
        rule.onNode(NEXT_LEG).assertDoesNotExist() // on the last leg
        rule.onNodeWithText("Leg $legs of $legs").assertIsDisplayed()

        if (legs > 1) {
            // back one leg, and GPS at the trip's start doesn't move it on again
            rule.onNode(PREV_LEG).performClick()
            rule.onNodeWithText("Leg ${legs - 1} of $legs").assertIsDisplayed()
            rule.onNode(NEXT_LEG).performClick()
            rule.onNodeWithText("Leg $legs of $legs").assertIsDisplayed()
        }

        // the location is far from the destination, so End asks first
        rule.onNode(END_BUTTON).performClick()
        rule.onNodeWithText("End trip early?").assertIsDisplayed()
        rule.onNodeWithText("Keep going").performClick()
        rule.onNode(END_BUTTON).assertIsDisplayed()
        rule.onNode(END_BUTTON).performClick()
        rule.onNodeWithText("End trip").performClick()
        app.waitForText(TRIP_CANCELLED)
        app.waitFor(E2E_MAP_TAB) // Navigation has closed

        assertEquals(TripStatus.CANCELLED, trip(started.id).status)
    }

    /**
     * Navigate Trip, failure 2a: another trip became active (as on another device), so Start asks "End your current
     * trip?", and Keep current trip changes nothing.
     */
    @Test
    fun startWhileAnotherTripIsActiveAsksToEndIt() {
        app.previewARoute()
        rule.onNodeWithText("Save for later").performClick()
        app.waitForText(TRIP_SAVED)
        val other = newTrips().single()
        runBlocking { BackendApi.changeTripStatus(app.token, other.id, TripStatus.ACTIVE, Instant.now()) }
        // the "Saved to History" snackbar covers Start until it goes, and a tap on it would land on the snackbar
        rule.waitUntil(E2E_LOAD_TIMEOUT_MS) { !app.exists(hasText(TRIP_SAVED)) }

        rule.onNodeWithText("Start").performClick()
        app.waitForText("End your current trip?")
        rule.onNodeWithText("Keep current trip").performClick()

        rule.onNodeWithText("End your current trip?").assertDoesNotExist()
        rule.onNodeWithText("Start").assertIsDisplayed() // still in Trip Preview, not Navigation
        assertEquals(listOf(other.id to TripStatus.ACTIVE), newTrips().map { it.id to it.status })
    }

    /**
     * Navigate Trip, steps 4 and 5: on the last leg, arriving within 50 m of the destination completes the trip and
     * shows "You've arrived", and Done closes Navigation. The emulator's location is moved there with mock GPS fixes.
     */
    @Test
    fun arrivingAtTheDestinationCompletesTheTrip() {
        app.previewARoute()
        rule.onNodeWithText("Start").performClick()
        app.waitFor(END_BUTTON)
        val started = newTrips().single()
        val route = started.route
        assertNotNull("The saved trip must keep its route", route)
        val destination = route!!.legs.last().to.location

        repeat(MAX_LEGS) { if (app.exists(NEXT_LEG)) rule.onNode(NEXT_LEG).performClick() }
        rule.onNode(NEXT_LEG).assertDoesNotExist() // arriving only counts on the last leg
        // walking up to the destination from the south: about 44 m, 22 m, then on it, all within the 50 m that counts
        app.sendMockLocations(
            LatLng(destination.latitude - ARRIVE_STEP_DEGREES * 2, destination.longitude),
            LatLng(destination.latitude - ARRIVE_STEP_DEGREES, destination.longitude),
            destination,
        )

        app.waitForText("You've arrived")
        rule.onNodeWithText("Done").performClick()
        app.waitFor(E2E_MAP_TAB)
        assertEquals(TripStatus.COMPLETED, trip(started.id).status)
    }

    /** Navigate Trip, failure 2b: with no connection, Start shows the message, stays in Trip Preview and starts nothing. */
    @Test
    fun startWithNoConnectionShowsTheMessage() {
        app.previewARoute()
        app.setOnline(false)

        rule.onNodeWithText("Start").performClick()
        app.waitForText(TRIP_CHANGE_OFFLINE)

        rule.onNodeWithText("Start").assertIsDisplayed()
        rule.onNode(END_BUTTON).assertDoesNotExist() // Navigation didn't open
        app.setOnline(true)
        assertEquals(emptyList<Trip>(), newTrips())
    }

    private fun trips() = runBlocking { BackendApi.getTripHistory(app.token) }

    private fun newTrips() = trips().filter { it.id !in tripsBefore }

    private fun trip(id: String) = trips().single { it.id == id }
}
