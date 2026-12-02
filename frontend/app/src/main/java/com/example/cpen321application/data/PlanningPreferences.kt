package com.example.cpen321application.data

import org.json.JSONArray
import org.json.JSONObject

const val DEFAULT_MAX_WALK_MINUTES = 10
const val DEFAULT_COST_VS_TIME = 50

/** The user's saved Planner defaults. */
data class PlanningPreferences(
    val costVsTime: Int,
    val defaultModes: Set<TripMode>,
    val maxWalkMinutes: Int,
)

/** What a new account starts with, and what Planning uses when the saved ones can't be loaded. */
val DEFAULT_PLANNING_PREFERENCES = PlanningPreferences(DEFAULT_COST_VS_TIME, DEFAULT_TRIP_MODES, DEFAULT_MAX_WALK_MINUTES)

/** Reads and saves the user's [PlanningPreferences]. Throws like [PlannerApi]. */
interface PlanningPreferencesApi {
    suspend fun getPlanningPreferences(sessionToken: String?): PlanningPreferences

    suspend fun savePlanningPreferences(sessionToken: String?, preferences: PlanningPreferences): PlanningPreferences
}

/** The body for PUT /api/users/me/planning-preferences. */
internal fun PlanningPreferences.toJson(): JSONObject = JSONObject()
    .put("costVsTime", costVsTime)
    .put("defaultModes", JSONArray(TripMode.entries.filter { it in defaultModes }.map { it.name }))
    .put("maxWalkMinutes", maxWalkMinutes)

/**
 * Reads the Planner defaults from an account (`GET /api/users/me`'s `user`). Fields an older
 * backend doesn't send fall back to the defaults, and modes this app doesn't know are skipped.
 */
internal fun JSONObject.toPlanningPreferences(): PlanningPreferences {
    val modes = optJSONArray("defaultModes").strings().mapNotNull { name -> TripMode.entries.find { it.name == name } }
    return PlanningPreferences(
        costVsTime = optInt("costVsTime", DEFAULT_COST_VS_TIME),
        defaultModes = modes.toSet().ifEmpty { DEFAULT_TRIP_MODES },
        maxWalkMinutes = optInt("maxWalkMinutes", DEFAULT_MAX_WALK_MINUTES),
    )
}
