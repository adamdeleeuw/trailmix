package com.example.cpen321application

import com.example.cpen321application.data.readSseData
import java.io.BufferedReader
import java.io.StringReader
import org.junit.Assert.assertEquals
import org.junit.Test

/** The Server-Sent Events reader behind the live update stream (#87). */
class SseReaderTest {
    private fun read(text: String): List<String> {
        val events = mutableListOf<String>()
        readSseData(BufferedReader(StringReader(text))) { events.add(it) }
        return events
    }

    @Test
    fun readsEachEventUpToItsBlankLine() {
        assertEquals(listOf("{\"live\":true}", "{\"live\":false}"), read("data: {\"live\":true}\n\ndata: {\"live\":false}\n\n"))
    }

    @Test
    fun skipsHeartbeatsAndOtherFields() {
        val text = ": ping\n\nevent: update\nid: 7\nretry: 1000\ndata: {}\n\n: ping\n\n"

        assertEquals(listOf("{}"), read(text))
    }

    @Test
    fun joinsAnEventsDataLines() {
        assertEquals(listOf("first\nsecond\n"), read("data: first\ndata:second\ndata\n\n"))
    }

    @Test
    fun dropsAnEventCutOffByTheEndOfTheStream() {
        assertEquals(listOf("whole"), read("data: whole\n\ndata: cut off"))
    }

    @Test
    fun readsWindowsLineEndings() {
        assertEquals(listOf("{}"), read("data: {}\r\n\r\n"))
    }

    @Test
    fun anEmptyStreamHasNoEvents() {
        assertEquals(emptyList<String>(), read(""))
    }
}
