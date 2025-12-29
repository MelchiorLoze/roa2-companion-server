package com.cp0.roa2companion.infrastructure.external.startgg.mapper

import com.cp0.roa2companion.domain.entity.TournamentState
import com.cp0.roa2companion.infrastructure.external.startgg.dto.EventDto
import com.cp0.roa2companion.infrastructure.external.startgg.dto.ImageDto
import com.cp0.roa2companion.infrastructure.external.startgg.dto.TournamentDto
import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test
import java.time.Instant
import java.time.temporal.ChronoUnit

class TournamentMapperTest {
    private lateinit var mapper: TournamentMapper

    @BeforeEach
    fun setUp() {
        mapper = TournamentMapper()
    }

    @Test
    fun `should map tournament dto to domain entity`() {
        // Given
        val today = Instant.now()
        val tomorrow = today.plus(1, ChronoUnit.DAYS)
        val dto =
            TournamentDto(
                id = 123,
                name = "Test Tournament",
                slug = "test-tournament",
                countryCode = "US",
                hasOfflineEvents = true,
                numAttendees = 50,
                startAt = today.epochSecond,
                endAt = tomorrow.epochSecond,
                images =
                    listOf(
                        ImageDto(
                            url = "https://example.com/image.png",
                        ),
                    ),
                events =
                    listOf(
                        EventDto(
                            id = 1L,
                            name = "Test Event",
                            numEntrants = 25,
                            startAt = today.epochSecond,
                        ),
                    ),
            )

        // When
        val result = mapper.toDomain(dto)

        // Then
        assertThat(result.id).isEqualTo(123)
        assertThat(result.name).isEqualTo("Test Tournament")
        assertThat(result.url.toString()).isEqualTo("https://www.start.gg/test-tournament/events")
        assertThat(result.countryCode?.alpha2).isEqualTo("US")
        assertThat(result.isOnline).isFalse()
        assertThat(result.numAttendees).isEqualTo(50)
        assertThat(result.state).isEqualTo(TournamentState.ONGOING)
        assertThat(result.startAt).isEqualTo(today.truncatedTo(ChronoUnit.SECONDS))
        assertThat(result.endAt).isEqualTo(tomorrow.truncatedTo(ChronoUnit.SECONDS))
        assertThat(result.events).hasSize(1)
        assertThat(result.events[0].id).isEqualTo(1L)
        assertThat(result.events[0].name).isEqualTo("Test Event")
        assertThat(result.events[0].numEntrants).isEqualTo(25)
        assertThat(result.events[0].startAt).isEqualTo(today.truncatedTo(ChronoUnit.SECONDS))
        assertThat(result.imageUrl.toString()).isEqualTo("https://example.com/image.png")
    }

    @Test
    fun `should map tournament dto with zero attendees`() {
        // Given
        val now = Instant.now()
        val tomorrow = now.plus(1, ChronoUnit.DAYS)
        val dto =
            TournamentDto(
                id = 123,
                name = "Test Tournament",
                slug = "test-tournament",
                countryCode = null,
                hasOfflineEvents = false,
                numAttendees = 0,
                startAt = now.epochSecond,
                endAt = tomorrow.epochSecond,
                images = emptyList(),
                events = emptyList(),
            )

        // When
        val result = mapper.toDomain(dto)

        // Then
        assertThat(result.numAttendees).isZero()
        assertThat(result.state).isEqualTo(TournamentState.ONGOING)
        assertThat(result.events).isEmpty()
    }

    @Test
    fun `should map tournament with multiple events`() {
        // Given
        val startTime = 1672531200L
        val dto =
            TournamentDto(
                id = 1,
                name = "Multi-Event Tournament",
                slug = "multi-event",
                countryCode = "FR",
                hasOfflineEvents = false,
                numAttendees = 100,
                startAt = startTime,
                endAt = startTime + 86400,
                images = emptyList(),
                events =
                    listOf(
                        EventDto(1L, "Event 1", 32, startTime),
                        EventDto(2L, "Event 2", 64, startTime + 3600),
                    ),
            )

        // When
        val result = mapper.toDomain(dto)

        // Then
        assertThat(result.events).hasSize(2)
        assertThat(result.events[0].name).isEqualTo("Event 1")
        assertThat(result.events[0].numEntrants).isEqualTo(32)
        assertThat(result.events[1].name).isEqualTo("Event 2")
        assertThat(result.events[1].numEntrants).isEqualTo(64)
    }

    @Test
    fun `should handle tournament with special characters in name`() {
        // Given
        val dto =
            TournamentDto(
                id = 1,
                name = "Tournament: Special & Characters [2024]",
                slug = "tournament-special-characters-2024",
                countryCode = "JP",
                hasOfflineEvents = true,
                numAttendees = 50,
                startAt = 1672531200,
                endAt = 1672617600,
                images = emptyList(),
                events = emptyList(),
            )

        // When
        val result = mapper.toDomain(dto)

        // Then
        assertThat(result.name).isEqualTo("Tournament: Special & Characters [2024]")
        assertThat(result.url.toString()).isEqualTo("https://www.start.gg/tournament-special-characters-2024/events")
    }

    @Test
    fun `should handle tournament in the future as UPCOMING`() {
        // Given
        val futureStart = Instant.now().plus(7, ChronoUnit.DAYS)
        val futureEnd = futureStart.plus(2, ChronoUnit.DAYS)
        val dto =
            TournamentDto(
                id = 1,
                name = "Future Tournament",
                slug = "future-tournament",
                countryCode = "US",
                hasOfflineEvents = true,
                numAttendees = 100,
                startAt = futureStart.epochSecond,
                endAt = futureEnd.epochSecond,
                images = emptyList(),
                events = emptyList(),
            )

        // When
        val result = mapper.toDomain(dto)

        // Then
        assertThat(result.state).isEqualTo(TournamentState.UPCOMING)
    }

    @Test
    fun `should handle tournament that is ongoing as ONGOING`() {
        // Given
        val ongoingStart = Instant.now().minus(1, ChronoUnit.DAYS)
        val ongoingEnd = ongoingStart.plus(2, ChronoUnit.DAYS)
        val dto =
            TournamentDto(
                id = 1,
                name = "Ongoing Tournament",
                slug = "ongoing-tournament",
                countryCode = "US",
                hasOfflineEvents = true,
                numAttendees = 100,
                startAt = ongoingStart.epochSecond,
                endAt = ongoingEnd.epochSecond,
                images = emptyList(),
                events = emptyList(),
            )

        // When
        val result = mapper.toDomain(dto)

        // Then
        assertThat(result.state).isEqualTo(TournamentState.ONGOING)
    }

    @Test
    fun `should handle tournament that has ended as COMPLETED`() {
        // Given
        val pastStart = Instant.now().minus(10, ChronoUnit.DAYS)
        val pastEnd = pastStart.plus(2, ChronoUnit.DAYS)
        val dto =
            TournamentDto(
                id = 1,
                name = "Past Tournament",
                slug = "past-tournament",
                countryCode = "US",
                hasOfflineEvents = true,
                numAttendees = 100,
                startAt = pastStart.epochSecond,
                endAt = pastEnd.epochSecond,
                images = emptyList(),
                events = emptyList(),
            )

        // When
        val result = mapper.toDomain(dto)

        // Then
        assertThat(result.state).isEqualTo(TournamentState.COMPLETED)
    }
}
