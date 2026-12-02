package com.example.cpen321application.e2e

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasProgressBarRangeInfo
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasScrollToNodeAction
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasScrollToNodeAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createEmptyComposeRule
import androidx.compose.ui.test.onFirst
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.swipe
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.test.performTextReplacement
import android.view.KeyEvent
import androidx.test.core.app.ActivityScenario
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.filters.SdkSuppress
import androidx.test.platform.app.InstrumentationRegistry
import com.example.cpen321application.MainActivity
import com.example.cpen321application.support.E2E_ROUTE_ROW
import com.example.cpen321application.support.resetE2eAccount
import com.example.cpen321application.data.BackendApi
import com.example.cpen321application.data.DataStoreSessionStore
import com.example.cpen321application.data.LOCATION_PERMISSIONS
import com.example.cpen321application.data.PlanningPreferences
import com.example.cpen321application.data.TripMode
import com.example.cpen321application.ui.planning.BICYCLE_GREEN
import com.example.cpen321application.ui.planning.ROUTE_SERVICE_DOWN
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

private const val LOAD_TIMEOUT_MS = 15_000L
private const val PLAN_TIMEOUT_MS = 30_000L
private const val DESTINATION = "Waterfront Station"
private const val ORIGIN = "Commercial Drive, Vancouver"
private const val BICYCLE_ONLY_ORIGIN = "Vancouver City Centre Station"
private const val BIKE_TO_TRANSIT_ORIGIN = "Commercial Drive, Vancouver"
private const val BIKE_TO_TRANSIT_DESTINATION = "University of British Columbia"
private const val TRANSIT_TO_BIKE_ORIGIN = "University of British Columbia"
private const val TRANSIT_TO_BIKE_DESTINATION = "Vancouver Convention Centre"

// how Trip Preview says the bike is left before transit, and taken again after it: locked and picked up, or since CP3,
// when it rides along, put on the rack or brought aboard and taken off
private val BIKE_DROP_OFFS = listOf("Lock bike at", "Put bike on rack")
private val BIKE_PICK_UPS = listOf("Pick up bike at", "Take bike off at")
private val BIKE_HANDOFFS = BIKE_DROP_OFFS + BIKE_PICK_UPS

private const val SHEET_DRAG_PX = 1500f // further than the screen is tall, so the sheet ends fully expanded
private const val SHEET_DRAG_MS = 300L

private val MAP_TAB = hasText("Map") and hasClickAction()
private val ROUTE_ROW = E2E_ROUTE_ROW // every label the Planner gives, including Fewer transfers, Less walking and Alternative
private val LOADING = hasProgressBarRangeInfo(androidx.compose.ui.semantics.ProgressBarRangeInfo.Indeterminate)
private val ROUTE_WITH_BICYCLE = ROUTE_ROW and hasText("Bike", substring = true)

/**
 * Bicycle planning E2E tests against the configured backend and Google routing services.
 *
 * These tests require a signed-in emulator account, and use Google Places for search and
 * the backend's configured Routes API for journey geometry. They are intentionally not run
 * in standard CI.
 */
@SdkSuppress(minSdkVersion = 28)
@RunWith(AndroidJUnit4::class)
class BicyclePlanTest {
    @get:Rule
    val rule = createEmptyComposeRule()

    private val instrumentation = InstrumentationRegistry.getInstrumentation()
    private val context = instrumentation.targetContext
    private lateinit var token: String
    private lateinit var originalPreferences: PlanningPreferences
    private var scenario: ActivityScenario<MainActivity>? = null

