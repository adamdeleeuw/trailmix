package com.example.cpen321application.e2e

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createEmptyComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextReplacement
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.filters.SdkSuppress
import com.example.cpen321application.data.BackendApi
import com.example.cpen321application.data.ParkingSpot
import com.example.cpen321application.data.ParkingSpotDetails
import com.example.cpen321application.support.E2eApp
import com.example.cpen321application.ui.SAVE_OFFLINE
import com.example.cpen321application.ui.map.MAX_PARKING_SPOTS
import com.example.cpen321application.ui.map.SPOT_ALREADY_SAVED
import com.example.cpen321application.ui.map.SPOT_LIMIT
import com.google.android.gms.maps.model.LatLng
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

private const val SPOT_PLACE = "Metropolis at Metrotown"
private const val TEST_SPOT = "Trailmix e2e save spot"
private const val FILLER_PREFIX = "Trailmix e2e filler " // dropped pins that fill the account up to the limit
private const val TEST_SPOTS_PREFIX = "Trailmix e2e " // everything these tests save, so cleanup removes only theirs
private const val FILLER_LAT = 49.20
private const val FILLER_LNG = -123.10
private const val FILLER_STEP_DEGREES = 0.001 // about 110 m apart

private val SAVE_AS_SPOT = hasText("Save as parking spot") and hasClickAction() // the sheet's button, not the dialog's title
private val NAME_FIELD = hasText("Name") and hasSetTextAction()

/**
 * End-to-end tests for the failure scenarios of the Save Parking Spot use case (its success scenario is in
 * [ParkingSpotTest] and [PlanTripTest]), against the real backend and Google Places, with nothing mocked. The account
 * must be a test account: setUp removes all its parking spots, and every spot the tests save is removed afterwards.
 */
@SdkSuppress(minSdkVersion = 30) // for `cmd connectivity airplane-mode`
@RunWith(AndroidJUnit4::class)
class SaveParkingSpotTest {
    @get:Rule
    val rule = createEmptyComposeRule()

    private lateinit var app: E2eApp

    @Before
    fun setUp() {
        app = E2eApp(rule)
        app.resetAccount() // no spots, including any left behind by a run that stopped early
    }

    @After
    fun tearDown() {
        if (!::app.isInitialized) return // no session, so there's nothing to clean up
        app.tearDown()
        removeTestSpots()
    }

    /** Save Parking Spot, failure 4a: with 20 spots saved, the app says to remove one first and opens no dialog. */
    @Test
    fun aTwentyFirstSpotIsRefused() {
        val existing = spots().size
        runBlocking {
            for (index in existing until MAX_PARKING_SPOTS) {
                val pin = LatLng(FILLER_LAT + index * FILLER_STEP_DEGREES, FILLER_LNG)
                BackendApi.saveParkingSpot(app.token, pin, null, ParkingSpotDetails("$FILLER_PREFIX$index", null, null, true))
            }
        }
        app.launch() // loads the 20 spots

        app.pickPlace(SPOT_PLACE)
        app.waitFor(SAVE_AS_SPOT)
        rule.onNode(SAVE_AS_SPOT).performClick()

        app.waitForText(SPOT_LIMIT)
        rule.onNode(NAME_FIELD).assertDoesNotExist()
        assertEquals(MAX_PARKING_SPOTS, spots().size)
    }

    /**
     * Save Parking Spot, failure 4b: the place was saved on another device after the app loaded its spots, so the
     * backend refuses the save and the app says the place is already a spot.
     */
    @Test
    fun aPlaceAlreadySavedIsRefused() {
        // learns the place's Google ID by saving it once through the app, then forgets it again
        app.launch()
        app.saveSpot(SPOT_PLACE, TEST_SPOT)
        val placeId = testSpots().single().placeId
        removeTestSpots()
        app.close()
        app.launch() // loads no spot for the place
        app.pickPlace(SPOT_PLACE)
        app.waitFor(SAVE_AS_SPOT)
        val location = runBlocking {
            // "another device" saves it while the sheet is open
            BackendApi.saveParkingSpot(app.token, LatLng(FILLER_LAT, FILLER_LNG), placeId, ParkingSpotDetails(TEST_SPOT, null, null, true))
        }.location

        rule.onNode(SAVE_AS_SPOT).performClick()
        rule.onNodeWithText("Save").performClick()

        app.waitForText(SPOT_ALREADY_SAVED)
        rule.onNode(NAME_FIELD).assertIsDisplayed() // the dialog stays open
        assertEquals(listOf(location), testSpots().map { it.location })
    }

    /** Save Parking Spot, failure 4c: with no connection, the app says so, keeps the dialog open and saves nothing. */
    @Test
    fun savingWithNoConnectionKeepsTheDialogOpen() {
        app.launch()
        app.pickPlace(SPOT_PLACE)
        app.waitFor(SAVE_AS_SPOT)
        rule.onNode(SAVE_AS_SPOT).performClick()
        rule.onNode(NAME_FIELD).performTextReplacement(TEST_SPOT)
        app.setOnline(false)

        rule.onNodeWithText("Save").performClick()

        app.waitForText(SAVE_OFFLINE)
        rule.onNode(NAME_FIELD).assertIsDisplayed()
        app.setOnline(true)
        assertEquals(emptyList<ParkingSpot>(), testSpots())
    }

    private fun spots() = runBlocking { BackendApi.getParkingSpots(app.token) }

    private fun testSpots() = spots().filter { it.details.label == TEST_SPOT }

    // deletes the spots these tests saved, straight through the backend
    private fun removeTestSpots() = runBlocking {
        BackendApi.getParkingSpots(app.token)
            .filter { it.details.label.startsWith(TEST_SPOTS_PREFIX) }
            .forEach { BackendApi.deleteParkingSpot(app.token, it.id) }
    }
}
