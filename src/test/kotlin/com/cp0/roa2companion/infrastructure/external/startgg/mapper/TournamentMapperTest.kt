package com.cp0.roa2companion.infrastructure.external.startgg.mapper

import com.cp0.roa2companion.domain.entity.TournamentState
import com.cp0.roa2companion.infrastructure.external.startgg.dto.EventDto
import com.cp0.roa2companion.infrastructure.external.startgg.dto.ImageDto
import com.cp0.roa2companion.infrastructure.external.startgg.dto.TournamentDto
import com.cp0.roa2companion.infrastructure.external.startgg.dto.TournamentDtoState
import org.junit.jupiter.api.Assertions.*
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
                state = TournamentDtoState.ACTIVE,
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
        assertEquals(123, result.id)
        assertEquals("Test Tournament", result.name)
        assertEquals("test-tournament", result.slug)
        assertEquals("US", result.countryCode?.alpha2)
        assertEquals(false, result.isOnline)
        assertEquals(50, result.numAttendees)
        assertEquals(TournamentState.ONGOING, result.state)
        assertEquals(today.truncatedTo(ChronoUnit.SECONDS), result.startAt)
        assertEquals(tomorrow.truncatedTo(ChronoUnit.SECONDS), result.endAt)
        assertEquals(1, result.events.size)
        assertEquals(1L, result.events[0].id)
        assertEquals("Test Event", result.events[0].name)
        assertEquals(25, result.events[0].numEntrants)
        assertEquals(today.truncatedTo(ChronoUnit.SECONDS), result.events[0].startAt)
        assertEquals("https://example.com/image.png", result.imageUrl.toString())
    }

    @Test
    fun `should map tournament dto with zero attendees`() {
        // Given
        val dto =
            TournamentDto(
                id = 123,
                name = "Test Tournament",
                slug = "test-tournament",
                countryCode = null,
                hasOfflineEvents = false,
                numAttendees = 0,
                state = TournamentDtoState.CREATED,
                startAt = 1672531200,
                endAt = 1672617600,
                images = emptyList(),
                events = emptyList(),
            )

        // When
        val result = mapper.toDomain(dto)

        // Then
        assertEquals(0, result.numAttendees)
        assertEquals(TournamentState.UPCOMING, result.state)
        assertTrue(result.events.isEmpty())
    }

    @Test
    fun `should map all tournament states correctly`() {
        // Test all known states
        val testCases =
            mapOf(
                TournamentDtoState.CREATED to TournamentState.UPCOMING,
                TournamentDtoState.ACTIVE to TournamentState.ONGOING,
                TournamentDtoState.COMPLETED to TournamentState.COMPLETED,
            )

        testCases.forEach { (stateValue, expectedState) ->
            // Given
            val dto =
                TournamentDto(
                    id = 1,
                    name = "Test",
                    slug = "test",
                    countryCode = "US",
                    hasOfflineEvents = false,
                    numAttendees = 0,
                    state = stateValue,
                    startAt = 1672531200,
                    endAt = 1672617600,
                    images = emptyList(),
                    events = emptyList(),
                )

            // When
            val result = mapper.toDomain(dto)

            // Then
            assertEquals(expectedState, result.state, "State mapping failed for value: $stateValue")
        }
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
                state = TournamentDtoState.ACTIVE,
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
        assertEquals(2, result.events.size)
        assertEquals("Event 1", result.events[0].name)
        assertEquals(32, result.events[0].numEntrants)
        assertEquals("Event 2", result.events[1].name)
        assertEquals(64, result.events[1].numEntrants)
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
                state = TournamentDtoState.CREATED,
                startAt = 1672531200,
                endAt = 1672617600,
                images = emptyList(),
                events = emptyList(),
            )

        // When
        val result = mapper.toDomain(dto)

        // Then
        assertEquals("Tournament: Special & Characters [2024]", result.name)
        assertEquals("tournament-special-characters-2024", result.slug)
    }
}
