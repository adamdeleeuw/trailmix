package com.example.cpen321application

import com.example.cpen321application.data.PlaceDetails
import com.example.cpen321application.data.PlaceSearch
import com.example.cpen321application.data.PlaceSearchException
import com.example.cpen321application.data.PlaceSuggestion
import com.example.cpen321application.data.RecentSearchStore
import com.example.cpen321application.data.withRecent
import com.example.cpen321application.ui.map.MapSearchViewModel
import com.example.cpen321application.ui.map.SearchStatus
import com.google.android.gms.maps.model.LatLng
import java.io.IOException
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

private val NORTH_PARKADE = PlaceSuggestion("north", "UBC North Parkade", "Vancouver, BC")
private val NORTH_PARKADE_DETAILS =
    PlaceDetails("north", "UBC North Parkade", "6115 Student Union Blvd", LatLng(49.2697, -123.2513))

/** In-memory place search. Set [failure] to make every call throw it, or [results] for what it finds. */
class FakePlaceSearch : PlaceSearch {
    var results = listOf(NORTH_PARKADE)
    var failure: IOException? = null
    var address: String? = "123 Side St"
    var pendingAddress: CompletableDeferred<Unit>? = null // holds address lookups open until completed
    val queries = mutableListOf<String>()

    override suspend fun suggest(query: String): List<PlaceSuggestion> {
        queries += query
        failure?.let { throw it }
        return results
    }

    override suspend fun details(placeId: String): PlaceDetails {
        failure?.let { throw it }
        return NORTH_PARKADE_DETAILS
    }

    override suspend fun nearestAddress(location: LatLng): String? {
        pendingAddress?.await()
        return address
    }
}

private val WATERFRONT = PlaceSuggestion("waterfront", "Waterfront", "Vancouver, BC")

/** In-memory [RecentSearchStore]. Set [failure] to make every call throw it. */
class FakeRecentSearchStore : RecentSearchStore {
    var places = emptyList<PlaceSuggestion>()
    var failure: IOException? = null

    override suspend fun recent(): List<PlaceSuggestion> {
        failure?.let { throw it }
        return places
    }

    override suspend fun add(suggestion: PlaceSuggestion) {
        failure?.let { throw it }
        places = withRecent(places, suggestion)
    }

    override suspend fun clear() {
        places = emptyList()
    }
}

@OptIn(ExperimentalCoroutinesApi::class)
class MapSearchViewModelTest {
    private val places = FakePlaceSearch()
    private val recents = FakeRecentSearchStore()
    private lateinit var viewModel: MapSearchViewModel // built after the test dispatcher is set

    @Before
    fun setUp() {
        Dispatchers.setMain(UnconfinedTestDispatcher())
        viewModel = MapSearchViewModel(places, recents, debounceMs = 0)
    }

    @After
    fun tearDown() = Dispatchers.resetMain()

    @Test
    fun suggestionsStartAfterTwoCharacters() {
        viewModel.changeQuery("U")
        assertEquals(SearchStatus.IDLE, viewModel.status)
        assertTrue(places.queries.isEmpty())

        viewModel.changeQuery("UB")
        assertEquals(SearchStatus.RESULTS, viewModel.status)
        assertEquals(listOf(NORTH_PARKADE), viewModel.suggestions)
        assertEquals(listOf("UB"), places.queries)
    }

    @Test
    fun noSuggestionsShowsNoPlacesFound() {
        places.results = emptyList()
        viewModel.changeQuery("zzzz")
        assertEquals(SearchStatus.NO_RESULTS, viewModel.status)
    }

    @Test
    fun networkErrorCanBeRetried() {
        places.failure = PlaceSearchException()
        viewModel.changeQuery("UBC")
        assertEquals(SearchStatus.FAILED, viewModel.status)
        assertTrue(viewModel.suggestions.isEmpty())

        places.failure = null
        viewModel.retry()
        assertEquals(SearchStatus.RESULTS, viewModel.status)
        assertEquals("UBC", viewModel.query) // the user's text is kept
    }

