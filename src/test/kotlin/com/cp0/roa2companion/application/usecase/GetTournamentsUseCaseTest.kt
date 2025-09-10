package com.cp0.roa2companion.application.usecase

import com.cp0.roa2companion.domain.entity.Tournament
import com.cp0.roa2companion.domain.entity.TournamentState
import com.cp0.roa2companion.domain.repository.TournamentRepository
import io.mockk.*
import kotlinx.coroutines.test.runTest
import org.junit.jupiter.api.Assertions.*
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.assertThrows
import org.springframework.boot.test.context.SpringBootTest
import org.springframework.test.context.TestPropertySource
import java.time.Instant
import java.time.temporal.ChronoUnit

@SpringBootTest
@TestPropertySource(properties = ["spring.cache.type=none"])
class GetTournamentsUseCaseTest {
    private lateinit var tournamentRepository: TournamentRepository
    private lateinit var getTournamentsUseCase: GetTournamentsUseCase

    @BeforeEach
    fun setUp() {
        tournamentRepository = mockk()
        getTournamentsUseCase = GetTournamentsUseCase(tournamentRepository)
    }

    @Test
    fun `should return tournaments filtering by state, end date, and attendees`() =
        runTest {
            // Given

            val perPage = 512

            val now = Instant.now()
            val future = now.plus(1, ChronoUnit.DAYS)
            val past = now.minus(1, ChronoUnit.DAYS)

            val repositoryTournaments =
                listOf(
                    Tournament(
                        1,
                        "Valid Tournament",
                        "valid",
                        110,
                        TournamentState.ACTIVE,
                        now,
                        future,
                        emptyList(),
                    ),
                    Tournament(
                        2,
                        "Completed Tournament",
                        "completed",
                        120,
                        TournamentState.COMPLETED,
                        now,
                        future,
                        emptyList(),
                    ),
                    Tournament(
                        3,
                        "Past Tournament",
                        "past",
                        130,
                        TournamentState.ACTIVE,
                        now,
                        past,
                        emptyList(),
                    ),
                    Tournament(
                        4,
                        "Small Tournament",
                        "small",
                        50,
                        TournamentState.ACTIVE,
                        now,
                        future,
                        emptyList(),
                    ),
                    Tournament(
                        5,
                        "Valid Created",
                        "valid-created",
                        150,
                        TournamentState.CREATED,
                        now,
                        future,
                        emptyList(),
                    ),
                )

            val expectedTournaments =
                listOf(
                    Tournament(
                        1,
                        "Valid Tournament",
                        "valid",
                        110,
                        TournamentState.ACTIVE,
                        now,
                        future,
                        emptyList(),
                    ),
                    Tournament(
                        5,
                        "Valid Created",
                        "valid-created",
                        150,
                        TournamentState.CREATED,
                        now,
                        future,
                        emptyList(),
                    ),
                )

            coEvery { tournamentRepository.getTournaments(perPage) } returns repositoryTournaments

            // When
            val result = getTournamentsUseCase.execute(perPage)

            // Then
            assertEquals(expectedTournaments, result)
            assertEquals(2, result.size)
            assertFalse(result.any { it.state == TournamentState.COMPLETED })
            assertTrue(result.all { it.endAt.isAfter(now) })
            assertTrue(result.all { it.numAttendees > 100 })
            coVerify { tournamentRepository.getTournaments(perPage) }
        }

    @Test
    fun `should use default perPage when not specified`() =
        runTest {
            // Given

            val future = Instant.now().plus(1, ChronoUnit.DAYS)
            val repositoryTournaments =
                listOf(
                    Tournament(
                        1,
                        "Tournament 1",
                        "tournament-1",
                        110,
                        TournamentState.ACTIVE,
                        Instant.now(),
                        future,
                        emptyList(),
                    ),
                )

            coEvery { tournamentRepository.getTournaments(20) } returns repositoryTournaments

            // When
            val result = getTournamentsUseCase.execute()

            // Then
            assertEquals(1, result.size)
            coVerify { tournamentRepository.getTournaments(20) }
        }

    @Test
    fun `should return empty list when no tournaments found`() =
        runTest {
            // Given

            val perPage = 512

            coEvery { tournamentRepository.getTournaments(perPage) } returns emptyList()

            // When
            val result = getTournamentsUseCase.execute(perPage)

            // Then
            assertTrue(result.isEmpty())
            coVerify { tournamentRepository.getTournaments(perPage) }
        }

