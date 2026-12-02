package com.example.cpen321application.e2e

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasAnyAncestor
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.isPopup
import androidx.compose.ui.test.junit4.createEmptyComposeRule
import androidx.compose.ui.test.performClick
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.filters.SdkSuppress
import com.example.cpen321application.data.BackendApi
import com.example.cpen321application.data.PlanningPreferences
import com.example.cpen321application.ui.planning.MAX_WALK_CHOICES
import com.example.cpen321application.support.E2E_DESTINATION
import com.example.cpen321application.support.E2E_LOAD_TIMEOUT_MS
import com.example.cpen321application.support.E2E_START
import com.example.cpen321application.support.E2eApp
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

// the max walk chip in Planning, e.g. "Walk ≤ 10 min ▾"
private fun walkChip(minutes: Int) = hasText("Walk ≤ $minutes min", substring = true) and hasClickAction()

/**
 * End-to-end tests for the Set Planning Preferences use case, against the real backend, Google Places and Google
 * Routes, with nothing mocked. Choosing a longest walk in Planning saves it as the user's default; the tests put the
 * account's saved preferences back afterwards.
 */
@SdkSuppress(minSdkVersion = 30) // for `cmd connectivity airplane-mode`
@RunWith(AndroidJUnit4::class)
class PlanningPreferencesTest {
    @get:Rule
    val rule = createEmptyComposeRule()

    private lateinit var app: E2eApp
    private var original: PlanningPreferences? = null // null until setUp has read it, so tearDown can't fail on it
    private var newWalk = 0

    @Before
    fun setUp() {
        app = E2eApp(rule)
        app.resetAccount()
        val saved = preferences()
        original = saved
        newWalk = MAX_WALK_CHOICES.first { it != saved.maxWalkMinutes }
        app.launch()
    }

    @After
    fun tearDown() {
        if (!::app.isInitialized) return // no session, so there's nothing to put back
        app.tearDown()
        original?.let { runBlocking { BackendApi.savePlanningPreferences(app.token, it) } }
    }

    /** Set Planning Preferences, success: a longest walk chosen in Planning is saved, and the next Planning starts from it. */
    @Test
    fun aChosenMaxWalkBecomesTheDefault() {
        openPlanning()

        chooseMaxWalk(newWalk)
        rule.waitUntil(E2E_LOAD_TIMEOUT_MS) { preferences().maxWalkMinutes == newWalk }

        app.close()
        app.launch()
        openPlanning()
        rule.onNode(walkChip(newWalk)).assertIsDisplayed()
    }

    /**
     * Set Planning Preferences, failure: with no connection the chosen walk still applies to this trip, but isn't
     * saved, so the next Planning starts from the saved default.
     */
    @Test
    fun aMaxWalkChosenWithNoConnectionIsNotSaved() {
        openPlanning()
        app.setOnline(false)

        chooseMaxWalk(newWalk)
        rule.onNode(walkChip(newWalk)).assertIsDisplayed() // this trip uses it

        app.setOnline(true)
        val saved = original!!.maxWalkMinutes
        assertEquals(saved, preferences().maxWalkMinutes)
        app.close()
        app.launch()
        openPlanning()
        rule.onNode(walkChip(saved)).assertIsDisplayed()
    }

    // opens Planning to the test's trip and waits for its plan, so the saved preferences have loaded
    private fun openPlanning() {
        app.openPlanningTo(E2E_DESTINATION)
        app.chooseStart(E2E_START)
        app.waitForPlan()
    }

    private fun chooseMaxWalk(minutes: Int) {
        rule.onNode(hasText("Walk ≤", substring = true) and hasClickAction()).performClick()
        rule.onNode(hasText("$minutes min") and hasAnyAncestor(isPopup())).performClick() // the menu, not a route row
    }

    private fun preferences() = runBlocking { BackendApi.getPlanningPreferences(app.token) }
}
