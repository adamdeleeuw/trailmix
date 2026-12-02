package com.example.cpen321application

import com.example.cpen321application.data.HttpException
import com.example.cpen321application.data.LiveAlert
import com.example.cpen321application.data.LiveUpdate
import com.example.cpen321application.data.LiveUpdateApi
import com.example.cpen321application.data.SessionStore
import com.example.cpen321application.data.UnauthorizedException
import com.example.cpen321application.ui.navigation.LIVE_RECONNECT_MAX_MS
import com.example.cpen321application.ui.navigation.LIVE_RECONNECT_MIN_MS
import com.example.cpen321application.ui.navigation.LiveUpdatesViewModel
import java.io.IOException
import java.net.HttpURLConnection.HTTP_CONFLICT
import java.net.HttpURLConnection.HTTP_INTERNAL_ERROR
import java.net.HttpURLConnection.HTTP_NOT_FOUND
import java.time.Instant
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.awaitCancellation
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.currentTime
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

private val DETOUR = LiveAlert("detour", "99 detour", null, "DETOUR", listOf(0), activeUntil = null)
private val LIVE = LiveUpdate(live = true, updatedAt = Instant.parse("2026-11-18T17:00:00Z"), legs = emptyList(), alerts = listOf(DETOUR))
private val LATER = LIVE.copy(updatedAt = Instant.parse("2026-11-18T17:01:00Z"), alerts = emptyList())

/** One step of a fake stream connection. */
private sealed interface Step

/** The backend pushes [update]. */
private data class Push(val update: LiveUpdate) : Step

/** Nothing arrives for [ms]. */
private data class Wait(val ms: Long) : Step

/** The connection fails, or is refused, with [error]. */
private data class Fail(val error: IOException) : Step

/** The connection stays open until the caller cancels it. */
private data object Hang : Step

/**
 * A backend whose stream connections each play the next of [connections]; the last one repeats. A connection whose
 * steps run out ends normally, as when the backend closes the stream.
 */
private class FakeStreamApi(vararg connections: List<Step>) : LiveUpdateApi {
    private val connections = connections.toMutableList()
    val calls = mutableListOf<Pair<String, Int>>() // (tripId, fromLeg) of each connection
    val openedAt = mutableListOf<Long>() // virtual time of each connection
    var cancelled = 0 // connections closed by the caller

    var clock: () -> Long = { 0L }

    override suspend fun streamLiveUpdates(sessionToken: String, tripId: String, fromLeg: Int, onUpdate: (LiveUpdate) -> Unit) {
        calls.add(tripId to fromLeg)
        openedAt.add(clock())
        val steps = if (connections.size > 1) connections.removeAt(0) else connections.first()
        try {
            for (step in steps) {
                when (step) {
                    is Push -> onUpdate(step.update)
                    is Wait -> delay(step.ms)
                    is Fail -> throw step.error
                    Hang -> awaitCancellation()
                }
            }
        } catch (e: CancellationException) {
            cancelled += 1
            throw e
        }
    }
}

private class LiveTokenStore(private val token: String? = "token") : SessionStore {
    override suspend fun token() = token
    override suspend fun setToken(token: String?) = Unit
    override suspend fun pendingSignOuts() = emptySet<String>()
    override suspend fun endSession() = Unit
    override suspend fun forget(token: String) = Unit
}

@OptIn(ExperimentalCoroutinesApi::class)
class LiveUpdatesViewModelTest {
    @Test
    fun showsEachPushedUpdateOverOneConnection() = runTest {
        val api = FakeStreamApi(listOf(Push(LIVE), Wait(60_000), Push(LATER), Hang))
        val viewModel = LiveUpdatesViewModel(api, LiveTokenStore())

        val job = launch { viewModel.stream("trip", 1) {} }
        runCurrent()
        assertEquals(listOf("trip" to 1), api.calls)
        assertEquals(LIVE, viewModel.update)

        advanceTimeBy(60_000)
        runCurrent()
        assertEquals(LATER, viewModel.update)
        advanceTimeBy(10 * 60_000)
        runCurrent()
        assertEquals(1, api.calls.size) // the app never asks again: the backend pushes
        job.cancel()
    }

    @Test
    fun cancellingClosesTheStream() = runTest {
        val api = FakeStreamApi(listOf(Push(LIVE), Hang))
        val viewModel = LiveUpdatesViewModel(api, LiveTokenStore())

        val job = launch { viewModel.stream("trip", 0) {} }
        runCurrent()
        job.cancel()
        advanceTimeBy(LIVE_RECONNECT_MAX_MS * 10)
        runCurrent()

        assertEquals(1, api.cancelled)
        assertEquals(1, api.calls.size)
        assertEquals(LIVE, viewModel.update) // the last update stays for when Navigation comes back
    }

