package com.example.cpen321application.support

import android.location.Criteria
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import android.location.Location
import android.location.LocationManager
import android.os.ParcelFileDescriptor
import android.os.SystemClock
import androidx.compose.ui.semantics.ProgressBarRangeInfo
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasProgressBarRangeInfo
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.ComposeTestRule
import androidx.compose.ui.test.onFirst
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextReplacement
import androidx.test.core.app.ActivityScenario
import androidx.test.platform.app.InstrumentationRegistry
import com.example.cpen321application.MainActivity
import com.example.cpen321application.data.BackendApi
import com.example.cpen321application.data.DEFAULT_PLANNING_PREFERENCES
import com.example.cpen321application.data.DataStoreSessionStore
import com.example.cpen321application.data.LOCATION_PERMISSIONS
import com.example.cpen321application.data.Profile
import com.example.cpen321application.data.TripStatus
import com.example.cpen321application.data.Vehicle
import com.example.cpen321application.ui.planning.ROUTE_SERVICE_DOWN
import com.google.android.gms.maps.model.LatLng
import java.io.IOException
import java.time.Instant
import java.time.ZoneId
import kotlinx.coroutines.runBlocking

/** Signing in from the saved session, a Places search, or a save. */
const val E2E_LOAD_TIMEOUT_MS = 15_000L

/** The Planner calls Google Routes several times. */
const val E2E_PLAN_TIMEOUT_MS = 30_000L

// how long the device may take to get its connection back after airplane mode
private const val RECONNECT_TIMEOUT_MS = 30_000L
private const val RECONNECT_POLL_MS = 500L

private const val MOCK_ACCURACY_M = 5f
private const val MOCK_FIX_GAP_MS = 2_500L // longer than the app's 2 s update interval, so every fix is delivered
private val MOCK_PROVIDERS = listOf(LocationManager.GPS_PROVIDER, LocationManager.NETWORK_PROVIDER)

const val E2E_START = "University of British Columbia"
const val E2E_DESTINATION = "Waterfront Station"

val E2E_MAP_TAB = hasText("Map") and hasClickAction()
val E2E_HISTORY_TAB = hasText("History") and hasClickAction()
val E2E_PROFILE_TAB = hasText("Profile") and hasClickAction()
val E2E_LOADING = hasProgressBarRangeInfo(ProgressBarRangeInfo.Indeterminate)

/** A route row in Planning, with any of the Planner's labels. */
val E2E_ROUTE_ROW = hasClickAction() and (
    hasText("Cheapest") or hasText("Fastest") or hasText("Balanced") or
        hasText("Fewer transfers") or hasText("Less walking") or hasText("Alternative")
    )

// the fuel consumption resetE2eAccount gives a car it has to put back
private const val BASELINE_LITRES_PER_100_KM = 8.0

/**
 * Puts the signed-in test account back in the state every e2e test starts from, whatever an earlier run that stopped
 * early left behind: no parking spots, no active trip, the default planning preferences, and a car. Called from each
 * test's `@Before`, before the app opens. Like the tests themselves, it assumes the account is only used for testing.
 */
fun resetE2eAccount(token: String) = runBlocking {
    BackendApi.getParkingSpots(token).forEach { BackendApi.deleteParkingSpot(token, it.id) }
    BackendApi.getTripHistory(token)
        .filter { it.status == TripStatus.ACTIVE }
        .forEach { BackendApi.changeTripStatus(token, it.id, TripStatus.CANCELLED, Instant.now()) }
    BackendApi.savePlanningPreferences(token, DEFAULT_PLANNING_PREFERENCES)
    val user = BackendApi.getMe(token)
    if (user.vehicle == null) { // e.g. PlanTripTest.noCarShowsTheProfileBanner stopped before putting it back
        val make = BackendApi.getMakes(token).first()
        val model = BackendApi.getModels(token, make).first()
        val car = Vehicle(make, model, null, BASELINE_LITRES_PER_100_KM)
        BackendApi.saveProfile(token, Profile(user.timezone ?: ZoneId.systemDefault().id, car, user.transit))
    }
}

/**
 * What the end-to-end tests added after PlanTripTest share: the signed-in session, launching the app, searching,
 * planning, and turning the device's connection off and on. Like PlanTripTest, they run against the real backend,
 * Google Places and Google Routes, with nothing mocked, on an emulator where the app is already signed in.
 */
