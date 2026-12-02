package com.example.cpen321application.e2e

import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createEmptyComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.example.cpen321application.data.BackendApi
import com.example.cpen321application.data.PlanPlace
import com.example.cpen321application.data.PlanRequest
import com.example.cpen321application.data.RouteOption
import com.example.cpen321application.data.Trip
import com.example.cpen321application.data.TripMode
import com.example.cpen321application.data.TripStatus
import com.example.cpen321application.support.E2E_HISTORY_TAB
import com.example.cpen321application.support.E2eApp
import com.google.android.gms.maps.model.LatLng
import java.time.Duration
import java.time.Instant
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assume.assumeTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

private const val OLD_TRIP_DAYS = 40L // older than the longest period but "All time", so it never shows by default
private const val DEFAULT_PERIOD_DAYS = 14L
private const val TRIP_MINUTES = 45L // how long the completed test trip took
private const val NO_COMPLETED_TRIPS = "No completed trips in this period."
private const val TOTALS = "Totals from "
private const val TEST_TRIP_PREFIX = "Trailmix e2e"

private val UBC = LatLng(49.2606, -123.2460)
private val WATERFRONT = LatLng(49.2857, -123.1115)

/**
 * End-to-end tests for the View Trip History use case (Use Case 5), against the real backend and Google Routes, with
 * nothing mocked.
 *
 * Before running, sign in inside the app on the emulator (`scripts/run-frontend-e2e-tests` waits for this). The account
 * must be a test account: setUp resets it as every e2e class does. The tests don't assume any history: each plans a
 * transit route from UBC to Waterfront through the backend and saves the trips it needs, with places named
 * "Trailmix e2e …". The app loads the history once, when it opens, so each test saves its trips before opening it.
 * The planned trips are deleted afterwards. A completed trip can't be deleted through the API, so
 * [listsTripsWithTotalsAndOpensOneInPreview] dates its completed trip 40 days back, where it only shows under
 * "All time". The scenarios that need an empty history are checked only when the account has one.
 */
@RunWith(AndroidJUnit4::class)
class TripHistoryTest {
    @get:Rule
    val rule = createEmptyComposeRule()

    private lateinit var app: E2eApp
    private lateinit var tripsBefore: Set<String>

    // completed trips from earlier runs stay, so each run's trip names carry the time it started
    private val runId = Instant.now().epochSecond

    @Before
    fun setUp() {
        app = E2eApp(rule)
        app.resetAccount()
        tripsBefore = trips().map { it.id }.toSet()
    }

    @After
    fun tearDown() {
        if (!::app.isInitialized) return // no session, so there's nothing to clean up
        app.tearDown()
        if (!::tripsBefore.isInitialized) return // setUp stopped before any trip was saved
        runBlocking {
            trips().filter { it.id !in tripsBefore && it.status == TripStatus.PLANNED }
                .forEach { BackendApi.deleteTrip(app.token, it.id) }
        }
    }

    /**
     * View Trip History, steps 1 to 5: the History tab lists the period's trips with totals of the completed ones;
     * changing the date range and sort updates both; and tapping a trip opens it read-only with Plan again.
     */
    @Test
    fun listsTripsWithTotalsAndOpensOneInPreview() {
        val route = planRoute()
        val planned = saveTrip(route, "history planned", TripStatus.PLANNED, Instant.now())
        val completed = saveCompletedLongAgo(route, "history completed")
        app.launch()
        openHistory()

        // the last 14 days: the planned trip, but not the 40-day-old completed one
        app.waitFor(row(planned))
        rule.onNode(row(completed)).assertDoesNotExist()

        // All time and Lowest cost: the completed trip and the totals of completed trips
        chooseOption("Last 14 days · Newest", "All time")
        chooseOption("All time · Newest", "Lowest cost")
        rule.onNodeWithText("All time · Lowest cost").assertIsDisplayed()
        rule.onNode(hasText(TOTALS, substring = true)).assertIsDisplayed()
        rule.onNode(row(completed)).performScrollTo().performClick()
        app.waitFor(hasText("Plan again"))
        rule.onNode(hasText("Start") and hasClickAction()).assertDoesNotExist() // read-only
    }

    /** View Trip History, step 3: none of the period's trips were completed, so the totals say so. */
    @Test
    fun periodWithoutCompletedTripsSaysSo() {
        val cutoff = Instant.now().minus(Duration.ofDays(DEFAULT_PERIOD_DAYS))
        val recentCompleted = trips().any { trip ->
            trip.status == TripStatus.COMPLETED && trip.actualStart?.isAfter(cutoff) == true
        }
        assumeTrue("The account has completed trips in the last 14 days", !recentCompleted)
        val planned = saveTrip(planRoute(), "history no completed", TripStatus.PLANNED, Instant.now())
        app.launch()
        openHistory()

        app.waitFor(row(planned))
        rule.onNodeWithText(NO_COMPLETED_TRIPS).assertIsDisplayed()
    }

    /** View Trip History, step 2: an account with no trips sees "No trips yet." */
    @Test
    fun accountWithoutTripsSaysNoTripsYet() {
        assumeTrue("The account already has trips", trips().isEmpty())
        app.launch()
        openHistory()

        app.waitForText("No trips yet.")
    }

    // opens the History tab and waits for it to load
    private fun openHistory() {
        rule.onNode(E2E_HISTORY_TAB).performClick()
        app.waitForText("Last 14 days")
    }

    // opens the date range and sort menu, whose pill reads [pill], and picks [option]
    private fun chooseOption(pill: String, option: String) {
        rule.onNodeWithText(pill).performClick()
        rule.onNodeWithText(option).performClick()
    }

    // the row of [trip] in History
    private fun row(trip: Trip): SemanticsMatcher =
        hasText("${trip.origin.label} to ", substring = true) and hasClickAction()

    private fun trips() = runBlocking { BackendApi.getTripHistory(app.token) }

    // a transit route from UBC to Waterfront, planned through the backend as the app would
    private fun planRoute(): RouteOption = runBlocking {
        val request = PlanRequest(
            origin = PlanPlace("UBC", UBC),
            destination = PlanPlace("Waterfront", WATERFRONT),
            arriveBy = null,
            modes = setOf(TripMode.TRANSIT),
        )
        BackendApi.planTrip(app.token, request).options.first()
    }

    // saves [route] as a trip with [status], its places renamed "Trailmix e2e [name] [runId] from/to" so its row can be found
    private fun saveTrip(route: RouteOption, name: String, status: TripStatus, at: Instant): Trip = runBlocking {
        val legs = route.legs.toMutableList()
        val label = "$TEST_TRIP_PREFIX $name $runId"
        legs[0] = legs.first().copy(from = legs.first().from.copy(label = "$label from"))
        legs[legs.lastIndex] = legs.last().copy(to = legs.last().to.copy(label = "$label to"))
        BackendApi.saveTrip(app.token, route.copy(legs = legs), status, arriveBy = null, at = at)
    }

    // saves a trip that started OLD_TRIP_DAYS ago and was completed, so it only shows under "All time"
    private fun saveCompletedLongAgo(route: RouteOption, name: String): Trip {
        val start = Instant.now().minus(Duration.ofDays(OLD_TRIP_DAYS))
        val trip = saveTrip(route, name, TripStatus.ACTIVE, start)
        return runBlocking {
            BackendApi.changeTripStatus(app.token, trip.id, TripStatus.COMPLETED, start.plus(Duration.ofMinutes(TRIP_MINUTES)))
        }
    }
}
