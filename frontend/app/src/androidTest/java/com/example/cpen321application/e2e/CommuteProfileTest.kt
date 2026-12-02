package com.example.cpen321application.e2e

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createEmptyComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.test.performTextReplacement
import androidx.compose.ui.test.hasAnyAncestor
import androidx.compose.ui.test.isDialog
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.filters.SdkSuppress
import com.example.cpen321application.data.BackendApi
import com.example.cpen321application.data.FareType
import com.example.cpen321application.data.Profile
import com.example.cpen321application.data.Transit
import com.example.cpen321application.data.User
import com.example.cpen321application.ui.SAVE_OFFLINE
import com.example.cpen321application.ui.commute.CHOOSE_AN_OPTION
import com.example.cpen321application.ui.commute.REQUIRED
import com.example.cpen321application.ui.commute.TransitChoice
import com.example.cpen321application.ui.commute.fareDescription
import com.example.cpen321application.ui.profile.GAS_PRICE_OUT_OF_RANGE
import com.example.cpen321application.ui.profile.fuelDescription
import com.example.cpen321application.ui.profile.gasPriceDescription
import com.example.cpen321application.support.E2E_LOAD_TIMEOUT_MS
import com.example.cpen321application.support.E2E_PROFILE_TAB
import com.example.cpen321application.support.E2eApp
import java.time.ZoneId
import kotlin.math.roundToInt
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

private const val NEW_GAS_PRICE = 189.9
private const val NEW_GAS_DIGITS = "1899" // the gas price field places the decimal before the last digit
private const val TOO_LOW_GAS_DIGITS = "300" // 30.0 ¢/L, under the 50.0 minimum
private const val DIGITS_PER_CENT = 10
private const val DIGITS_PER_UNIT = 10 // fuel consumption has one decimal too
private const val GAS_LABEL = "Price (¢/L)"
private const val FUEL_LABEL = "Fuel consumption (L/100 km)"

/**
 * End-to-end tests for the View Profile, Edit Vehicle (its failures), Edit Transit and Update Gas Price use cases,
 * against the real backend, with nothing mocked. The account must have finished the questionnaire and have a car (the
 * gas price is only offered to drivers). Each test puts back the profile it changed; a changed gas price is put back as the same price, saved again.
 */
@SdkSuppress(minSdkVersion = 30) // for `cmd connectivity airplane-mode`
@RunWith(AndroidJUnit4::class)
class CommuteProfileTest {
    @get:Rule
    val rule = createEmptyComposeRule()

    private lateinit var app: E2eApp
    private lateinit var user: User

    @Before
    fun setUp() {
        app = E2eApp(rule)
        app.resetAccount() // gives the account a car if a stopped run left it without one
        user = me()
        assertNotNull("The test account must have a car", user.vehicle)
        app.launch()
    }

    @After
    fun tearDown() {
        if (!::app.isInitialized) return // no session, so there's nothing to put back
        app.tearDown()
        if (!::user.isInitialized) return // setUp stopped before reading the profile, so nothing was changed
        runBlocking {
            BackendApi.saveProfile(app.token, Profile(user.timezone ?: ZoneId.systemDefault().id, user.vehicle, user.transit))
            val price = user.lastGasPrice
            if (price != null && me().lastGasPrice?.centsPerLitre != price.centsPerLitre) {
                BackendApi.saveGasPrice(app.token, price.centsPerLitre)
            }
        }
    }

    /** View Profile, success: the Profile tab shows the account, car, transit fare and last gas price. */
    @Test
    fun profileShowsTheSavedCommuteDetails() {
        openProfile()

        val vehicle = user.vehicle!!
        for (text in listOfNotNull(
            user.name,
            user.email,
            "${vehicle.make} ${vehicle.model}",
            fareDescription(user.transit) ?: "You don't take transit",
            user.lastGasPrice?.let { gasPriceDescription(it, user.timezone) } ?: "Not set",
        )) {
            rule.onNodeWithText(text).performScrollTo().assertIsDisplayed()
        }
        // shares a line with the car's colour, e.g. "Red · 7.2 L/100 km"
        rule.onNodeWithText(fuelDescription(vehicle), substring = true).performScrollTo().assertIsDisplayed()
    }

    /** View Profile, failure: with no connection the profile can't load, and Retry loads it once it's back. */
    @Test
    fun profileWithNoConnectionOffersRetry() {
        app.setOnline(false)
        rule.onNode(E2E_PROFILE_TAB).performClick()
        app.waitForText("Couldn't load your profile.")

        app.setOnline(true)
        rule.onNodeWithText("Retry").performClick()
        app.waitForText(user.email)
    }

    /** Edit Vehicle, failure: a driver's fuel consumption left blank is marked "Required", and nothing is saved. */
    @Test
    fun aBlankFuelConsumptionCantBeSaved() {
        openEditVehicle()

        clearDigits(FUEL_LABEL, (user.vehicle!!.litresPer100km * DIGITS_PER_UNIT).roundToInt().toString())
        rule.onNodeWithText("Save").performClick()

        rule.onNodeWithText(REQUIRED).performScrollTo().assertIsDisplayed()
        rule.onNodeWithText("Edit vehicle").assertIsDisplayed()
        assertEquals(user.vehicle, me().vehicle)
        leaveWithoutSaving()
    }

