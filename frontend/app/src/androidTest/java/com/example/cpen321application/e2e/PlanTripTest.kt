package com.example.cpen321application.e2e

import android.os.ParcelFileDescriptor
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.semantics.ProgressBarRangeInfo
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.SemanticsNodeInteraction
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasProgressBarRangeInfo
import androidx.compose.ui.test.hasScrollToNodeAction
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createEmptyComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onFirst
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.swipe
import androidx.compose.ui.test.performTextReplacement
import androidx.test.core.app.ActivityScenario
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.filters.SdkSuppress
import androidx.test.platform.app.InstrumentationRegistry
import com.example.cpen321application.MainActivity
import com.example.cpen321application.support.resetE2eAccount
import com.example.cpen321application.data.BackendApi
import com.example.cpen321application.data.DataStoreSessionStore
import com.example.cpen321application.data.LOCATION_PERMISSIONS
import com.example.cpen321application.data.Profile
import com.example.cpen321application.ui.map.COLLAPSED_HANDLE_DESCRIPTION
import com.example.cpen321application.ui.planning.PREVIEW_HANDLE_DESCRIPTION
import com.example.cpen321application.ui.planning.ROUTE_SERVICE_DOWN
import java.time.ZoneId
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

private const val LOAD_TIMEOUT_MS = 15_000L // signing in from the saved session, a Places search, or saving a spot
private const val PLAN_TIMEOUT_MS = 30_000L // the Planner calls Google Routes several times
private const val MAX_ROUTES = 3
private const val SHEET_DRAG_PX = 1500f // further than the screen is tall, so a dragged sheet ends at its last position
private const val SHEET_DRAG_MS = 300L

private const val START = "University of British Columbia"
private const val DESTINATION = "Waterfront Station"
private const val SPOT_PLACE = "Metropolis at Metrotown"
private const val TEST_SPOT = "Trailmix e2e spot" // the label of the spot these tests save, so cleanup removes only it
private const val NO_SPOTS_BANNER = "Save a parking spot to plan driving trips"
private const val MODES_CHIP = "Modes ▾"
private const val NO_CAR_BANNER = "Add your car in Profile for accurate fuel costs"

private val MAP_TAB = hasText("Map") and hasClickAction()
private val PROFILE_TAB = hasText("Profile") and hasClickAction()
private val ROUTE_ROW = hasClickAction() and (hasText("Cheapest") or hasText("Fastest") or hasText("Balanced"))
private val COLLAPSED_HANDLE = hasContentDescription(COLLAPSED_HANDLE_DESCRIPTION)
private val LOADING = hasProgressBarRangeInfo(ProgressBarRangeInfo.Indeterminate)
private val ARRIVE_BY_TOMORROW = hasText("Arrive by", substring = true) and hasText("tomorrow", substring = true)

/**
 * End-to-end tests for the Plan multimodal trip and Preview route use cases (#73), against the
 * real backend, Google Places and Google Routes, with nothing mocked.
 *
 * Before running, sign in inside the app on the emulator (`scripts/run-frontend-e2e-tests` waits
 * for this). The account must have finished the questionnaire; setUp then removes its parking spots, cancels an
 * active trip, restores the default modes (Drive and Transit) and gives it a car if it has none. The tests save their own
 * parking spot through the app and remove it afterwards, put back the car one of them removes, and
 * turn device location back on after the one that turns it off.
 */
@SdkSuppress(minSdkVersion = 28) // for UiAutomation.grantRuntimePermission
@RunWith(AndroidJUnit4::class)
class PlanTripTest {
    @get:Rule
    val rule = createEmptyComposeRule()

    private val instrumentation = InstrumentationRegistry.getInstrumentation()
    private val context = instrumentation.targetContext
    private lateinit var token: String
    private var scenario: ActivityScenario<MainActivity>? = null
    private var savedProfile: Profile? = null // the account's profile before a test changed it, to put back

    @Before
    fun setUp() {
        token = runBlocking { DataStoreSessionStore(context).token() }
            ?: error("Sign in inside the app on the emulator before running the e2e tests")
        resetE2eAccount(token) // no spots or active trip, the default modes and a car, whatever a stopped run left
        // allowed up front, since the system prompt is outside the app and Compose can't tap it
        LOCATION_PERMISSIONS.forEach { instrumentation.uiAutomation.grantRuntimePermission(context.packageName, it) }
        launchApp()
    }

    @After
    fun tearDown() {
        scenario?.close()
        setLocationEnabled(true) // in case locationOffShowsChooseStartPoint stopped early
        savedProfile?.let { profile -> runBlocking { BackendApi.saveProfile(token, profile) } }
        if (::token.isInitialized) removeTestSpots()
    }