    @Test
    fun aDroppedStreamShowsScheduledTimesButKeepsTheAlerts() = runTest {
        val api = FakeStreamApi(
            listOf(Push(LIVE.copy(legs = listOf())), Wait(5_000), Fail(IOException("connection reset"))),
            listOf(Fail(HttpException(HTTP_INTERNAL_ERROR))),
            listOf(Push(LIVE), Hang),
        )
        val viewModel = LiveUpdatesViewModel(api, LiveTokenStore())

        val job = launch { viewModel.stream("trip", 0) {} }
        runCurrent()
        advanceTimeBy(5_000)
        runCurrent()
        assertEquals(LIVE.copy(live = false, updatedAt = null), viewModel.update)

        advanceTimeBy(LIVE_RECONNECT_MIN_MS)
        runCurrent()
        assertEquals(2, api.calls.size)
        assertFalse(viewModel.update?.live ?: true) // a server error is the same, and it reconnects again
        advanceTimeBy(LIVE_RECONNECT_MIN_MS * 2)
        runCurrent()
        assertEquals(LIVE, viewModel.update)
        job.cancel()
    }

    @Test
    fun aFailedFirstConnectionShowsScheduledTimes() = runTest {
        val viewModel = LiveUpdatesViewModel(FakeStreamApi(listOf(Fail(IOException("offline")))), LiveTokenStore())

        val job = launch { viewModel.stream("trip", 0) {} }
        runCurrent()

        assertEquals(LiveUpdate.NOT_LIVE, viewModel.update)
        job.cancel()
    }

    @Test
    fun reconnectsWithABackoffThatDoublesUpTo30Seconds() = runTest {
        val api = FakeStreamApi(listOf(Fail(IOException("offline"))))
        api.clock = { currentTime }
        val viewModel = LiveUpdatesViewModel(api, LiveTokenStore())

        val job = launch { viewModel.stream("trip", 0) {} }
        advanceTimeBy(3 * 60_000)
        runCurrent()
        job.cancel()

        val waits = api.openedAt.zipWithNext { a, b -> b - a }
        assertEquals(listOf(1_000L, 2_000L, 4_000L, 8_000L, 16_000L, 30_000L, 30_000L), waits.take(7))
        assertTrue(waits.all { it <= LIVE_RECONNECT_MAX_MS })
    }

    @Test
    fun anUpdateResetsTheBackoff() = runTest {
        val api = FakeStreamApi(
            listOf(Fail(IOException("offline"))),
            listOf(Fail(IOException("offline"))),
            listOf(Push(LIVE), Fail(IOException("dropped"))),
            listOf(Push(LIVE), Hang),
        )
        api.clock = { currentTime }
        val viewModel = LiveUpdatesViewModel(api, LiveTokenStore())

        val job = launch { viewModel.stream("trip", 0) {} }
        advanceTimeBy(60_000)
        runCurrent()
        job.cancel()

        // 1 s, then 2 s, then back to 1 s after the third connection got an update
        assertEquals(listOf(0L, 1_000L, 3_000L, 4_000L), api.openedAt)
    }

    @Test
    fun anEndedStreamReconnectsAndStopsWhenTheTripIsOver() = runTest {
        val api = FakeStreamApi(listOf(Push(LIVE)), listOf(Fail(HttpException(HTTP_CONFLICT))))
        val viewModel = LiveUpdatesViewModel(api, LiveTokenStore())

        viewModel.stream("trip", 0) {} // returns instead of reconnecting forever

        assertEquals(2, api.calls.size)
        assertNull(viewModel.update)
    }

    @Test
    fun anInvalidSessionSignsOutAndStops() = runTest {
        for (viewModel in listOf(
            LiveUpdatesViewModel(FakeStreamApi(listOf(Fail(UnauthorizedException()))), LiveTokenStore()),
            LiveUpdatesViewModel(FakeStreamApi(listOf(Push(LIVE), Hang)), LiveTokenStore(token = null)),
        )) {
            var signedOut = false

            viewModel.stream("trip", 0) { signedOut = true } // returns instead of reconnecting

            assertTrue(signedOut)
        }
    }

    @Test
    fun aTripThatEndedElsewhereStopsTheStream() = runTest {
        for (code in listOf(HTTP_CONFLICT, HTTP_NOT_FOUND)) {
            val api = FakeStreamApi(listOf(Fail(HttpException(code))))
            val viewModel = LiveUpdatesViewModel(api, LiveTokenStore())

            viewModel.stream("trip", 0) {} // returns instead of reconnecting

            assertNull(viewModel.update)
            assertEquals(1, api.calls.size)
        }
    }

    @Test
    fun aNewLegKeepsTheUpdateButAnotherTripStartsEmpty() = runTest {
        lateinit var viewModel: LiveUpdatesViewModel
        val shownAtConnect = mutableListOf<Pair<String, LiveUpdate?>>()
        val api = object : LiveUpdateApi {
            override suspend fun streamLiveUpdates(sessionToken: String, tripId: String, fromLeg: Int, onUpdate: (LiveUpdate) -> Unit) {
                shownAtConnect.add("$tripId/$fromLeg" to viewModel.update)
                onUpdate(LIVE)
                awaitCancellation()
            }
        }
        viewModel = LiveUpdatesViewModel(api, LiveTokenStore())

        for ((trip, leg) in listOf("first" to 0, "first" to 1, "second" to 0)) {
            val job = launch { viewModel.stream(trip, leg) {} } // Navigation reopens the stream on each new leg
            runCurrent()
            job.cancel()
        }

        // a new leg of the same trip keeps showing the last update while it connects; another trip's never shows
        assertEquals(listOf("first/0" to null, "first/1" to LIVE, "second/0" to null), shownAtConnect)
        viewModel.reset()
        assertNull(viewModel.update)
    }
}
