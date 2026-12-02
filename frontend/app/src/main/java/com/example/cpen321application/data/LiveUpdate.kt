package com.example.cpen321application.data

import java.io.BufferedReader
import java.time.Instant
import org.json.JSONArray
import org.json.JSONObject

/*
 * The live update message the backend pushes to Navigation (#87), as agreed in #85. This file is the app's only copy of it: the
 * classes and the JSON parsing are both here. The backend's is `backend/src/models/live-update.model.ts`. Change
 * both together.
 *
 * {
 *   "live": true,
 *   "updatedAt": "2026-11-18T17:02:30.000Z",
 *   "legs": [{ "legIndex": 1, "matched": true, "departAt": "…", "arriveAt": "…", "delaySeconds": 180, "cancelled": false }],
 *   "alerts": [{ "id": "733912", "header": "…", "description": "…", "effect": "DETOUR", "legIndexes": [1], "activeUntil": null }]
 * }
 */

/**
 * The live times of one transit leg.
 *
 * @property legIndex Which of the trip's legs it is.
 * @property matched Whether TransLink predicted the run this leg rides. When it didn't, the times are the scheduled ones.
 * @property delaySeconds How late the run leaves compared with the plan, negative when early, `null` unless [matched].
 * @property cancelled Whether TransLink cancelled the run (or it skips the boarding stop). The times are then the
 *   scheduled ones. Optional in the message, where missing means `false`.
 */
data class LiveLeg(
    val legIndex: Int,
    val matched: Boolean,
    val departAt: Instant?,
    val arriveAt: Instant?,
    val delaySeconds: Int?,
    val cancelled: Boolean = false,
)

/**
 * A TransLink service alert on some of the trip's transit legs.
 *
 * @property id Stays the same while the alert lasts.
 * @property effect GTFS-RT's name for what it does, like "DETOUR" or "NO_SERVICE".
 * @property activeUntil When it ends, or `null` for until further notice.
 */
data class LiveAlert(
    val id: String,
    val header: String,
    val description: String?,
    val effect: String,
    val legIndexes: List<Int>,
    val activeUntil: Instant?,
)

/**
 * Everything the backend knows live about an active trip.
 *
 * @property live `false` when TransLink's data couldn't be used, so the times are scheduled ones.
 * @property updatedAt When TransLink made the data, `null` when not [live].
 * @property legs Each transit leg from the rider's current leg on.
 * @property alerts Active alerts on those legs.
 */
data class LiveUpdate(
    val live: Boolean,
    val updatedAt: Instant?,
    val legs: List<LiveLeg>,
    val alerts: List<LiveAlert>,
) {
    companion object {
        /** What Navigation shows when the backend can't be reached: scheduled times, nothing live. */
        val NOT_LIVE = LiveUpdate(live = false, updatedAt = null, legs = emptyList(), alerts = emptyList())
    }
}

/** The backend's live update stream. Fails the same way as [ProfileApi]. */
interface LiveUpdateApi {
    /**
     * Opens the live update stream of the user's active trip [tripId], from leg [fromLeg] on, and calls [onUpdate]
     * with the first update and each one the backend pushes after it. Returns when the backend ends the stream, and
     * closes it when cancelled. Throws [UnauthorizedException] on a 401, a 409 [HttpException] when the trip is no
     * longer active, a 404 when it's gone, and [java.io.IOException] when the connection drops.
     */
    suspend fun streamLiveUpdates(sessionToken: String, tripId: String, fromLeg: Int, onUpdate: (LiveUpdate) -> Unit)
}

/**
 * Reads a Server-Sent Events stream line by line, calling [onData] with each event's data until the stream ends.
 *
 * An event is its `data:` lines (joined with newlines) up to a blank line. Comments (`: ping`, the backend's
 * heartbeat) and the other fields (`event:`, `id:`, `retry:`) are skipped. An event cut off by the end of the
 * stream is dropped, as the SSE standard says.
 */
fun readSseData(reader: BufferedReader, onData: (String) -> Unit) {
    val data = mutableListOf<String>()
    while (true) {
        val line = reader.readLine() ?: return
        when {
            line.isEmpty() -> {
                if (data.isNotEmpty()) onData(data.joinToString("\n"))
                data.clear()
            }
            line == "data" -> data.add("")
            line.startsWith("data:") -> data.add(line.removePrefix("data:").removePrefix(" "))
        }
    }
}

/** Parses one event of `GET /api/users/me/trips/:id/live/stream`. */
internal fun JSONObject.toLiveUpdate(): LiveUpdate {
    val legs = getJSONArray("legs")
    val alerts = getJSONArray("alerts")
    return LiveUpdate(
        live = getBoolean("live"),
        updatedAt = instantOrNull("updatedAt"),
        legs = List(legs.length()) { legs.getJSONObject(it).toLiveLeg() },
        alerts = List(alerts.length()) { alerts.getJSONObject(it).toLiveAlert() },
    )
}

private fun JSONObject.toLiveLeg() = LiveLeg(
    legIndex = getInt("legIndex"),
    matched = getBoolean("matched"),
    departAt = instantOrNull("departAt"),
    arriveAt = instantOrNull("arriveAt"),
    delaySeconds = if (isNull("delaySeconds")) null else getInt("delaySeconds"),
    cancelled = optBoolean("cancelled", false), // optional, so a backend without it still parses
)

private fun JSONObject.toLiveAlert() = LiveAlert(
    id = getString("id"),
    header = getString("header"),
    description = if (isNull("description")) null else getString("description"),
    effect = getString("effect"),
    legIndexes = getJSONArray("legIndexes").toInts(),
    activeUntil = instantOrNull("activeUntil"),
)

private fun JSONObject.instantOrNull(key: String): Instant? = if (isNull(key)) null else Instant.parse(getString(key))

private fun JSONArray.toInts() = List(length()) { getInt(it) }
