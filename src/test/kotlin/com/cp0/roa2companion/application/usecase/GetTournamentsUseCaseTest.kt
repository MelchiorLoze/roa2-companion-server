package com.cp0.roa2companion.application.usecase

import com.cp0.roa2companion.domain.entity.Event
import com.cp0.roa2companion.domain.entity.Tournament
import com.cp0.roa2companion.domain.entity.TournamentState
import com.cp0.roa2companion.domain.repository.TournamentRepository
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.mockk
import kotlinx.coroutines.test.runTest
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertThrows
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.DisplayName
import org.junit.jupiter.api.Nested
import org.junit.jupiter.api.Test
import java.time.Instant
import java.time.temporal.ChronoUnit

class GetTournamentsUseCaseTest {
    private lateinit var tournamentRepository: TournamentRepository
    private lateinit var useCase: GetTournamentsUseCase

    @BeforeEach
    fun setUp() {
        tournamentRepository = mockk()
        useCase = GetTournamentsUseCase(tournamentRepository)
    }

    @Nested
    @DisplayName("execute")
    inner class Execute {
        @Test
        fun `should return paginated tournaments with default parameters`() =
            runTest {
                // Given
                val now = Instant.now()
                val tournaments = createTournamentList(2, now)

                coEvery { tournamentRepository.getAllTournaments() } returns tournaments

                // When
                val result = useCase.execute()

                // Then
                assertEquals(1, result.page)
                assertEquals(20, result.size)
                assertEquals(2, result.totalElements)
                assertEquals(2, result.content.size)
                assertEquals(1, result.totalPages)
                assertFalse(result.hasNext)
                assertFalse(result.hasPrevious)

                coVerify(exactly = 1) { tournamentRepository.getAllTournaments() }
            }

        @Test
        fun `should return paginated tournaments with custom parameters`() =
            runTest {
                // Given
                val now = Instant.now()
                val tournaments = createTournamentList(5, now)

                coEvery { tournamentRepository.getAllTournaments() } returns tournaments

                // When
                val result = useCase.execute(page = 2, size = 3)

                // Then
                assertEquals(2, result.page)
                assertEquals(3, result.size)
                assertEquals(5, result.totalElements)
                assertEquals(2, result.content.size) // Page 1 has 2 items (items 3-4 of 5 total)
                assertEquals(2, result.totalPages)
                assertFalse(result.hasNext)
                assertTrue(result.hasPrevious)

                // Verify content is correctly paginated
                assertEquals(4L, result.content[0].id)
                assertEquals(5L, result.content[1].id)

                coVerify(exactly = 1) { tournamentRepository.getAllTournaments() }
            }

        @Test
        fun `should return empty result when no tournaments match criteria`() =
            runTest {
                // Given
                val now = Instant.now()
                val inactiveTournaments =
                    listOf(
                        createTournament(
                            1L,
                            "Past Tournament",
                            TournamentState.COMPLETED,
                            now.minus(2, ChronoUnit.DAYS),
                            now.minus(1, ChronoUnit.DAYS),
                            150,
                        ),
                        createTournament(
                            2L,
                            "Small Tournament",
                            TournamentState.ONGOING,
                            now,
                            now.plus(1, ChronoUnit.DAYS),
                            100,
                            events =
                                listOf(
                                    createEvent(
                                        1L,
                                        "Event 1",
                                        false,
                                        10,
                                        now.plus(1, ChronoUnit.HOURS),
                                    ),
                                ),
                        ),
                    )

                coEvery { tournamentRepository.getAllTournaments() } returns inactiveTournaments

                // When
                val result = useCase.execute()

                // Then
                assertEquals(1, result.page)
                assertEquals(20, result.size)
                assertEquals(0, result.totalElements)
                assertEquals(0, result.content.size)
                assertEquals(0, result.totalPages)
                assertFalse(result.hasNext)
                assertFalse(result.hasPrevious)

                coVerify(exactly = 1) { tournamentRepository.getAllTournaments() }
            }

        @Test
        fun `should handle empty tournament list from repository`() =
            runTest {
                // Given
                coEvery { tournamentRepository.getAllTournaments() } returns emptyList()

                // When
                val result = useCase.execute()

                // Then
                assertEquals(1, result.page)
                assertEquals(20, result.size)
                assertEquals(0, result.totalElements)
                assertEquals(0, result.content.size)
                assertEquals(0, result.totalPages)
                assertFalse(result.hasNext)
                assertFalse(result.hasPrevious)

                coVerify(exactly = 1) { tournamentRepository.getAllTournaments() }
            }

        @Test
        fun `should return empty content when requesting page beyond available data`() =
            runTest {
                // Given
                val now = Instant.now()
                val tournaments = createTournamentList(2, now)

                coEvery { tournamentRepository.getAllTournaments() } returns tournaments

                // When
                val result = useCase.execute(page = 10, size = 20)

                // Then
                assertEquals(10, result.page)
                assertEquals(20, result.size)
                assertEquals(2, result.totalElements)
                assertEquals(0, result.content.size) // No content for page 10
                assertEquals(1, result.totalPages)
                assertFalse(result.hasNext)
                assertTrue(result.hasPrevious)

                coVerify(exactly = 1) { tournamentRepository.getAllTournaments() }
            }

        @Test
        fun `should handle single tournament per page`() =
            runTest {
                // Given
                val now = Instant.now()
                val tournaments = createTournamentList(5, now)

                coEvery { tournamentRepository.getAllTournaments() } returns tournaments

                // When
                val result = useCase.execute(page = 3, size = 1)

                // Then
                assertEquals(3, result.page)
                assertEquals(1, result.size)
                assertEquals(5, result.totalElements)
                assertEquals(1, result.content.size)
                assertEquals(5, result.totalPages)
                assertTrue(result.hasNext)
                assertTrue(result.hasPrevious)

                // Verify correct tournament is returned (3rd tournament)
                assertEquals(3L, result.content[0].id)

                coVerify(exactly = 1) { tournamentRepository.getAllTournaments() }
            }

        @Test
        fun `should handle several tournaments per page`() =
            runTest {
                // Given
                val now = Instant.now()
                val tournaments = createTournamentList(20, now)

                coEvery { tournamentRepository.getAllTournaments() } returns tournaments

                // When
                val result = useCase.execute(page = 3, size = 5)

                // Then
                assertEquals(3, result.page)
                assertEquals(5, result.size)
                assertEquals(20, result.totalElements)
                assertEquals(5, result.content.size)
                assertEquals(4, result.totalPages)
                assertTrue(result.hasNext)
                assertTrue(result.hasPrevious)

                // Verify correct tournament is returned (11th tournament)
                assertEquals(11L, result.content[0].id)

                coVerify(exactly = 1) { tournamentRepository.getAllTournaments() }
            }

        @Test
        fun `should filter tournaments by business logic criteria`() =
            runTest {
                // Given
                val now = Instant.now()
                val allTournaments =
                    listOf(
                        // Should be included: ONGOING, future end date, >20 entrants
                        createTournament(
                            1L,
                            "Active Tournament 1",
                            TournamentState.ONGOING,
                            now,
                            now.plus(1, ChronoUnit.DAYS),
                            150,
                        ),
                        // Should be included: UPCOMING, future end date, >20 entrants
                        createTournament(
                            2L,
                            "Upcoming Tournament",
                            TournamentState.UPCOMING,
                            now.plus(1, ChronoUnit.HOURS),
                            now.plus(2, ChronoUnit.DAYS),
                            200,
                        ),
                        // Should be excluded: COMPLETED state
                        createTournament(
                            3L,
                            "Completed Tournament",
                            TournamentState.COMPLETED,
                            now.minus(1, ChronoUnit.DAYS),
                            now.plus(1, ChronoUnit.DAYS),
                            250,
                        ),
                        // Should be excluded: past end date
                        createTournament(
                            4L,
                            "Past Tournament",
                            TournamentState.ONGOING,
                            now.minus(2, ChronoUnit.DAYS),
                            now.minus(1, ChronoUnit.HOURS),
                            180,
                        ),
                        // Should be excluded: <20 entrants
                        createTournament(
                            5L,
                            "Small Tournament",
                            TournamentState.ONGOING,
                            now,
                            now.plus(1, ChronoUnit.DAYS),
                            110,
                            events =
                                listOf(
                                    createEvent(
                                        1L,
                                        "Event 1",
                                        false,
                                        10,
                                        now.plus(1, ChronoUnit.HOURS),
                                    ),
                                    createEvent(
                                        2L,
                                        "Event 2",
                                        true,
                                        15,
                                        now.plus(2, ChronoUnit.HOURS),
                                    ),
                                ),
                        ),
                        // Should be excluded: no events
                        createTournament(
                            6L,
                            "Tiny Tournament",
                            TournamentState.UPCOMING,
                            now,
                            now.plus(1, ChronoUnit.DAYS),
                            50,
                            events = emptyList(),
                        ),
                    )

                coEvery { tournamentRepository.getAllTournaments() } returns allTournaments

                // When
                val result = useCase.execute()

                // Then
                assertEquals(2, result.totalElements)
                assertEquals(2, result.content.size)

                // Verify only the correct tournaments are included
                val returnedIds = result.content.map { it.id }
                assertTrue(returnedIds.contains(1L))
                assertTrue(returnedIds.contains(2L))
                assertFalse(returnedIds.contains(3L))
                assertFalse(returnedIds.contains(4L))
                assertFalse(returnedIds.contains(5L))
                assertFalse(returnedIds.contains(6L))

                coVerify(exactly = 1) { tournamentRepository.getAllTournaments() }
            }
    }

