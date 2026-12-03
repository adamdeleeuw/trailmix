package com.example.cpen321application.data

import android.content.Context
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.first
import org.json.JSONArray
import org.json.JSONException
import org.json.JSONObject

/** How many picked places the search bar remembers. */
const val MAX_RECENT_SEARCHES = 5

/** The places the user last picked in a search bar, kept on the device and shown when the bar is focused. */
interface RecentSearchStore {
    /** The remembered places, newest first. */
    suspend fun recent(): List<PlaceSuggestion>

    /** Remembers a picked place, moving it to the front if it's already there. */
    suspend fun add(suggestion: PlaceSuggestion)

    /** Forgets every place, on sign-out, so the next account starts empty. */
    suspend fun clear()
}

/**
 * Puts [suggestion] first in [recent], without a second copy of the same place, and keeps at most
 * [MAX_RECENT_SEARCHES].
 */
fun withRecent(recent: List<PlaceSuggestion>, suggestion: PlaceSuggestion): List<PlaceSuggestion> =
    (listOf(suggestion) + recent.filter { it.placeId != suggestion.placeId }).take(MAX_RECENT_SEARCHES)

private val Context.recentSearches by preferencesDataStore("recent_searches") // excluded from backups in res/xml
private val PLACES = stringPreferencesKey("places")

/** [RecentSearchStore] backed by DataStore, stored as a JSON array. */
class DataStoreRecentSearchStore(private val context: Context) : RecentSearchStore {
    override suspend fun recent(): List<PlaceSuggestion> =
        context.recentSearches.data.first()[PLACES]?.let(::parsePlaces).orEmpty()

    override suspend fun add(suggestion: PlaceSuggestion) {
        context.recentSearches.edit { prefs ->
            val places = withRecent(prefs[PLACES]?.let(::parsePlaces).orEmpty(), suggestion)
            prefs[PLACES] = JSONArray(places.map(::placeJson)).toString()
        }
    }

    override suspend fun clear() {
        context.recentSearches.edit { it.remove(PLACES) }
    }

    private fun placeJson(place: PlaceSuggestion) = JSONObject()
        .put("placeId", place.placeId)
        .put("name", place.name)
        .put("description", place.description)

    // a damaged list is dropped rather than crashing the search bar
    private fun parsePlaces(json: String): List<PlaceSuggestion> = try {
        val array = JSONArray(json)
        List(array.length()) { index ->
            val place = array.getJSONObject(index)
            PlaceSuggestion(place.getString("placeId"), place.getString("name"), place.getString("description"))
        }
    } catch (e: JSONException) {
        emptyList()
    }
}