class E2eApp(private val rule: ComposeTestRule) {
    private val instrumentation = InstrumentationRegistry.getInstrumentation()
    private val context = instrumentation.targetContext
    private var scenario: ActivityScenario<MainActivity>? = null
    private val locationManager = context.getSystemService(LocationManager::class.java)
    private val connectivity = context.getSystemService(ConnectivityManager::class.java)
    private var onlineTransport: Int? = null // the default network's transport before going offline, to wait for again
    private var mocking = false

    /** The app's session token, for setting up and checking the account through the backend. */
    val token: String = runBlocking { DataStoreSessionStore(context).token() }
        ?: error("Sign in inside the app on the emulator before running the e2e tests")

    /** Grants location (the system prompt is outside the app, so Compose can't tap it) and opens the Map tab. */
    fun launch() {
        LOCATION_PERMISSIONS.forEach { instrumentation.uiAutomation.grantRuntimePermission(context.packageName, it) }
        scenario = ActivityScenario.launch(MainActivity::class.java)
        rule.waitUntil(E2E_LOAD_TIMEOUT_MS) { exists(E2E_MAP_TAB) }
    }

    /** Closes the app, as a user swiping it away. */
    fun close() {
        scenario?.close()
        scenario = null
    }

    /** [resetE2eAccount] for this app's account. */
    fun resetAccount() = resetE2eAccount(token)

    /** Closes the app, turns the connection back on, and gives the device back its real location, for `@After`. */
    fun tearDown() {
        close()
        setOnline(true)
        stopMockLocation()
    }

    /**
     * Sends the app the device location fixes [fixes], one every [MOCK_FIX_GAP_MS], through test GPS and network
     * providers, as a phone moving there would. The app reads `LocationManager`, so its listeners get these fixes.
     * Consecutive fixes must be more than 5 m apart, the smallest move the app asks to hear about.
     */
    @Suppress("DEPRECATION") // Criteria is deprecated in API 34, but its replacement needs API 31 and tests run on 30
    fun sendMockLocations(vararg fixes: LatLng) {
        if (!mocking) {
            shell("appops set ${context.packageName} android:mock_location allow")
            MOCK_PROVIDERS.forEach {
                locationManager.addTestProvider(it, false, false, false, false, true, true, true, Criteria.POWER_LOW, Criteria.ACCURACY_FINE)
                locationManager.setTestProviderEnabled(it, true)
            }
            mocking = true
        }
        for (fix in fixes) {
            MOCK_PROVIDERS.forEach { provider ->
                locationManager.setTestProviderLocation(provider, Location(provider).apply {
                    latitude = fix.latitude
                    longitude = fix.longitude
                    accuracy = MOCK_ACCURACY_M
                    time = System.currentTimeMillis()
                    elapsedRealtimeNanos = SystemClock.elapsedRealtimeNanos()
                })
            }
            Thread.sleep(MOCK_FIX_GAP_MS)
        }
    }

    /** Removes the test providers [sendMockLocations] added. */
    fun stopMockLocation() {
        if (!mocking) return
        MOCK_PROVIDERS.forEach { locationManager.removeTestProvider(it) }
        shell("appops set ${context.packageName} android:mock_location default")
        mocking = false
    }

    /** Whether any node on screen matches [matcher]. */
    fun exists(matcher: SemanticsMatcher) = rule.onAllNodes(matcher).fetchSemanticsNodes().isNotEmpty()

    /** Waits until a node matching [matcher] is on screen. */
    fun waitFor(matcher: SemanticsMatcher, timeoutMs: Long = E2E_LOAD_TIMEOUT_MS) =
        rule.waitUntil(timeoutMs) { exists(matcher) }

    /** Waits until [text] is on screen, e.g. a snackbar. */
    fun waitForText(text: String, timeoutMs: Long = E2E_LOAD_TIMEOUT_MS) =
        waitFor(hasText(text, substring = true), timeoutMs)

    /** Types [name] into the search box on screen and taps the first suggestion that contains it. */
    fun pickPlace(name: String) {
        rule.onNode(hasSetTextAction()).performTextReplacement(name)
        val suggestion = hasText(name, substring = true) and hasClickAction() and !hasSetTextAction()
        waitFor(suggestion)
        rule.onAllNodes(suggestion).onFirst().performClick()
    }

    /** Searches the Map tab for [place] and taps Directions on its sheet. */
    fun openPlanningTo(place: String) {
        pickPlace(place)
        waitFor(hasText("Directions"))
        rule.onNodeWithText("Directions").performClick()
    }