    @Before
    fun setUp() {
        token = runBlocking { DataStoreSessionStore(context).token() }
            ?: error("Sign in inside the app on the emulator before running E2E tests")
        resetE2eAccount(token) // no spots or active trip and the default preferences, whatever a stopped run left
        originalPreferences = runBlocking { BackendApi.getPlanningPreferences(token) }
        runBlocking {
            BackendApi.savePlanningPreferences(
                token,
                originalPreferences.copy(defaultModes = setOf(TripMode.TRANSIT)),
            )
        }
        LOCATION_PERMISSIONS.forEach {
            instrumentation.uiAutomation.grantRuntimePermission(context.packageName, it)
        }
        launchApp()
        rule.waitUntil(LOAD_TIMEOUT_MS) { exists(MAP_TAB) }
    }

    @After
    fun tearDown() {
        scenario?.close()
        if (::token.isInitialized && ::originalPreferences.isInitialized) {
            runBlocking { BackendApi.savePlanningPreferences(token, originalPreferences) }
        }
    }

    @Test
    fun bikeAndTransitProducesARealBicycleJourneyOnTheMapAndTimeline() {
        openPlanningTo(DESTINATION)
        chooseStart(ORIGIN)
        enableBikeKeepTransit()
        waitForPlan()

        val routeIndex = findMixedBikeTransitRoute()
        expandRoutes()
        rule.onAllNodes(ROUTE_WITH_BICYCLE)[routeIndex].performClick()

        showTimelineRow("Bike to")
        showBicycleIcon()
        assertTimelineBicycleIconIsGreen()

        val hasBikeTransfer = BIKE_HANDOFFS.any(::timelineHas)
        val hasTransitLeg = timelineHas("Get off at")
        assertTrue("The backend result should include both bicycle and transit legs", hasBikeTransfer && hasTransitLeg)
    }

    @Test
    fun bicycleOnlyJourneyCanBePlannedAndDisplayed() {
        openPlanningTo(DESTINATION)
        chooseStart(BICYCLE_ONLY_ORIGIN)
        openModes()
        rule.onNodeWithText("Bike").performClick()
        rule.onNodeWithText("Transit").performClick()
        dismissModes()
        waitForPlan()

        expandRoutes()
        rule.onAllNodes(ROUTE_WITH_BICYCLE).onFirst().performClick()

        showTimelineRow("Bike to")
        showBicycleIcon()
        assertTimelineBicycleIconIsGreen()
        rule.onAllNodes(hasText("Get off at", substring = true)).assertCountEquals(0)
    }

    @Test
    fun bikeToTransitJourneyShowsTheBicycleHandoffBeforeBoarding() {
        openPlanningTo(BIKE_TO_TRANSIT_DESTINATION)
        chooseStart(BIKE_TO_TRANSIT_ORIGIN)
        enableBikeKeepTransit()
        waitForPlan()

        val routeIndex = findMixedBikeTransitRoute(anyOf = BIKE_DROP_OFFS) // bike first, then transit
        expandRoutes()
        rule.onAllNodes(ROUTE_WITH_BICYCLE)[routeIndex].performClick()

        val handoff = BIKE_DROP_OFFS.first(::timelineHas) // locked, or put on the rack or brought aboard (CP3)
        showTimelineRow(handoff)
        val lockPosition = firstNodePosition(handoff)
        val transitPosition = firstNodePosition("Board at")
        assertTrue("The bicycle handoff must precede transit boarding", lockPosition < transitPosition)
        showBicycleIcon()
    }

    @Test
    fun transitToBikeJourneyShowsTheBicycleHandoffAfterAlighting() {
        openPlanningTo(TRANSIT_TO_BIKE_DESTINATION)
        chooseStart(TRANSIT_TO_BIKE_ORIGIN)
        enableBikeKeepTransit()
        waitForPlan()

        val routeIndex = findMixedBikeTransitRoute(anyOf = BIKE_PICK_UPS) // transit first, then bike
        expandRoutes()
        rule.onAllNodes(ROUTE_WITH_BICYCLE)[routeIndex].performClick()

        val pickup = BIKE_PICK_UPS.first(::timelineHas) // picked up where it was locked, or taken off (CP3)
        showTimelineRow(pickup)
        val alightPosition = firstNodePosition("Get off at")
        val pickupPosition = firstNodePosition(pickup)
        assertTrue("The bicycle should be retrieved after transit", alightPosition < pickupPosition)
        showTimelineRow("Bike to")
        showBicycleIcon()
    }

