package com.example.cpen321application.e2e

import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createEmptyComposeRule
import androidx.compose.ui.test.onFirst
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextReplacement
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.filters.SdkSuppress
import com.example.cpen321application.support.E2E_DESTINATION
import com.example.cpen321application.support.E2eApp
import com.example.cpen321application.ui.map.NO_PLACES
import com.example.cpen321application.ui.map.RECENT_SEARCHES
import com.example.cpen321application.ui.map.SEARCH_FAILED
import org.junit.After
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

private const val NONSENSE = "qxzqjv wqpzkx" // letters no place in Metro Vancouver is called

private val SUGGESTION = hasText(E2E_DESTINATION, substring = true) and hasClickAction() and !hasSetTextAction()

/**
 * End-to-end tests for the failure scenarios of the Search Places use case (its success scenario runs in every other
 * end-to-end test) and its recent places, against the real Google Places API, with nothing mocked.
 */
@SdkSuppress(minSdkVersion = 30) // for `cmd connectivity airplane-mode`
@RunWith(AndroidJUnit4::class)
class SearchPlacesTest {
    @get:Rule
    val rule = createEmptyComposeRule()

    private lateinit var app: E2eApp

    @Before
    fun setUp() {
        app = E2eApp(rule)
        app.resetAccount()
        app.launch()
    }

    @After
    fun tearDown() {
        if (!::app.isInitialized) return // no session, so there's nothing to clean up
        app.tearDown()
    }

    /** Search Places, failure: Google finds nothing, so the app says "No places found" and offers no suggestion. */
    @Test
    fun aSearchWithNoMatchesSaysSo() {
        rule.onNode(hasSetTextAction()).performTextReplacement(NONSENSE)

        app.waitForText(NO_PLACES)
        rule.onNode(hasText(NONSENSE, substring = true) and hasClickAction() and !hasSetTextAction()).assertDoesNotExist()
    }

    /** Search Places, failure: with no connection, the app says it couldn't search, and Retry works once it's back. */
    @Test
    fun aSearchWithNoConnectionOffersRetry() {
        app.setOnline(false)

        rule.onNode(hasSetTextAction()).performTextReplacement(E2E_DESTINATION)

        app.waitForText(SEARCH_FAILED)
        app.setOnline(true)
        rule.onNodeWithText("Retry").performClick()
        app.waitFor(SUGGESTION)
    }

    /**
     * Search Places, recent places: a picked place is listed under "Recent" when the empty search bar is focused, and
     * tapping it opens the place again.
     */
    @Test
    fun aPickedPlaceIsListedUnderRecent() {
        app.pickPlace(E2E_DESTINATION)
        app.waitFor(hasText("Directions"))
        app.clearSearch()

        rule.onNode(hasSetTextAction()).performClick() // focus the empty bar
        app.waitForText(RECENT_SEARCHES)
        rule.onAllNodes(SUGGESTION).onFirst().performClick()
        app.waitFor(hasText("Directions"))
    }
}