    @Nested
    @DisplayName("parameter validation")
    inner class ParameterValidation {
        @Test
        fun `should throw exception when page is negative`() {
            // Given & When & Then
            assertThrows(IllegalArgumentException::class.java) {
                runTest { useCase.execute(page = -1) }
            }
                .also { exception ->
                    assertEquals("page must be greater than 0", exception.message)
                }
        }

        @Test
        fun `should throw exception when page is zero`() {
            // Given & When & Then
            assertThrows(IllegalArgumentException::class.java) {
                runTest { useCase.execute(page = 0) }
            }
                .also { exception ->
                    assertEquals("page must be greater than 0", exception.message)
                }
        }

        @Test
        fun `should throw exception when size is zero`() {
            // Given & When & Then
            assertThrows(IllegalArgumentException::class.java) {
                runTest { useCase.execute(size = 0) }
            }
                .also { exception ->
                    assertEquals("size must be between 1 and 100", exception.message)
                }
        }

        @Test
        fun `should throw exception when size is greater than 100`() {
            // Given & When & Then
            assertThrows(IllegalArgumentException::class.java) {
                runTest { useCase.execute(size = 101) }
            }
                .also { exception ->
                    assertEquals("size must be between 1 and 100", exception.message)
                }
        }

        @Test
        fun `should accept boundary values for size`() =
            runTest {
                // Given
                coEvery { tournamentRepository.getAllTournaments() } returns emptyList()

                // When & Then - should not throw exceptions
                useCase.execute(size = 1)
                useCase.execute(size = 100)

                coVerify(exactly = 2) { tournamentRepository.getAllTournaments() }
            }
    }

