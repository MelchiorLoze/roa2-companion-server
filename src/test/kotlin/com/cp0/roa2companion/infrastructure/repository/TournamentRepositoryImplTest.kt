package com.cp0.roa2companion.infrastructure.repository

import com.cp0.roa2companion.domain.entity.Event
import com.cp0.roa2companion.domain.entity.Tournament
import com.cp0.roa2companion.domain.entity.TournamentState
import com.cp0.roa2companion.infrastructure.external.startgg.client.StartGgClient
import com.cp0.roa2companion.infrastructure.external.startgg.dto.EventDto
import com.cp0.roa2companion.infrastructure.external.startgg.dto.StartGgResponse
import com.cp0.roa2companion.infrastructure.external.startgg.dto.TournamentDto
import com.cp0.roa2companion.infrastructure.external.startgg.dto.TournamentsContainer
import com.cp0.roa2companion.infrastructure.external.startgg.dto.TournamentsData
import com.cp0.roa2companion.infrastructure.external.startgg.mapper.TournamentMapper
import io.mockk.*
import kotlinx.coroutines.test.runTest
import org.junit.jupiter.api.Assertions.*
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.assertThrows
import java.time.Instant
import java.time.temporal.ChronoUnit

class TournamentRepositoryImplTest {
    private lateinit var startGgClient: StartGgClient
    private lateinit var tournamentMapper: TournamentMapper
    private lateinit var repository: TournamentRepositoryImpl

    @BeforeEach
    fun setUp() {
        startGgClient = mockk()
        tournamentMapper = mockk()
        repository = TournamentRepositoryImpl(startGgClient, tournamentMapper)
    }

    @Test
    fun `should get tournaments from external API and map to domain`() =
        runTest {
            // Given
            val perPage = 512

            val today = Instant.now()
            val tomorrow = today.plus(1, ChronoUnit.DAYS)

            val tournamentDto =
                TournamentDto(
                    1,
                    "Test Tournament",
                    "test-tournament",
                    10,
                    2,
                    today.epochSecond,
                    tomorrow.epochSecond,
                    emptyList(),
                )
            val startGgResponse =
                StartGgResponse(TournamentsData(TournamentsContainer(listOf(tournamentDto))))

            val expectedTournament =
                Tournament(
                    1,
                    "Test Tournament",
                    "test-tournament",
                    10,
                    TournamentState.ACTIVE,
                    today,
                    tomorrow,
                    emptyList(),
                )

            coEvery { startGgClient.getTournaments(perPage) } returns startGgResponse
            every { tournamentMapper.toDomain(tournamentDto) } returns expectedTournament

            // When
            val result = repository.getTournaments(perPage)

            // Then
            assertEquals(1, result.size)
            assertEquals(expectedTournament, result[0])

            coVerify { startGgClient.getTournaments(perPage) }
            io.mockk.verify { tournamentMapper.toDomain(tournamentDto) }
        }

    @Test
    fun `should return empty list when API returns no tournaments`() =
        runTest {
            // Given
            val perPage = 512

            val startGgResponse = StartGgResponse(TournamentsData(TournamentsContainer(emptyList())))

            coEvery { startGgClient.getTournaments(perPage) } returns startGgResponse

            // When
            val result = repository.getTournaments(perPage)

            // Then
            assertTrue(result.isEmpty())
            coVerify { startGgClient.getTournaments(perPage) }
        }