    /**
     * Plan multimodal trip, failure 2a: device location is off, so the start is "Choose start point".
     * Turning location off keeps the permission: revoking it would kill the app's process, which runs this test.
     */
    @Test
    @SdkSuppress(minSdkVersion = 30) // for `cmd location set-location-enabled`
    fun locationOffShowsChooseStartPoint() {
        scenario?.close()
        setLocationEnabled(false)
        launchApp() // the Map tab reads the location when it opens
        openPlanningTo(DESTINATION)

        rule.waitUntil(LOAD_TIMEOUT_MS) { exists(hasText("Choose start point") and hasClickAction()) }
        rule.onNodeWithText("Your location").assertDoesNotExist()
    }

    /** Plan multimodal trip, failure 5b: Drive is on but the user has no car, so a banner says to add it in Profile. */
    @Test
    fun noCarShowsTheProfileBanner() {
        val user = runBlocking { BackendApi.getMe(token) }
        assertNotNull("The test account must have a car", user.vehicle)
        savedProfile = Profile(user.timezone ?: ZoneId.systemDefault().id, user.vehicle, user.transit)
        removeCarInProfile()
        rule.onNode(MAP_TAB).performClick()
        openPlanningTo(DESTINATION)
        chooseStart(START)
        waitForPlan()

        rule.onNodeWithText(NO_CAR_BANNER).assertIsDisplayed()
    }

    /** Plan multimodal trip, failure: Drive is on but the user has no parking spots, so a banner says to save one. */
    @Test
    fun driveWithNoParkingSpotsShowsTheBanner() {
        val spots = runBlocking { BackendApi.getParkingSpots(token) }
        assertTrue("The test account must have no saved parking spots", spots.isEmpty())
        openPlanningTo(DESTINATION)
        chooseStart(START)
        waitForPlan()

        rule.onNodeWithText(NO_SPOTS_BANNER).assertIsDisplayed()
        rule.onNodeWithText("Back to map").performClick()
        rule.onNodeWithText("Directions").assertIsDisplayed() // the destination's place sheet again
    }

    /**
     * Plan multimodal trip and Preview route, success: plans with a saved spot, previews a route,
     * and goes back to the same routes.
     */
    @Test
    fun plansUpToThreeRoutesAndPreviewsOne() {
        saveSpot(SPOT_PLACE)
        openPlanningTo(DESTINATION)
        chooseStart(START)
        setArriveByTomorrow()
        waitForPlan()

        rule.onNodeWithText(NO_SPOTS_BANNER).assertDoesNotExist()
        val routes = rule.onAllNodes(ROUTE_ROW).fetchSemanticsNodes().size
        assertTrue("Expected 1 to $MAX_ROUTES routes, got $routes", routes in 1..MAX_ROUTES)

        rule.onAllNodes(ROUTE_ROW).onFirst().performClick()
        rule.onNodeWithText("Start").assertIsDisplayed()
        rule.onNodeWithText("Save for later").assertIsDisplayed()
        rule.onNode(hasText("Leave ", substring = true) and hasClickAction()).assertIsDisplayed()
        val arrive = hasText("Arrive at ", substring = true)
        rule.onNode(hasScrollToNodeAction()).performScrollToNode(arrive) // the timeline's last row
        rule.onNode(arrive).assertIsDisplayed()

        rule.onNodeWithContentDescription("Back").performClick()
        rule.onAllNodes(ROUTE_ROW).assertCountEquals(routes)
        rule.onNode(ARRIVE_BY_TOMORROW).assertIsDisplayed()
        rule.onNode(LOADING).assertDoesNotExist() // the same routes, not a new plan
    }

    /**
     * Plan multimodal trip and Preview route: the routes sheet and the Trip Preview sheet each drag down to just
     * their handle, so the whole map shows, and come back up.
     */
    @Test
    fun tripSheetsCollapseToTheirHandle() {
        openPlanningTo(DESTINATION)
        chooseStart(START)
        waitForPlan()

        dragDown(rule.onNodeWithText(MODES_CHIP))
        rule.waitUntil(LOAD_TIMEOUT_MS) { exists(COLLAPSED_HANDLE) && !exists(hasText(MODES_CHIP)) }
        rule.onNode(COLLAPSED_HANDLE).performClick()
        rule.waitUntil(LOAD_TIMEOUT_MS) { !exists(COLLAPSED_HANDLE) && isDisplayed(MODES_CHIP) }

        rule.onAllNodes(ROUTE_ROW).onFirst().performClick()
        rule.onNodeWithText("Start").assertIsDisplayed()
        dragDown(rule.onNodeWithText("Start"))
        rule.waitUntil(LOAD_TIMEOUT_MS) { !isDisplayed("Start") }
        rule.onNodeWithContentDescription(PREVIEW_HANDLE_DESCRIPTION).performTouchInput {
            swipe(start = center, end = Offset(centerX, centerY - SHEET_DRAG_PX), durationMillis = SHEET_DRAG_MS)
        }
        rule.waitUntil(LOAD_TIMEOUT_MS) { isDisplayed("Start") }
    }

