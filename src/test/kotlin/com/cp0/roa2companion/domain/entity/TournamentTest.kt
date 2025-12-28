package com.cp0.roa2companion.domain.entity

import com.neovisionaries.i18n.CountryCode
import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.api.Test
import java.net.URI
import java.time.Instant
import java.time.temporal.ChronoUnit

class TournamentTest {
    @Test
    fun `should create tournament with all fields`() {
        // Given
        val id = 123L
        val name = "Test Tournament"
        val url = URI("https://www.start.gg/test-tournament").toURL()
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
                url,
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
        assertThat(tournament.id).isEqualTo(id)
        assertThat(tournament.name).isEqualTo(name)
        assertThat(tournament.url).isEqualTo(url)
        assertThat(tournament.numAttendees).isEqualTo(numAttendees)
        assertThat(tournament.state).isEqualTo(state)
        assertThat(tournament.startAt).isEqualTo(startAt)
        assertThat(tournament.endAt).isEqualTo(endAt)
        assertThat(tournament.events).isEqualTo(events)
    }

    @Test
    fun `should create tournament with zero attendees`() {
        // Given
        val tournament =
            Tournament(
                id = 123L,
                name = "Test Tournament",
                url = URI("https://www.start.gg/test-tournament").toURL(),
                imageUrl = null,
                countryCode = null,
                isOnline = true,
                numAttendees = 0,
                state = TournamentState.UPCOMING,
                startAt = Instant.now(),
                endAt = Instant.now().plus(1, ChronoUnit.DAYS),
                events = emptyList(),
            )

        // Then
        assertThat(tournament.numAttendees).isZero()
        assertThat(tournament.events).isEmpty()
    }

    @Test
    fun `should handle all tournament states`() {
        // Given
        val states = TournamentState.values()

        // Then
        assertThat(states).hasSize(3)
        assertThat(states).contains(
            TournamentState.UPCOMING,
            TournamentState.ONGOING,
            TournamentState.COMPLETED,
        )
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
        assertThat(event.id).isEqualTo(id)
        assertThat(event.name).isEqualTo(name)
        assertThat(event.numEntrants).isEqualTo(numEntrants)
        assertThat(event.startAt).isEqualTo(startAt)
    }

    @Test
    fun `should support tournament equality and hashcode`() {
        // Given
        val startAt = Instant.now()
        val endAt = startAt.plus(1, ChronoUnit.DAYS)
        val events = listOf(Event(1L, "Event 1", 16, startAt))
        val url = URI("https://www.start.gg/tournament").toURL()

        val tournament1 =
            Tournament(
                1L,
                "Tournament",
                url,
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
                url,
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
                url,
                null,
                CountryCode.US,
                true,
                100,
                TournamentState.ONGOING,
                startAt,
                endAt,
                events,
            )

        // Then
        assertThat(tournament1).isEqualTo(tournament2)
        assertThat(tournament1.hashCode()).isEqualTo(tournament2.hashCode())
        assertThat(tournament1).isNotEqualTo(tournament3)
    }

    @Test
    fun `should support event equality and hashcode`() {
        // Given
        val startAt = Instant.now()
        val event1 = Event(1L, "Event", 32, startAt)
        val event2 = Event(1L, "Event", 32, startAt)
        val event3 = Event(2L, "Event", 32, startAt)

        // Then
        assertThat(event1).isEqualTo(event2)
        assertThat(event1.hashCode()).isEqualTo(event2.hashCode())
        assertThat(event1).isNotEqualTo(event3)
    }
}