    @Test
    fun `should map multiple tournaments correctly`() =
        runTest {
            // Given
            val perPage = 512

            val today = Instant.now()
            val tomorrow = today.plus(1, ChronoUnit.DAYS)

            val tournamentDto1 =
                TournamentDto(
                    1,
                    "Tournament 1",
                    "tournament-1",
                    10,
                    2,
                    today.epochSecond,
                    tomorrow.epochSecond,
                    emptyList(),
                )
            val tournamentDto2 =
                TournamentDto(
                    2,
                    "Tournament 2",
                    "tournament-2",
                    20,
                    3,
                    today.epochSecond,
                    tomorrow.epochSecond,
                    emptyList(),
                )

            val startGgResponse =
                StartGgResponse(
                    TournamentsData(
                        TournamentsContainer(listOf(tournamentDto1, tournamentDto2)),
                    ),
                )

            val tournament1 =
                Tournament(
                    1,
                    "Tournament 1",
                    "tournament-1",
                    10,
                    TournamentState.ACTIVE,
                    today,
                    tomorrow,
                    emptyList(),
                )
            val tournament2 =
                Tournament(
                    2,
                    "Tournament 2",
                    "tournament-2",
                    20,
                    TournamentState.COMPLETED,
                    today,
                    tomorrow,
                    emptyList(),
                )

            coEvery { startGgClient.getTournaments(perPage) } returns startGgResponse
            every { tournamentMapper.toDomain(tournamentDto1) } returns tournament1
            every { tournamentMapper.toDomain(tournamentDto2) } returns tournament2

            // When
            val result = repository.getTournaments(perPage)

            // Then
            assertEquals(2, result.size)
            assertEquals(tournament1, result[0])
            assertEquals(tournament2, result[1])

            verify { tournamentMapper.toDomain(tournamentDto1) }
            verify { tournamentMapper.toDomain(tournamentDto2) }
        }

    @Test
    fun `should handle tournaments with events`() =
        runTest {
            // Given
            val perPage = 128

            val eventDto = EventDto(1L, "Singles", false, 32, Instant.now().epochSecond)
            val tournamentDto =
                TournamentDto(
                    1,
                    "Tournament with Events",
                    "tournament-events",
                    150,
                    2,
                    Instant.now().epochSecond,
                    Instant.now().plus(1, ChronoUnit.DAYS).epochSecond,
                    listOf(eventDto),
                )

            val event = Event(1L, "Singles", false, 32, Instant.now())
            val tournament =
                Tournament(
                    1,
                    "Tournament with Events",
                    "tournament-events",
                    150,
                    TournamentState.ACTIVE,
                    Instant.now(),
                    Instant.now().plus(1, ChronoUnit.DAYS),
                    listOf(event),
                )

            val startGgResponse =
                StartGgResponse(TournamentsData(TournamentsContainer(listOf(tournamentDto))))

            coEvery { startGgClient.getTournaments(perPage) } returns startGgResponse
            every { tournamentMapper.toDomain(tournamentDto) } returns tournament

            // When
            val result = repository.getTournaments(perPage)

            // Then
            assertEquals(1, result.size)
            assertEquals(1, result[0].events.size)
            assertEquals("Singles", result[0].events[0].name)
            coVerify { startGgClient.getTournaments(perPage) }
        }

    @Test
    fun `should propagate exceptions from startgg client`() =
        runTest {
            // Given
            val perPage = 512
            val expectedException = RuntimeException("API Error")

            coEvery { startGgClient.getTournaments(perPage) } throws expectedException

            // When & Then
            val exception = assertThrows<RuntimeException> { repository.getTournaments(perPage) }

            assertEquals("API Error", exception.message)
            coVerify { startGgClient.getTournaments(perPage) }
        }

    @Test
    fun `should propagate exceptions from tournament mapper`() =
        runTest {
            // Given
            val perPage = 512

            val tournamentDto = TournamentDto(1, "Test", "test", 10, 999, 0L, 0L, emptyList())
            val startGgResponse =
                StartGgResponse(TournamentsData(TournamentsContainer(listOf(tournamentDto))))
            val expectedException = IllegalArgumentException("Unknown tournament state: 999")

            coEvery { startGgClient.getTournaments(perPage) } returns startGgResponse
            every { tournamentMapper.toDomain(tournamentDto) } throws expectedException

            // When & Then
            val exception =
                assertThrows<IllegalArgumentException> { repository.getTournaments(perPage) }

            assertEquals("Unknown tournament state: 999", exception.message)
            coVerify { startGgClient.getTournaments(perPage) }
            verify { tournamentMapper.toDomain(tournamentDto) }
        }

    @Test
    fun `should handle different perPage parameters`() =
        runTest {
            // Given
            val customPerPage = 64

            val startGgResponse = StartGgResponse(TournamentsData(TournamentsContainer(emptyList())))

            coEvery { startGgClient.getTournaments(customPerPage) } returns startGgResponse

            // When
            val result = repository.getTournaments(customPerPage)

            // Then
            assertTrue(result.isEmpty())
            coVerify { startGgClient.getTournaments(customPerPage) }
        }
}
