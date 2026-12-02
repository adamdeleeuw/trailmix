package com.example.cpen321application.e2e

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsNotEnabled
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
import com.example.cpen321application.data.RateUnit
import com.example.cpen321application.ui.map.LABEL_REQUIRED
import com.example.cpen321application.ui.map.REMOVE_FAILED
import com.example.cpen321application.ui.map.SPOT_REMOVED
import com.example.cpen321application.support.E2eApp
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

private const val SPOT_PLACE = "Metropolis at Metrotown"
private const val TEST_SPOT = "Trailmix e2e edit spot" // the label these tests save, so cleanup removes only theirs
private const val EDITED_SPOT = "Trailmix e2e edited spot"
private const val TEST_SPOTS_PREFIX = "Trailmix e2e ed"
private const val EDITED_COST_CENTS = 300

private val SAVE_BUTTON = hasText("Save") and hasClickAction()

/**
 * End-to-end tests for the Edit Parking Spot and Remove Parking Spot use cases, against the real backend and Google
 * Places, with nothing mocked. Each test saves its own spot through the app first, and any spot it leaves behind is
 * removed through the backend afterwards.
 */
@SdkSuppress(minSdkVersion = 30) // for `cmd connectivity airplane-mode`
@RunWith(AndroidJUnit4::class)
class ParkingSpotTest {
    @get:Rule
    val rule = createEmptyComposeRule()

    private lateinit var app: E2eApp

    @Before
    fun setUp() {
        app = E2eApp(rule)
        app.resetAccount() // removes spots left behind by a run that stopped early
        app.launch()
        app.saveSpot(SPOT_PLACE, TEST_SPOT)
    }

    @After
    fun tearDown() {
        if (!::app.isInitialized) return // no session, so there's nothing to clean up
        app.tearDown()
        removeTestSpots()
    }

    /** Edit Parking Spot, success: a new name and a cost per hour are saved and shown on the spot's sheet. */
    @Test
    fun editingASpotSavesItsNewDetails() {
        rule.onNode(hasText("Edit") and hasClickAction()).performClick()
        app.waitForText("Edit parking spot")
        rule.onNode(hasText("Name") and hasSetTextAction()).performTextReplacement(EDITED_SPOT)
        rule.onNode(hasText("Parking cost") and hasSetTextAction()).performTextReplacement("3")
        rule.onNodeWithText("per hour").performClick()
        rule.onNode(SAVE_BUTTON).performClick()

        app.waitForText(EDITED_SPOT)
        rule.onNodeWithText("Edit parking spot").assertDoesNotExist()
        rule.onNodeWithText("$3.00 per hour").assertIsDisplayed()
        val spot = testSpot()
        assertNotNull(spot)
        assertEquals(EDITED_SPOT, spot?.details?.label)
        assertEquals(EDITED_COST_CENTS, spot?.details?.rateCents)
        assertEquals(RateUnit.HOUR, spot?.details?.ratePer)
    }

    /** Edit Parking Spot, failure: a blank name is marked and Save stays disabled, so nothing changes. */
    @Test
    fun aBlankNameCantBeSaved() {
        rule.onNode(hasText("Edit") and hasClickAction()).performClick()
        app.waitForText("Edit parking spot")
        rule.onNode(hasText("Name") and hasSetTextAction()).performTextReplacement("")

        rule.onNodeWithText(LABEL_REQUIRED).assertIsDisplayed()
        rule.onNode(SAVE_BUTTON).assertIsNotEnabled()
        rule.onNodeWithText("Cancel").performClick()
        assertEquals(TEST_SPOT, testSpot()?.details?.label)
    }

    /** Remove Parking Spot, success: after confirming, the spot is removed and the place can be saved again. */
    @Test
    fun removingASpotDeletesIt() {
        rule.onNodeWithText("Remove parking spot").performClick()
        app.waitForText("Remove this parking spot?")
        rule.onNode(hasText("Remove") and hasClickAction()).performClick()

        app.waitForText(SPOT_REMOVED)
        app.waitFor(hasText("Save as parking spot") and hasClickAction())
        assertNull(testSpot())
    }

    /** Remove Parking Spot, failure: with no connection, the app says so and the spot stays saved. */
    @Test
    fun removingWithNoConnectionKeepsTheSpot() {
        app.setOnline(false)
        rule.onNodeWithText("Remove parking spot").performClick()
        app.waitForText("Remove this parking spot?")
        rule.onNode(hasText("Remove") and hasClickAction()).performClick()

        app.waitForText(REMOVE_FAILED)
        rule.onNodeWithText("Remove parking spot").assertIsDisplayed()
        app.setOnline(true)
        assertNotNull(testSpot())
    }

    private fun testSpot(): ParkingSpot? =
        runBlocking { BackendApi.getParkingSpots(app.token) }.singleOrNull { it.details.label.startsWith(TEST_SPOTS_PREFIX) }

    // deletes the spots these tests saved, straight through the backend
    private fun removeTestSpots() = runBlocking {
        BackendApi.getParkingSpots(app.token)
            .filter { it.details.label.startsWith(TEST_SPOTS_PREFIX) }
            .forEach { BackendApi.deleteParkingSpot(app.token, it.id) }
    }
}
