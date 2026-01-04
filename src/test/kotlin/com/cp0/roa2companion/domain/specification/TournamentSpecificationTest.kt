package com.cp0.roa2companion.domain.specification

import com.cp0.roa2companion.domain.entity.Event
import com.cp0.roa2companion.domain.entity.Tournament
import com.cp0.roa2companion.domain.entity.TournamentState
import com.neovisionaries.i18n.CountryCode
import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.api.DisplayName
import org.junit.jupiter.api.Nested
import org.junit.jupiter.api.Test
import java.net.URI
import java.time.Instant
import java.time.temporal.ChronoUnit

class TournamentSpecificationTest {
    @Nested
    @DisplayName("minEntrants filtering")
    inner class MinEntrantsFiltering {
        @Test
        fun `should accept tournament with event meeting minEntrants`() {
            // Given
            val now = Instant.now()
            val tournament =
                createTournament(
                    id = 1L,
                    name = "Tournament",
                    numAttendees = 100,
                    events = listOf(createEvent(1L, "Event", 50, now)),
                )
            val specification = TournamentSpecification(minEntrants = 30)

            // When
            val result = specification.isSatisfiedBy(tournament)

            // Then
            assertThat(result).isTrue()
        }

        @Test
        fun `should reject tournament with no events meeting minEntrants`() {
            // Given
            val now = Instant.now()
            val tournament =
                createTournament(
                    id = 1L,
                    name = "Tournament",
                    numAttendees = 100,
                    events = listOf(createEvent(1L, "Event", 10, now)),
                )
            val specification = TournamentSpecification(minEntrants = 30)

            // When
            val result = specification.isSatisfiedBy(tournament)

            // Then
            assertThat(result).isFalse()
        }

        @Test
        fun `should accept tournament when at least one event meets minEntrants`() {
            // Given
            val now = Instant.now()
            val tournament =
                createTournament(
                    id = 1L,
                    name = "Tournament",
                    numAttendees = 100,
                    events =
                        listOf(
                            createEvent(1L, "Small Event", 5, now),
                            createEvent(2L, "Big Event", 50, now),
                            createEvent(3L, "Medium Event", 15, now),
                        ),
                )
            val specification = TournamentSpecification(minEntrants = 20)

            // When
            val result = specification.isSatisfiedBy(tournament)

            // Then
            assertThat(result).isTrue()
        }

        @Test
        fun `should accept tournament with zero minEntrants`() {
            // Given
            val now = Instant.now()
            val tournament =
                createTournament(
                    id = 1L,
                    name = "Tournament",
                    numAttendees = 100,
                    events = listOf(createEvent(1L, "Event", 0, now)),
                )
            val specification = TournamentSpecification(minEntrants = 0)

            // When
            val result = specification.isSatisfiedBy(tournament)

            // Then
            assertThat(result).isTrue()
        }

        @Test
        fun `should reject tournament with no events`() {
            // Given
            val tournament =
                createTournament(
                    id = 1L,
                    name = "Tournament",
                    numAttendees = 100,
                    events = emptyList(),
                )
            val specification = TournamentSpecification(minEntrants = 1)

            // When
            val result = specification.isSatisfiedBy(tournament)

            // Then
            assertThat(result).isFalse()
        }

        @Test
        fun `should use default minEntrants of 0 when not specified`() {
            // Given
            val now = Instant.now()
            val tournament =
                createTournament(
                    id = 1L,
                    name = "Tournament",
                    numAttendees = 100,
                    events = listOf(createEvent(1L, "Event", 0, now)),
                )
            val specification = TournamentSpecification()

            // When
            val result = specification.isSatisfiedBy(tournament)

            // Then
            assertThat(result).isTrue()
        }
    }

