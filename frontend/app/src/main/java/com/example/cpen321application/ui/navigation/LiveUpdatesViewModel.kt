package com.example.cpen321application.ui.navigation

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import com.example.cpen321application.data.HttpException
import com.example.cpen321application.data.LiveUpdate
import com.example.cpen321application.data.LiveUpdateApi
import com.example.cpen321application.data.SessionStore
import com.example.cpen321application.data.UnauthorizedException
import java.io.IOException
import java.net.HttpURLConnection.HTTP_CONFLICT
import java.net.HttpURLConnection.HTTP_NOT_FOUND
import kotlinx.coroutines.delay

/** How long Navigation waits before reconnecting to a live stream that dropped, doubling each time it fails again (#87). */
const val LIVE_RECONNECT_MIN_MS = 1_000L

/** The longest wait between reconnects, so a long outage still retries twice a minute. */
const val LIVE_RECONNECT_MAX_MS = 30_000L

/**
 * TransLink's live times and alerts for the active trip (#87), pushed by the backend while Navigation is on screen.
 *
 * [stream] runs until it's cancelled, so Navigation runs it in an effect tied to the trip, the current leg and the
 * screen being started: leaving Navigation, moving to another leg or putting the app in the background closes the
 * stream, and the backend stops polling TransLink two minutes later. The last update is kept here, so rotating the
 * screen doesn't lose it.
 */
class LiveUpdatesViewModel(private val api: LiveUpdateApi, private val store: SessionStore) : ViewModel() {
    private var tripId: String? = null

    /** The latest update for the trip [stream] was last called with, or `null` before the first one. */
    var update by mutableStateOf<LiveUpdate?>(null)
        private set

    /**
     * Opens the live update stream of [tripId] from leg [fromLeg] on, and keeps [update] current until cancelled.
     *
     * The backend sends an update at once and then only when it changes. When the stream drops or the backend can't
     * be reached, the update says not live but keeps the alerts already shown, so a dropped connection doesn't make
     * the banner flicker, and the stream is reopened after [LIVE_RECONNECT_MIN_MS], doubling up to
     * [LIVE_RECONNECT_MAX_MS] while it keeps failing. Stops when the session is invalid (calling [onUnauthorized]) or
     * the trip is no longer active.
     */
    suspend fun stream(tripId: String, fromLeg: Int, onUnauthorized: () -> Unit) {
        if (this.tripId != tripId) {
            this.tripId = tripId
            update = null // another trip's times and alerts don't apply
        }
        var wait = LIVE_RECONNECT_MIN_MS
        while (true) {
            val token = store.token()
            if (token == null) {
                onUnauthorized()
                return
            }
            try {
                api.streamLiveUpdates(token, tripId, fromLeg) {
                    update = it
                    wait = LIVE_RECONNECT_MIN_MS // the connection works, so the next drop retries quickly
                }
                // the backend ended the stream, e.g. the trip ended elsewhere; reconnecting finds out why
            } catch (e: UnauthorizedException) {
                onUnauthorized()
                return
            } catch (e: HttpException) {
                if (e.code == HTTP_NOT_FOUND || e.code == HTTP_CONFLICT) {
                    update = null
                    return // the trip ended elsewhere, and History's next load leaves Navigation
                }
                update = notLive() // a server error, which the next connection may not have
            } catch (e: IOException) {
                update = notLive()
            }
            delay(wait)
            wait = (wait * 2).coerceAtMost(LIVE_RECONNECT_MAX_MS)
        }
    }

    // scheduled times, keeping the alerts already shown
    private fun notLive() = (update ?: LiveUpdate.NOT_LIVE).copy(live = false, updatedAt = null, legs = emptyList())

    /** Forgets the trip, e.g. after signing out. */
    fun reset() {
        tripId = null
        update = null
    }
}