    @Test
    fun `should return empty list when all tournaments are filtered out`() =
        runTest {
            // Given

            val perPage = 512
            val now = Instant.now()
            val past = now.minus(1, ChronoUnit.DAYS)
            val repositoryTournaments =
                listOf(
                    Tournament(
                        1,
                        "Completed Tournament",
                        "completed",
                        110,
                        TournamentState.COMPLETED,
                        now,
                        now.plus(1, ChronoUnit.DAYS),
                        emptyList(),
                    ),
                    Tournament(
                        2,
                        "Past Tournament",
                        "past",
                        120,
                        TournamentState.ACTIVE,
                        now,
                        past,
                        emptyList(),
                    ),
                    Tournament(
                        3,
                        "Small Tournament",
                        "small",
                        50,
                        TournamentState.ACTIVE,
                        now,
                        now.plus(1, ChronoUnit.DAYS),
                        emptyList(),
                    ),
                )

            coEvery { tournamentRepository.getTournaments(perPage) } returns repositoryTournaments

            // When
            val result = getTournamentsUseCase.execute(perPage)

            // Then
            assertTrue(result.isEmpty())
            coVerify { tournamentRepository.getTournaments(perPage) }
        }

    @Test
    fun `should filter tournaments with exactly 100 attendees`() =
        runTest {
            // Given

            val perPage = 512
            val future = Instant.now().plus(1, ChronoUnit.DAYS)
            val repositoryTournaments =
                listOf(
                    Tournament(
                        1,
                        "Tournament with 100",
                        "exactly-100",
                        100,
                        TournamentState.ACTIVE,
                        Instant.now(),
                        future,
                        emptyList(),
                    ),
                    Tournament(
                        2,
                        "Tournament with 101",
                        "more-than-100",
                        101,
                        TournamentState.ACTIVE,
                        Instant.now(),
                        future,
                        emptyList(),
                    ),
                )

            coEvery { tournamentRepository.getTournaments(perPage) } returns repositoryTournaments

            // When
            val result = getTournamentsUseCase.execute(perPage)

            // Then
            assertEquals(1, result.size)
            assertEquals("more-than-100", result[0].slug)
            assertTrue(result.all { it.numAttendees > 100 })
            coVerify { tournamentRepository.getTournaments(perPage) }
        }

    @Test
    fun `should validate perPage parameter range`() =
        runTest {
            // Given

            // When & Then - Test invalid values
            assertThrows<IllegalArgumentException> { getTournamentsUseCase.execute(0) }

            assertThrows<IllegalArgumentException> { getTournamentsUseCase.execute(-1) }

            assertThrows<IllegalArgumentException> { getTournamentsUseCase.execute(513) }

            // Test valid boundary values
            coEvery { tournamentRepository.getTournaments(1) } returns emptyList()
            val result1 = getTournamentsUseCase.execute(1)
            assertNotNull(result1)

            coEvery { tournamentRepository.getTournaments(512) } returns emptyList()
            val result2 = getTournamentsUseCase.execute(512)
            assertNotNull(result2)
        }

    @Test
    fun `should handle tournaments ending exactly now`() =
        runTest {
            // Given

            val perPage = 512
            val now = Instant.now()
            val repositoryTournaments =
                listOf(
                    Tournament(
                        1,
                        "Ending Now",
                        "ending-now",
                        110,
                        TournamentState.ACTIVE,
                        now,
                        now,
                        emptyList(),
                    ),
                    Tournament(
                        2,
                        "Ending Later",
                        "ending-later",
                        120,
                        TournamentState.ACTIVE,
                        now,
                        now.plus(1, ChronoUnit.SECONDS),
                        emptyList(),
                    ),
                )

            coEvery { tournamentRepository.getTournaments(perPage) } returns repositoryTournaments

            // When
            val result = getTournamentsUseCase.execute(perPage)

            // Then
            assertEquals(1, result.size)
            assertEquals("ending-later", result[0].slug)
            assertTrue(result.all { it.endAt.isAfter(now) })
            coVerify { tournamentRepository.getTournaments(perPage) }
        }

    @Test
    fun `should include all valid tournament states except completed`() =
        runTest {
            // Given

            val perPage = 512
            val future = Instant.now().plus(1, ChronoUnit.DAYS)
            val repositoryTournaments =
                listOf(
                    Tournament(
                        1,
                        "Active Tournament",
                        "active",
                        110,
                        TournamentState.ACTIVE,
                        Instant.now(),
                        future,
                        emptyList(),
                    ),
                    Tournament(
                        2,
                        "Created Tournament",
                        "created",
                        120,
                        TournamentState.CREATED,
                        Instant.now(),
                        future,
                        emptyList(),
                    ),
                    Tournament(
                        3,
                        "Completed Tournament",
                        "completed",
                        130,
                        TournamentState.COMPLETED,
                        Instant.now(),
                        future,
                        emptyList(),
                    ),
                )

            coEvery { tournamentRepository.getTournaments(perPage) } returns repositoryTournaments

            // When
            val result = getTournamentsUseCase.execute(perPage)

            // Then
            assertEquals(2, result.size)
            assertTrue(result.any { it.state == TournamentState.ACTIVE })
            assertTrue(result.any { it.state == TournamentState.CREATED })
            assertFalse(result.any { it.state == TournamentState.COMPLETED })
            coVerify { tournamentRepository.getTournaments(perPage) }
        }
}