    @Nested
    @DisplayName("edge cases")
    inner class EdgeCases {
        @Test
        fun `should handle tournaments with exact boundary conditions`() =
            runTest {
                // Given
                val now = Instant.now()
                val boundaryTournaments =
                    listOf(
                        // Tournament ending exactly now (should be excluded - not isAfter now)
                        createTournament(
                            1L,
                            "Ending Now",
                            TournamentState.ONGOING,
                            now.minus(1, ChronoUnit.HOURS),
                            now,
                            101,
                        ),
                        // Tournament with exactly 101 attendees and future end (should be
                        // included)
                        createTournament(
                            2L,
                            "Min Attendees",
                            TournamentState.ONGOING,
                            now,
                            now.plus(1, ChronoUnit.HOURS),
                            101,
                        ),
                    )

                coEvery { tournamentRepository.getAllTournaments() } returns boundaryTournaments

                // When
                val result = useCase.execute()

                // Then
                assertEquals(1, result.totalElements)
                assertEquals(2L, result.content[0].id)

                coVerify(exactly = 1) { tournamentRepository.getAllTournaments() }
            }

        @Test
        fun `should handle tournaments with events`() =
            runTest {
                // Given
                val now = Instant.now()
                val events =
                    listOf(
                        Event(
                            id = 1L,
                            name = "Singles Event",
                            isOnline = false,
                            numEntrants = 64,
                            startAt = now.plus(1, ChronoUnit.HOURS),
                        ),
                        Event(
                            id = 2L,
                            name = "Doubles Event",
                            isOnline = true,
                            numEntrants = 32,
                            startAt = now.plus(2, ChronoUnit.HOURS),
                        ),
                    )

                val tournament =
                    Tournament(
                        id = 1L,
                        name = "Tournament with Events",
                        slug = "tournament-with-events",
                        numAttendees = 150,
                        state = TournamentState.UPCOMING,
                        startAt = now.plus(1, ChronoUnit.HOURS),
                        endAt = now.plus(1, ChronoUnit.DAYS),
                        events = events,
                    )

                coEvery { tournamentRepository.getAllTournaments() } returns listOf(tournament)

                // When
                val result = useCase.execute()

                // Then
                assertEquals(1, result.totalElements)
                assertEquals(1L, result.content[0].id)
                assertEquals(2, result.content[0].events.size)
                assertEquals("Singles Event", result.content[0].events[0].name)
                assertEquals("Doubles Event", result.content[0].events[1].name)

                coVerify(exactly = 1) { tournamentRepository.getAllTournaments() }
            }

        @Test
        fun `should maintain correct pagination metadata for partial last page`() =
            runTest {
                // Given: 7 tournaments, requesting page 3 with size 3
                val now = Instant.now()
                val tournaments = createTournamentList(7, now)

                coEvery { tournamentRepository.getAllTournaments() } returns tournaments

                // When
                val result = useCase.execute(page = 3, size = 3)

                // Then
                assertEquals(3, result.page)
                assertEquals(3, result.size)
                assertEquals(7, result.totalElements)
                assertEquals(1, result.content.size) // Last page has only 1 item
                assertEquals(3, result.totalPages) // (7 + 3 - 1) / 3 = 3
                assertFalse(result.hasNext)
                assertTrue(result.hasPrevious)

                // Verify correct tournament is returned (7th tournament, 0-indexed as 6)
                assertEquals(7L, result.content[0].id)

                coVerify(exactly = 1) { tournamentRepository.getAllTournaments() }
            }
    }