    // drags a sheet down from [node] further than the screen is tall, so the sheet ends at its lowest position
    private fun dragDown(node: SemanticsNodeInteraction) = node.performTouchInput {
        swipe(start = center, end = Offset(centerX, centerY + SHEET_DRAG_PX), durationMillis = SHEET_DRAG_MS)
    }

    // launches the app and waits for the Map tab
    private fun launchApp() {
        scenario = ActivityScenario.launch(MainActivity::class.java)
        rule.waitUntil(LOAD_TIMEOUT_MS) { exists(MAP_TAB) }
    }

    // turns the device's location on or off, without touching the app's permission
    private fun setLocationEnabled(enabled: Boolean) {
        val output = instrumentation.uiAutomation.executeShellCommand("cmd location set-location-enabled $enabled")
        ParcelFileDescriptor.AutoCloseInputStream(output).use { it.readBytes() } // waits for the command to finish
    }

    // answers "No" to "Do you drive?" on Profile's Edit vehicle screen, and saves
    private fun removeCarInProfile() {
        rule.onNode(PROFILE_TAB).performClick()
        rule.waitUntil(LOAD_TIMEOUT_MS) { exists(hasText("Vehicle")) }
        rule.onAllNodesWithText("Edit").onFirst().performClick() // Vehicle's, the first section
        rule.waitUntil(LOAD_TIMEOUT_MS) { exists(hasText("Do you drive?")) }
        rule.onNodeWithText("No").performClick()
        rule.onNodeWithText("Save").performClick()
        rule.waitUntil(LOAD_TIMEOUT_MS) { exists(hasText("You don't drive")) }
    }

    // searches the Map tab for a place and taps Directions on its sheet
    private fun openPlanningTo(place: String) {
        pickPlace(place)
        rule.waitUntil(LOAD_TIMEOUT_MS) { exists(hasText("Directions")) }
        rule.onNodeWithText("Directions").performClick()
    }

    // taps the trip's start (the user's location, or "Choose start point" without one) and searches for [place]
    private fun chooseStart(place: String) {
        rule.onNode((hasText("Your location") or hasText("Choose start point")) and hasClickAction()).performClick()
        pickPlace(place)
    }

    // sets Arrive by to the time picker's default (9:00) tomorrow
    private fun setArriveByTomorrow() {
        rule.onNodeWithText("Leave now ▾").performClick()
        rule.onNodeWithText("Tomorrow").performClick()
        rule.onNodeWithText("Set").performClick()
        rule.onNode(ARRIVE_BY_TOMORROW).assertIsDisplayed()
    }

    // waits for the latest plan to finish, and fails if the route service couldn't be reached
    private fun waitForPlan() {
        rule.waitUntil(PLAN_TIMEOUT_MS) {
            !exists(LOADING) && (exists(ROUTE_ROW) || exists(hasText(ROUTE_SERVICE_DOWN)))
        }
        rule.onNodeWithText(ROUTE_SERVICE_DOWN).assertDoesNotExist()
    }

    // saves [place] as a parking spot through its place sheet, then closes the sheet
    private fun saveSpot(place: String) {
        pickPlace(place)
        val saveButton = hasText("Save as parking spot") and hasClickAction() // not the dialog's title
        rule.waitUntil(LOAD_TIMEOUT_MS) { exists(saveButton) }
        rule.onNode(saveButton).performClick()
        rule.onNode(hasText("Name") and hasSetTextAction()).performTextReplacement(TEST_SPOT)
        rule.onNodeWithText("Save").performClick()
        rule.waitUntil(LOAD_TIMEOUT_MS) { exists(hasText("Remove parking spot")) }
        // closes this place, so the next search can't find its Directions button
        rule.onNodeWithContentDescription("Clear search").performClick()
    }

    // types [name] into the search box on screen and taps the first suggestion that contains it
    private fun pickPlace(name: String) {
        rule.onNode(hasSetTextAction()).performTextReplacement(name)
        val suggestion = hasText(name, substring = true) and hasClickAction() and !hasSetTextAction()
        rule.waitUntil(LOAD_TIMEOUT_MS) { exists(suggestion) }
        rule.onAllNodes(suggestion).onFirst().performClick()
    }

    // whether the node with [text] is on screen, rather than off it or slid away under a sheet's edge
    private fun isDisplayed(text: String) = try {
        rule.onNodeWithText(text).assertIsDisplayed()
        true
    } catch (_: AssertionError) {
        false
    }

    // whether any node on screen matches [matcher]
    private fun exists(matcher: SemanticsMatcher) = rule.onAllNodes(matcher).fetchSemanticsNodes().isNotEmpty()

    // deletes the parking spots these tests saved, straight through the backend
    private fun removeTestSpots() = runBlocking {
        BackendApi.getParkingSpots(token)
            .filter { it.details.label == TEST_SPOT }
            .forEach { BackendApi.deleteParkingSpot(token, it.id) }
    }
}