    /** Edit Vehicle, failure: with no connection, saving shows the connection message and stays on Edit vehicle. */
    @Test
    fun savingTheVehicleWithNoConnectionShowsTheMessage() {
        openEditVehicle()
        app.setOnline(false)

        rule.onNodeWithText("Save").performClick()

        app.waitForText(SAVE_OFFLINE)
        rule.onNodeWithText("Edit vehicle").assertIsDisplayed()
        app.setOnline(true)
        assertEquals(user.vehicle, me().vehicle)
    }

    /** Edit Transit, success: a new fare type is saved and shown on the Profile tab. */
    @Test
    fun editingTransitSavesTheNewFare() {
        val choice = if (user.transit?.fareType == FareType.UPASS) TransitChoice.CONTACTLESS else TransitChoice.UPASS
        openEditTransit()

        rule.onNodeWithText(choice.label).performClick()
        rule.onNodeWithText("Save").performClick()

        rule.waitUntil(E2E_LOAD_TIMEOUT_MS) { !app.exists(hasText("Edit transit")) } // saved, back on Profile
        rule.onNodeWithText(fareDescription(Transit(choice.fareType!!, null))!!).performScrollTo().assertIsDisplayed()
        assertEquals(choice.fareType, me().transit?.fareType)
    }

    /** Edit Transit, failure: an adult monthly pass without its zones is marked, and nothing is saved. */
    @Test
    fun aMonthlyPassWithoutZonesCantBeSaved() {
        val contactless = Transit(FareType.CONTACTLESS, null) // a fare with no zones, so choosing the pass has none
        runBlocking { BackendApi.saveProfile(app.token, Profile(user.timezone ?: ZoneId.systemDefault().id, user.vehicle, contactless)) }
        openEditTransit()

        rule.onNodeWithText(TransitChoice.ADULT_MONTHLY_PASS.label).performClick()
        rule.onNodeWithText("Save").performClick()

        rule.onNodeWithText(CHOOSE_AN_OPTION).performScrollTo().assertIsDisplayed()
        rule.onNodeWithText("Edit transit").assertIsDisplayed()
        assertEquals(contactless, me().transit)
        leaveWithoutSaving()
    }

    /** Update Gas Price, success: a new price is saved, and Profile shows it with today's date. */
    @Test
    fun updatingTheGasPriceSavesIt() {
        openGasPrice()

        typeGasDigits(NEW_GAS_DIGITS)
        rule.onNodeWithText("Save").performClick()

        app.waitForText("189.9 ¢/L, updated")
        rule.onNodeWithText("Price (¢/L)").assertDoesNotExist() // the dialog closed
        assertEquals(NEW_GAS_PRICE, me().lastGasPrice?.centsPerLitre ?: 0.0, 0.001)
    }

    /** Update Gas Price, failure: a price outside 50.0–400.0 ¢/L is marked, the dialog stays open, and nothing is saved. */
    @Test
    fun aGasPriceOutOfRangeIsRejected() {
        openGasPrice()

        typeGasDigits(TOO_LOW_GAS_DIGITS)
        rule.onNodeWithText("Save").performClick()

        rule.onNodeWithText(GAS_PRICE_OUT_OF_RANGE).assertIsDisplayed()
        rule.onNode(hasText("Last gas price") and hasAnyAncestor(isDialog())).assertIsDisplayed() // not the Profile row
        assertEquals(user.lastGasPrice?.centsPerLitre, me().lastGasPrice?.centsPerLitre)
        rule.onNodeWithText("Cancel").performClick()
    }

    // the header's Back, which asks "Discard changes?" with unsaved changes. The system Back would close the keyboard
    // first while a field has focus, so it's not used here
    private fun leaveWithoutSaving() {
        rule.onNodeWithContentDescription("Back").performClick()
        rule.onNodeWithText("Discard").performClick()
        app.waitForText("Commute settings") // back on the Profile tab
    }

    private fun openProfile() {
        rule.onNode(E2E_PROFILE_TAB).performClick()
        app.waitForText(user.email)
    }

    // Vehicle's Edit, the first section's
    private fun openEditVehicle() {
        openProfile()
        rule.onAllNodesWithText("Edit")[0].performClick()
        app.waitForText("Do you drive?")
    }

    // Transit's Edit, the second section's
    private fun openEditTransit() {
        openProfile()
        rule.onAllNodesWithText("Edit")[1].performClick()
        app.waitForText("How do you usually pay for transit?")
    }

    private fun openGasPrice() {
        openProfile()
        rule.onNode(hasText("Update") and hasClickAction()).performScrollTo().performClick()
        app.waitForText("Price (¢/L)")
    }

    // the field takes one digit at a time, as a keyboard types them, so the saved price is deleted digit by digit first
    private fun typeGasDigits(digits: String) {
        clearDigits(GAS_LABEL, user.lastGasPrice?.let { (it.centsPerLitre * DIGITS_PER_CENT).roundToInt().toString() }.orEmpty())
        val field = rule.onNode(hasText(GAS_LABEL) and hasSetTextAction())
        digits.forEach { field.performTextInput(it.toString()) }
    }

    // deletes the [digits] a decimal field labelled [label] holds, one at a time, as backspace would
    private fun clearDigits(label: String, digits: String) {
        val field = rule.onNode(hasText(label) and hasSetTextAction())
        var current = digits
        while (current.isNotEmpty()) {
            current = current.dropLast(1)
            field.performTextReplacement(current)
        }
    }

    private fun me() = runBlocking { BackendApi.getMe(app.token) }
}