    @Nested
    @DisplayName("repository integration")
    inner class RepositoryIntegration {
        @Test
        fun `should handle repository exceptions gracefully`() {
            // Given
            coEvery { tournamentRepository.getAllTournaments() } throws
                RuntimeException("Repository error")

            // When & Then
            assertThrows(RuntimeException::class.java) { runTest { useCase.execute() } }

            coVerify(exactly = 1) { tournamentRepository.getAllTournaments() }
        }

        @Test
        fun `should call repository exactly once per execution`() =
            runTest {
                // Given
                val now = Instant.now()
                val tournaments = createTournamentList(2, now)

                coEvery { tournamentRepository.getAllTournaments() } returns tournaments

                // When
                useCase.execute()
                useCase.execute(page = 1)
                useCase.execute(size = 10)

                // Then
                coVerify(exactly = 3) { tournamentRepository.getAllTournaments() }
            }
    }

    // Test helper methods
    private fun createTournament(
        id: Long,
        name: String,
        state: TournamentState,
        startAt: Instant,
        endAt: Instant,
        numAttendees: Int,
        events: List<Event> = createEventList(2, startAt),
    ): Tournament {
        return Tournament(
            id = id,
            name = name,
            slug = name.lowercase().replace(" ", "-"),
            numAttendees = numAttendees,
            state = state,
            startAt = startAt,
            endAt = endAt,
            events = events,
        )
    }

    private fun createTournamentList(
        numTournaments: Int,
        now: Instant,
    ): List<Tournament> {
        return (1..numTournaments).map { i ->
            createTournament(
                id = i.toLong(),
                name = "Tournament $i",
                state = TournamentState.ONGOING,
                startAt = now.plus(i.toLong(), ChronoUnit.DAYS),
                endAt = now.plus(i.toLong() + 1, ChronoUnit.DAYS),
                numAttendees = 100,
            )
        }
    }

    private fun createEvent(
        id: Long,
        name: String,
        isOnline: Boolean,
        numEntrants: Int,
        startAt: Instant,
    ): Event {
        return Event(
            id = id,
            name = name,
            isOnline = isOnline,
            numEntrants = numEntrants,
            startAt = startAt,
        )
    }

    private fun createEventList(
        numEvents: Int,
        now: Instant,
    ): List<Event> {
        return (1..numEvents).map { i ->
            createEvent(
                id = i.toLong(),
                name = "Event $i",
                isOnline = i % 2 == 0,
                numEntrants = i * 100,
                startAt = now.plus(i.toLong(), ChronoUnit.HOURS),
            )
        }
    }
}