    @Nested
    @DisplayName("excludeOnline filtering")
    inner class ExcludeOnlineFiltering {
        @Test
        fun `should accept offline tournament when excludeOnline is true`() {
            // Given
            val now = Instant.now()
            val tournament =
                createTournament(
                    id = 1L,
                    name = "Offline Tournament",
                    numAttendees = 100,
                    isOnline = false,
                    events = listOf(createEvent(1L, "Event", 50, now)),
                )
            val specification = TournamentSpecification(excludeOnline = true)

            // When
            val result = specification.isSatisfiedBy(tournament)

            // Then
            assertThat(result).isTrue()
        }

        @Test
        fun `should reject online tournament when excludeOnline is true`() {
            // Given
            val now = Instant.now()
            val tournament =
                createTournament(
                    id = 1L,
                    name = "Online Tournament",
                    numAttendees = 100,
                    isOnline = true,
                    events = listOf(createEvent(1L, "Event", 50, now)),
                )
            val specification = TournamentSpecification(excludeOnline = true)

            // When
            val result = specification.isSatisfiedBy(tournament)

            // Then
            assertThat(result).isFalse()
        }

        @Test
        fun `should accept online tournament when excludeOnline is false`() {
            // Given
            val now = Instant.now()
            val tournament =
                createTournament(
                    id = 1L,
                    name = "Online Tournament",
                    numAttendees = 100,
                    isOnline = true,
                    events = listOf(createEvent(1L, "Event", 50, now)),
                )
            val specification = TournamentSpecification(excludeOnline = false)

            // When
            val result = specification.isSatisfiedBy(tournament)

            // Then
            assertThat(result).isTrue()
        }

        @Test
        fun `should accept offline tournament when excludeOnline is false`() {
            // Given
            val now = Instant.now()
            val tournament =
                createTournament(
                    id = 1L,
                    name = "Offline Tournament",
                    numAttendees = 100,
                    isOnline = false,
                    events = listOf(createEvent(1L, "Event", 50, now)),
                )
            val specification = TournamentSpecification(excludeOnline = false)

            // When
            val result = specification.isSatisfiedBy(tournament)

            // Then
            assertThat(result).isTrue()
        }

        @Test
        fun `should use default excludeOnline of false when not specified`() {
            // Given
            val now = Instant.now()
            val onlineTournament =
                createTournament(
                    id = 1L,
                    name = "Online Tournament",
                    numAttendees = 100,
                    isOnline = true,
                    events = listOf(createEvent(1L, "Event", 50, now)),
                )
            val specification = TournamentSpecification()

            // When
            val result = specification.isSatisfiedBy(onlineTournament)

            // Then
            assertThat(result).isTrue()
        }
    }

    @Nested
    @DisplayName("countryCode filtering")
    inner class CountryCodeFiltering {
        @Test
        fun `should accept tournament matching country code`() {
            // Given
            val now = Instant.now()
            val tournament =
                createTournament(
                    id = 1L,
                    name = "US Tournament",
                    numAttendees = 100,
                    countryCode = CountryCode.US,
                    events = listOf(createEvent(1L, "Event", 50, now)),
                )
            val specification = TournamentSpecification(countryCode = CountryCode.US)

            // When
            val result = specification.isSatisfiedBy(tournament)

            // Then
            assertThat(result).isTrue()
        }

        @Test
        fun `should reject tournament not matching country code`() {
            // Given
            val now = Instant.now()
            val tournament =
                createTournament(
                    id = 1L,
                    name = "FR Tournament",
                    numAttendees = 100,
                    countryCode = CountryCode.FR,
                    events = listOf(createEvent(1L, "Event", 50, now)),
                )
            val specification = TournamentSpecification(countryCode = CountryCode.US)

            // When
            val result = specification.isSatisfiedBy(tournament)

            // Then
            assertThat(result).isFalse()
        }

        @Test
        fun `should reject tournament with null country code when filtering by country`() {
            // Given
            val now = Instant.now()
            val tournament =
                createTournament(
                    id = 1L,
                    name = "Tournament",
                    numAttendees = 100,
                    countryCode = null,
                    events = listOf(createEvent(1L, "Event", 50, now)),
                )
            val specification = TournamentSpecification(countryCode = CountryCode.US)

            // When
            val result = specification.isSatisfiedBy(tournament)

            // Then
            assertThat(result).isFalse()
        }

        @Test
        fun `should accept tournament with any country code when not filtering`() {
            // Given
            val now = Instant.now()
            val usTournament =
                createTournament(
                    id = 1L,
                    name = "US Tournament",
                    numAttendees = 100,
                    countryCode = CountryCode.US,
                    events = listOf(createEvent(1L, "Event", 50, now)),
                )
            val frTournament =
                createTournament(
                    id = 2L,
                    name = "FR Tournament",
                    numAttendees = 100,
                    countryCode = CountryCode.FR,
                    events = listOf(createEvent(2L, "Event", 50, now)),
                )
            val specification = TournamentSpecification(countryCode = null)

            // When
            val result1 = specification.isSatisfiedBy(usTournament)
            val result2 = specification.isSatisfiedBy(frTournament)

            // Then
            assertThat(result1).isTrue()
            assertThat(result2).isTrue()
        }

        @Test
        fun `should accept tournament with null country code when not filtering`() {
            // Given
            val now = Instant.now()
            val tournament =
                createTournament(
                    id = 1L,
                    name = "Tournament",
                    numAttendees = 100,
                    countryCode = null,
                    events = listOf(createEvent(1L, "Event", 50, now)),
                )
            val specification = TournamentSpecification(countryCode = null)

            // When
            val result = specification.isSatisfiedBy(tournament)

            // Then
            assertThat(result).isTrue()
        }
    }