    @Test
    fun savedBikeAndTransitPreferencesAreRestoredAfterRelaunch() {
        openPlanningTo(DESTINATION)
        chooseStart(ORIGIN)
        enableBikeKeepTransit()
        waitForPlan()

        runBlocking {
            BackendApi.savePlanningPreferences(
                token,
                originalPreferences.copy(defaultModes = setOf(TripMode.BICYCLE, TripMode.TRANSIT)),
            )
        }
        scenario?.close()
        launchApp()
        rule.waitUntil(LOAD_TIMEOUT_MS) { exists(MAP_TAB) }
        openPlanningTo(DESTINATION)
        chooseStart(ORIGIN)
        waitForPlan()

        val routeIndex = findMixedBikeTransitRoute()
        expandRoutes()
        rule.onAllNodes(ROUTE_WITH_BICYCLE)[routeIndex].performClick()
        showTimelineRow("Bike to")
        showTimelineRow("Get off at")
    }

    @Test
    fun driveOnlyAndTransitOnlyPlanningRemainAvailable() {
        openPlanningTo(DESTINATION)
        chooseStart(ORIGIN)

        openModes()
        rule.onNodeWithText("Drive").performClick()
        rule.onNodeWithText("Transit").performClick()
        dismissModes()
        waitForPlan()
        assertTrue("Expected only DRIVE routes", rowCount(ROUTE_ROW and hasText("Drive", substring = true)) == rowCount(ROUTE_ROW))

        openModes()
        rule.onNodeWithText("Transit").performClick()
        rule.onNodeWithText("Drive").performClick()
        dismissModes()
        waitForPlan()
        // transit rows show their lines ("99 B-Line"), not the word Transit, so check that no row drives instead
        assertTrue("Expected TRANSIT routes", rowCount(ROUTE_ROW) > 0)
        assertEquals("Expected no DRIVE leg", 0, rowCount(ROUTE_ROW and hasText("Drive", substring = true)))
    }

    private fun launchApp() {
        scenario = ActivityScenario.launch(MainActivity::class.java)
    }

    private fun openPlanningTo(place: String) {
        pickPlace(place)
        rule.waitUntil(LOAD_TIMEOUT_MS) { exists(hasText("Directions")) }
        rule.onNodeWithText("Directions").performClick()
    }

    private fun chooseStart(place: String) {
        rule.onNode((hasText("Your location") or hasText("Choose start point")) and hasClickAction())
            .performClick()
        pickPlace(place)
    }

    private fun pickPlace(name: String) {
        rule.onNode(hasSetTextAction()).performTextReplacement(name)
        val suggestion = hasText(name, substring = true) and hasClickAction() and !hasSetTextAction()
        rule.waitUntil(LOAD_TIMEOUT_MS) { exists(suggestion) }
        rule.onAllNodes(suggestion).onFirst().performClick()
    }

    private fun openModes() {
        rule.onNodeWithText("Modes ▾").performClick()
    }

    private fun enableBikeKeepTransit() {
        openModes()
        rule.onNodeWithText("Bike").performClick()
        dismissModes()
    }

    private fun dismissModes() {
        instrumentation.sendKeyDownUpSync(KeyEvent.KEYCODE_BACK)
    }

    private fun waitForPlan() {
        rule.waitUntil(PLAN_TIMEOUT_MS) {
            !exists(LOADING) && (exists(ROUTE_ROW) || exists(hasText("No routes found")) ||
                exists(hasText(ROUTE_SERVICE_DOWN)))
        }
        rule.onNodeWithText(ROUTE_SERVICE_DOWN).assertDoesNotExist()
        rule.onAllNodes(ROUTE_ROW).onFirst().assertIsDisplayed()
    }