    @Test
    fun pickingASuggestionHidesTheListAndReturnsThePlace() {
        var picked: PlaceDetails? = null
        viewModel.changeQuery("UBC")
        viewModel.pick(NORTH_PARKADE) { picked = it }

        assertEquals(NORTH_PARKADE_DETAILS, picked)
        assertEquals("UBC North Parkade", viewModel.query)
        assertTrue(viewModel.suggestions.isEmpty())
        assertEquals(SearchStatus.IDLE, viewModel.status)
    }

    @Test
    fun failedPickShowsTheConnectionError() {
        var picked: PlaceDetails? = null
        viewModel.changeQuery("UBC")
        places.failure = PlaceSearchException()
        viewModel.pick(NORTH_PARKADE) { picked = it }

        assertNull(picked)
        assertEquals(SearchStatus.FAILED, viewModel.status)
    }

    @Test
    fun clearingEmptiesTheSearch() {
        viewModel.changeQuery("UBC")
        assertTrue(viewModel.isActive)

        viewModel.clear()
        assertFalse(viewModel.isActive)
        assertEquals("", viewModel.query)
        assertTrue(viewModel.suggestions.isEmpty())
        assertEquals(SearchStatus.IDLE, viewModel.status)
    }

    @Test
    fun shorteningBelowTwoCharactersHidesTheList() {
        viewModel.changeQuery("UBC")
        viewModel.changeQuery("U")
        assertTrue(viewModel.suggestions.isEmpty())
        assertEquals(SearchStatus.IDLE, viewModel.status)
    }

    @Test
    fun focusingTheEmptyBarShowsRecentPlaces() {
        recents.places = listOf(WATERFRONT)
        assertFalse(viewModel.showsRecents) // not focused yet

        viewModel.setFocused(true)
        assertTrue(viewModel.showsRecents)
        assertEquals(listOf(WATERFRONT), viewModel.recentSearches)

        viewModel.changeQuery("U")
        assertFalse(viewModel.showsRecents) // typing replaces them

        viewModel.clear()
        assertTrue(viewModel.showsRecents)

        viewModel.setFocused(false)
        assertFalse(viewModel.showsRecents)
    }

    @Test
    fun noRecentPlacesShowsNothing() {
        viewModel.setFocused(true)
        assertFalse(viewModel.showsRecents)
    }

    @Test
    fun pickingRemembersThePlaceFirstAndOnce() {
        recents.places = listOf(NORTH_PARKADE, WATERFRONT)
        viewModel.setFocused(true)
        viewModel.pick(WATERFRONT) {}

        assertEquals(listOf(WATERFRONT, NORTH_PARKADE), recents.places)
        assertEquals(listOf(WATERFRONT, NORTH_PARKADE), viewModel.recentSearches)
    }

    @Test
    fun failedPickIsNotRemembered() {
        places.failure = PlaceSearchException()
        viewModel.pick(WATERFRONT) {}
        assertTrue(recents.places.isEmpty())
    }

    @Test
    fun brokenStoreStillPicksAndKeepsTheList() {
        var picked: PlaceDetails? = null
        recents.failure = IOException("disk full")
        viewModel.setFocused(true)
        viewModel.pick(NORTH_PARKADE) { picked = it }

        assertEquals(NORTH_PARKADE_DETAILS, picked)
        assertEquals(listOf(NORTH_PARKADE), viewModel.recentSearches) // kept for this session
    }

    @Test
    fun recentPlacesAreCapped() {
        val many = (1..8).map { PlaceSuggestion("id$it", "Place $it", "") }
        val kept = many.fold(emptyList<PlaceSuggestion>(), ::withRecent)
        assertEquals(many.takeLast(5).reversed(), kept)
    }
}