    /** Taps the trip's start (the user's location, or "Choose start point" without one) and searches for [place]. */
    fun chooseStart(place: String) {
        rule.onNode((hasText("Your location") or hasText("Choose start point")) and hasClickAction()).performClick()
        pickPlace(place)
    }

    /** Waits for the latest plan to finish, and fails if the route service couldn't be reached. */
    fun waitForPlan() {
        rule.waitUntil(E2E_PLAN_TIMEOUT_MS) { !exists(E2E_LOADING) && (exists(E2E_ROUTE_ROW) || exists(hasText(ROUTE_SERVICE_DOWN))) }
        rule.onNodeWithText(ROUTE_SERVICE_DOWN).assertDoesNotExist()
    }

    /** Plans from [E2E_START] to [E2E_DESTINATION] and opens the first route in Trip Preview. */
    fun previewARoute() {
        openPlanningTo(E2E_DESTINATION)
        chooseStart(E2E_START)
        waitForPlan()
        rule.onAllNodes(E2E_ROUTE_ROW).onFirst().performClick()
        waitFor(hasText("Save for later") and hasClickAction())
    }

    /** Saves the place sheet's place as a parking spot called [label], and leaves its sheet open. */
    fun saveSpot(place: String, label: String) {
        pickPlace(place)
        val saveButton = hasText("Save as parking spot") and hasClickAction() // not the dialog's title
        waitFor(saveButton)
        rule.onNode(saveButton).performClick()
        rule.onNode(hasText("Name") and hasSetTextAction()).performTextReplacement(label)
        rule.onNodeWithText("Save").performClick()
        waitFor(hasText("Remove parking spot"))
    }

    /** Closes the open place, so the next search can't find its buttons. */
    fun clearSearch() {
        rule.onNodeWithContentDescription("Clear search").performClick()
    }

    /**
     * Turns airplane mode off ([online]) or on, so the app's requests fail as they do with no connection. Going offline
     * waits until the device has no network. Coming back waits until the device is on the same kind of network it was
     * on before (Wi-Fi on the emulator) and the backend answers. The emulator brings mobile data back first and moves to
     * Wi-Fi a few seconds later, which drops requests made in between, such as a Places search.
     */
    fun setOnline(online: Boolean) {
        if (!online) {
            onlineTransport = defaultTransport() ?: onlineTransport
            shell("cmd connectivity airplane-mode enable")
            waitUntilNetwork("no network") { connectivity.activeNetwork == null }
            return
        }
        shell("cmd connectivity airplane-mode disable")
        val transport = onlineTransport
        waitUntilNetwork("a validated network") {
            val capabilities = connectivity.getNetworkCapabilities(connectivity.activeNetwork)
            capabilities != null && capabilities.hasCapability(NetworkCapabilities.NET_CAPABILITY_VALIDATED) &&
                (transport == null || capabilities.hasTransport(transport))
        }
        val deadline = System.currentTimeMillis() + RECONNECT_TIMEOUT_MS
        while (true) {
            try {
                runBlocking { BackendApi.getMe(token) }
                return
            } catch (e: IOException) {
                if (System.currentTimeMillis() > deadline) throw e
                Thread.sleep(RECONNECT_POLL_MS)
            }
        }
    }

    // Wi-Fi or mobile data, whichever the default network uses now, or null with no network
    private fun defaultTransport(): Int? {
        val capabilities = connectivity.getNetworkCapabilities(connectivity.activeNetwork) ?: return null
        return listOf(NetworkCapabilities.TRANSPORT_WIFI, NetworkCapabilities.TRANSPORT_CELLULAR)
            .firstOrNull(capabilities::hasTransport)
    }

    private fun waitUntilNetwork(state: String, condition: () -> Boolean) {
        val deadline = System.currentTimeMillis() + RECONNECT_TIMEOUT_MS
        while (!condition()) {
            check(System.currentTimeMillis() < deadline) { "The device didn't reach $state within ${RECONNECT_TIMEOUT_MS} ms" }
            Thread.sleep(RECONNECT_POLL_MS)
        }
    }

    private fun shell(command: String) {
        val output = instrumentation.uiAutomation.executeShellCommand(command)
        ParcelFileDescriptor.AutoCloseInputStream(output).use { it.readBytes() } // waits for the command to finish
    }
}