    @Nested
    @DisplayName("combined filtering")
    inner class CombinedFiltering {
        @Test
        fun `should apply all filters together - match all`() {
            // Given
            val now = Instant.now()
            val tournament =
                createTournament(
                    id = 1L,
                    name = "US Offline Big",
                    numAttendees = 150,
                    countryCode = CountryCode.US,
                    isOnline = false,
                    events = listOf(createEvent(1L, "Event", 50, now)),
                )
            val specification =
                TournamentSpecification(
                    minEntrants = 30,
                    excludeOnline = true,
                    countryCode = CountryCode.US,
                )

            // When
            val result = specification.isSatisfiedBy(tournament)

            // Then
            assertThat(result).isTrue()
        }

        @Test
        fun `should apply all filters together - fail on country code`() {
            // Given
            val now = Instant.now()
            val tournament =
                createTournament(
                    id = 1L,
                    name = "FR Offline Big",
                    numAttendees = 150,
                    countryCode = CountryCode.FR,
                    isOnline = false,
                    events = listOf(createEvent(1L, "Event", 50, now)),
                )
            val specification =
                TournamentSpecification(
                    minEntrants = 30,
                    excludeOnline = true,
                    countryCode = CountryCode.US,
                )

            // When
            val result = specification.isSatisfiedBy(tournament)

            // Then
            assertThat(result).isFalse()
        }

        @Test
        fun `should apply all filters together - fail on online status`() {
            // Given
            val now = Instant.now()
            val tournament =
                createTournament(
                    id = 1L,
                    name = "US Online Big",
                    numAttendees = 150,
                    countryCode = CountryCode.US,
                    isOnline = true,
                    events = listOf(createEvent(1L, "Event", 50, now)),
                )
            val specification =
                TournamentSpecification(
                    minEntrants = 30,
                    excludeOnline = true,
                    countryCode = CountryCode.US,
                )

            // When
            val result = specification.isSatisfiedBy(tournament)

            // Then
            assertThat(result).isFalse()
        }

        @Test
        fun `should apply all filters together - fail on minEntrants`() {
            // Given
            val now = Instant.now()
            val tournament =
                createTournament(
                    id = 1L,
                    name = "US Offline Small",
                    numAttendees = 150,
                    countryCode = CountryCode.US,
                    isOnline = false,
                    events = listOf(createEvent(1L, "Event", 10, now)),
                )
            val specification =
                TournamentSpecification(
                    minEntrants = 30,
                    excludeOnline = true,
                    countryCode = CountryCode.US,
                )

            // When
            val result = specification.isSatisfiedBy(tournament)

            // Then
            assertThat(result).isFalse()
        }

        @Test
        fun `should work with default values`() {
            // Given
            val now = Instant.now()
            val tournament =
                createTournament(
                    id = 1L,
                    name = "Tournament",
                    numAttendees = 100,
                    countryCode = CountryCode.US,
                    isOnline = true,
                    events = listOf(createEvent(1L, "Event", 0, now)),
                )
            val specification = TournamentSpecification()

            // When
            val result = specification.isSatisfiedBy(tournament)

            // Then
            assertThat(result).isTrue()
        }
    }

    // Test helper methods
    private fun createTournament(
        id: Long,
        name: String,
        numAttendees: Int,
        events: List<Event> = emptyList(),
        countryCode: CountryCode? = null,
        isOnline: Boolean = false,
        state: TournamentState = TournamentState.ONGOING,
        startAt: Instant = Instant.now(),
        endAt: Instant = Instant.now().plus(1, ChronoUnit.DAYS),
    ): Tournament {
        val slug = name.lowercase().replace(" ", "-")
        return Tournament(
            id = id,
            name = name,
            url = URI("https://www.start.gg/$slug").toURL(),
            imageUrl = null,
            countryCode = countryCode,
            isOnline = isOnline,
            numAttendees = numAttendees,
            state = state,
            startAt = startAt,
            endAt = endAt,
            events = events,
        )
    }

    private fun createEvent(
        id: Long,
        name: String,
        numEntrants: Int,
        startAt: Instant,
    ): Event {
        return Event(
            id = id,
            name = name,
            numEntrants = numEntrants,
            startAt = startAt,
        )
    }
}
