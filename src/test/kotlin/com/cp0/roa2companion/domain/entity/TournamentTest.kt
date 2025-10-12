package com.cp0.roa2companion.domain.entity

import com.neovisionaries.i18n.CountryCode
import org.junit.jupiter.api.Assertions.*
import org.junit.jupiter.api.Test
import java.time.Instant
import java.time.temporal.ChronoUnit

class TournamentTest {
    @Test
    fun `should create tournament with all fields`() {
        // Given
        val id = 123L
        val name = "Test Tournament"
        val slug = "test-tournament"
        val countryCode = CountryCode.US
        val isOnline = false
        val numAttendees = 50
        val state = TournamentState.ONGOING
        val startAt = Instant.now()
        val endAt = startAt.plus(1, ChronoUnit.DAYS)
        val events =
            listOf(
                Event(
                    id = 1L,
                    name = "Test Event",
                    numEntrants = 25,
                    startAt = startAt,
                ),
            )

        // When
        val tournament =
            Tournament(
                id,
                name,
                slug,
                null,
                countryCode,
                isOnline,
                numAttendees,
                state,
                startAt,
                endAt,
                events,
            )

        // Then
        assertEquals(id, tournament.id)
        assertEquals(name, tournament.name)
        assertEquals(slug, tournament.slug)
        assertEquals(numAttendees, tournament.numAttendees)
        assertEquals(state, tournament.state)
        assertEquals(startAt, tournament.startAt)
        assertEquals(endAt, tournament.endAt)
        assertEquals(events, tournament.events)
    }

    @Test
    fun `should create tournament with zero attendees`() {
        // Given
        val tournament =
            Tournament(
                id = 123L,
                name = "Test Tournament",
                slug = "test-tournament",
                countryCode = null,
                isOnline = true,
                numAttendees = 0,
                state = TournamentState.UPCOMING,
                startAt = Instant.now(),
                endAt = Instant.now().plus(1, ChronoUnit.DAYS),
                events = emptyList(),
            )

        // Then
        assertEquals(0, tournament.numAttendees)
        assertTrue(tournament.events.isEmpty())
    }

    @Test
    fun `should handle all tournament states`() {
        // Given & When & Then
        val states = TournamentState.values()

        assertEquals(3, states.size)
        assertTrue(states.contains(TournamentState.UPCOMING))
        assertTrue(states.contains(TournamentState.ONGOING))
        assertTrue(states.contains(TournamentState.COMPLETED))
    }

    @Test
    fun `should create event with all fields`() {
        // Given
        val id = 1L
        val name = "Test Event"
        val numEntrants = 32
        val startAt = Instant.now()

        // When
        val event = Event(id, name, numEntrants, startAt)

        // Then
        assertEquals(id, event.id)
        assertEquals(name, event.name)
        assertEquals(numEntrants, event.numEntrants)
        assertEquals(startAt, event.startAt)
    }

    @Test
    fun `should support tournament equality and hashcode`() {
        // Given
        val startAt = Instant.now()
        val endAt = startAt.plus(1, ChronoUnit.DAYS)
        val events = listOf(Event(1L, "Event 1", 16, startAt))

        val tournament1 =
            Tournament(
                1L,
                "Tournament",
                "tournament",
                null,
                CountryCode.US,
                true,
                100,
                TournamentState.ONGOING,
                startAt,
                endAt,
                events,
            )
        val tournament2 =
            Tournament(
                1L,
                "Tournament",
                "tournament",
                null,
                CountryCode.US,
                true,
                100,
                TournamentState.ONGOING,
                startAt,
                endAt,
                events,
            )
        val tournament3 =
            Tournament(
                2L,
                "Tournament",
                "tournament",
                null,
                CountryCode.US,
                true,
                100,
                TournamentState.ONGOING,
                startAt,
                endAt,
                events,
            )

        // When & Then
        assertEquals(tournament1, tournament2)
        assertEquals(tournament1.hashCode(), tournament2.hashCode())
        assertNotEquals(tournament1, tournament3)
    }

    @Test
    fun `should support event equality and hashcode`() {
        // Given
        val startAt = Instant.now()
        val event1 = Event(1L, "Event", 32, startAt)
        val event2 = Event(1L, "Event", 32, startAt)
        val event3 = Event(2L, "Event", 32, startAt)

        // When & Then
        assertEquals(event1, event2)
        assertEquals(event1.hashCode(), event2.hashCode())
        assertNotEquals(event1, event3)
    }
}