    // the index of the first bike row whose journey has a bike leg and a transit leg, and, when [anyOf] is given, a
    // timeline row containing one of those texts
    private fun findMixedBikeTransitRoute(anyOf: List<String> = emptyList()): Int {
        rule.waitUntil(PLAN_TIMEOUT_MS) {
            rule.onAllNodes(ROUTE_WITH_BICYCLE).fetchSemanticsNodes().isNotEmpty()
        }
        val routeNodes = rule.onAllNodes(ROUTE_WITH_BICYCLE)
        for (index in routeNodes.fetchSemanticsNodes().indices) {
            expandRoutes() // collapsed again after each Back
            routeNodes[index].performClick()
            rule.waitUntil(LOAD_TIMEOUT_MS) { exists(hasText("Save for later") and hasClickAction()) } // Trip Preview is open
            val hasBicycleAndTransit = timelineHas("Bike to") && timelineHas("Get off at") &&
                (anyOf.isEmpty() || anyOf.any(::timelineHas))
            rule.onNodeWithContentDescription("Back").performClick()
            rule.waitUntil(LOAD_TIMEOUT_MS) { exists(ROUTE_ROW) } // back on the route list, for the caller to open it
            if (hasBicycleAndTransit) return index
        }
        error("No returned route contained both a bicycle leg and a transit leg")
    }

    private fun assertTimelineBicycleIconIsGreen() {
        val bitmap = rule.onNodeWithContentDescription("Bicycle").captureToImage().asAndroidBitmap()
        val expected = BICYCLE_GREEN.toArgb()
        val containsGreen = (0 until bitmap.height).any { y ->
            (0 until bitmap.width).any { x -> bitmap.getPixel(x, y) == expected }
        }
        assertTrue("The bicycle timeline icon should use its distinct green color", containsGreen)
    }

    private fun firstNodePosition(text: String): Float =
        rule.onAllNodes(hasText(text, substring = true)).fetchSemanticsNodes()
            .firstOrNull()?.boundsInRoot?.top
            ?: error("Expected timeline row containing '$text'")

    // drags the routes sheet up to full height: collapsed, it shows only the first row, and a tap on a row below it
    // lands on the bottom bar instead (the History tab)
    private fun expandRoutes() {
        rule.onNodeWithText("Modes ▾").performTouchInput {
            swipe(start = center, end = Offset(centerX, centerY - SHEET_DRAG_PX), durationMillis = SHEET_DRAG_MS)
        }
        rule.waitForIdle()
    }

    // scrolls Trip Preview's timeline (a list capped in height, so lower rows aren't composed until scrolled to) to the
    // first row containing [text], and checks it's on screen
    private fun showTimelineRow(text: String) {
        rule.onNode(hasScrollToNodeAction()).performScrollToNode(hasText(text, substring = true))
        rule.onAllNodes(hasText(text, substring = true)).onFirst().assertIsDisplayed()
    }

    // scrolls the timeline to the bike leg's icon and checks it's on screen
    private fun showBicycleIcon() {
        rule.onNode(hasScrollToNodeAction()).performScrollToNode(hasContentDescription("Bicycle"))
        rule.onNodeWithContentDescription("Bicycle").assertIsDisplayed()
    }

    // whether Trip Preview's timeline has a row containing [text], scrolling it there if it's further down
    private fun timelineHas(text: String): Boolean = try {
        rule.onNode(hasScrollToNodeAction()).performScrollToNode(hasText(text, substring = true))
        true
    } catch (e: AssertionError) {
        false
    }

    private fun rowCount(matcher: SemanticsMatcher) = rule.onAllNodes(matcher).fetchSemanticsNodes().size

    private fun exists(matcher: SemanticsMatcher) =
        rule.onAllNodes(matcher).fetchSemanticsNodes().isNotEmpty()
}
