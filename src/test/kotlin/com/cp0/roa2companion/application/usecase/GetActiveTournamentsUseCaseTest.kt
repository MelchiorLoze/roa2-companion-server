package com.cp0.roa2companion.application.usecase

import com.cp0.roa2companion.domain.entity.Event
import com.cp0.roa2companion.domain.entity.Tournament
import com.cp0.roa2companion.domain.entity.TournamentState
import com.cp0.roa2companion.domain.repository.TournamentRepository
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.mockk
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.test.runTest
import org.assertj.core.api.Assertions.assertThat
import org.assertj.core.api.Assertions.assertThatThrownBy
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.DisplayName
import org.junit.jupiter.api.Nested
import org.junit.jupiter.api.Test
import java.time.Instant
import java.time.temporal.ChronoUnit

class GetActiveTournamentsUseCaseTest {
    private lateinit var tournamentRepository: TournamentRepository
    private lateinit var useCase: GetActiveTournamentsUseCase

    @BeforeEach
    fun setUp() {
        tournamentRepository = mockk()
        useCase = GetActiveTournamentsUseCase(tournamentRepository)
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

                coEvery { tournamentRepository.getActiveTournamentCandidates() } returns tournaments

                // When
                val result = useCase.execute()

                // Then
                assertThat(result.page).isEqualTo(1)
                assertThat(result.size).isEqualTo(20)
                assertThat(result.totalElements).isEqualTo(2)
                assertThat(result.content).hasSize(2)
                assertThat(result.totalPages).isEqualTo(1)
                assertThat(result.hasNext).isFalse()
                assertThat(result.hasPrevious).isFalse()

                coVerify(exactly = 1) { tournamentRepository.getActiveTournamentCandidates() }
            }

        @Test
        fun `should return paginated tournaments with custom parameters`() =
            runTest {
                // Given
                val now = Instant.now()
                val tournaments = createTournamentList(5, now)

                coEvery { tournamentRepository.getActiveTournamentCandidates() } returns tournaments

                // When
                val result = useCase.execute(page = 2, size = 3)

                // Then
                assertThat(result.page).isEqualTo(2)
                assertThat(result.size).isEqualTo(3)
                assertThat(result.totalElements).isEqualTo(5)
                assertThat(result.content).hasSize(2)
                assertThat(result.totalPages).isEqualTo(2)
                assertThat(result.hasNext).isFalse()
                assertThat(result.hasPrevious).isTrue()
                assertThat(result.content[0].id).isEqualTo(4L)
                assertThat(result.content[1].id).isEqualTo(5L)

                coVerify(exactly = 1) { tournamentRepository.getActiveTournamentCandidates() }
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
                                        10,
                                        now.plus(1, ChronoUnit.HOURS),
                                    ),
                                ),
                        ),
                    )

                coEvery { tournamentRepository.getActiveTournamentCandidates() } returns
                    inactiveTournaments

                // When
                val result = useCase.execute()

                // Then
                assertThat(result.page).isEqualTo(1)
                assertThat(result.size).isEqualTo(20)
                assertThat(result.totalElements).isZero()
                assertThat(result.content).isEmpty()
                assertThat(result.totalPages).isZero()
                assertThat(result.hasNext).isFalse()
                assertThat(result.hasPrevious).isFalse()

                coVerify(exactly = 1) { tournamentRepository.getActiveTournamentCandidates() }
            }

        @Test
        fun `should handle empty tournament list from repository`() =
            runTest {
                // Given
                coEvery { tournamentRepository.getActiveTournamentCandidates() } returns emptyList()

                // When
                val result = useCase.execute()

                // Then
                assertThat(result.page).isEqualTo(1)
                assertThat(result.size).isEqualTo(20)
                assertThat(result.totalElements).isZero()
                assertThat(result.content).isEmpty()
                assertThat(result.totalPages).isZero()
                assertThat(result.hasNext).isFalse()
                assertThat(result.hasPrevious).isFalse()

                coVerify(exactly = 1) { tournamentRepository.getActiveTournamentCandidates() }
            }

        @Test
        fun `should return empty content when requesting page beyond available data`() =
            runTest {
                // Given
                val now = Instant.now()
                val tournaments = createTournamentList(2, now)

                coEvery { tournamentRepository.getActiveTournamentCandidates() } returns tournaments

                // When
                val result = useCase.execute(page = 10, size = 20)

                // Then
                assertThat(result.page).isEqualTo(10)
                assertThat(result.size).isEqualTo(20)
                assertThat(result.totalElements).isEqualTo(2)
                assertThat(result.content).isEmpty()
                assertThat(result.totalPages).isEqualTo(1)
                assertThat(result.hasNext).isFalse()
                assertThat(result.hasPrevious).isTrue()

                coVerify(exactly = 1) { tournamentRepository.getActiveTournamentCandidates() }
            }

        @Test
        fun `should handle single tournament per page`() =
            runTest {
                // Given
                val now = Instant.now()
                val tournaments = createTournamentList(5, now)

                coEvery { tournamentRepository.getActiveTournamentCandidates() } returns tournaments

                // When
                val result = useCase.execute(page = 3, size = 1)

                // Then
                assertThat(result.page).isEqualTo(3)
                assertThat(result.size).isEqualTo(1)
                assertThat(result.totalElements).isEqualTo(5)
                assertThat(result.content).hasSize(1)
                assertThat(result.totalPages).isEqualTo(5)
                assertThat(result.hasNext).isTrue()
                assertThat(result.hasPrevious).isTrue()
                assertThat(result.content[0].id).isEqualTo(3L)

                coVerify(exactly = 1) { tournamentRepository.getActiveTournamentCandidates() }
            }

        @Test
        fun `should handle several tournaments per page`() =
            runTest {
                // Given
                val now = Instant.now()
                val tournaments = createTournamentList(20, now)

                coEvery { tournamentRepository.getActiveTournamentCandidates() } returns tournaments

                // When
                val result = useCase.execute(page = 3, size = 5)

                // Then
                assertThat(result.page).isEqualTo(3)
                assertThat(result.size).isEqualTo(5)
                assertThat(result.totalElements).isEqualTo(20)
                assertThat(result.content).hasSize(5)
                assertThat(result.totalPages).isEqualTo(4)
                assertThat(result.hasNext).isTrue()
                assertThat(result.hasPrevious).isTrue()
                assertThat(result.content[0].id).isEqualTo(11L)

                coVerify(exactly = 1) { tournamentRepository.getActiveTournamentCandidates() }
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
                                        10,
                                        now.plus(1, ChronoUnit.HOURS),
                                    ),
                                    createEvent(
                                        2L,
                                        "Event 2",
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

                coEvery { tournamentRepository.getActiveTournamentCandidates() } returns allTournaments

                // When
                val result = useCase.execute()

                // Then
                assertThat(result.totalElements).isEqualTo(2)
                assertThat(result.content).hasSize(2)

                val returnedIds = result.content.map { it.id }
                assertThat(returnedIds).contains(1L, 2L)
                assertThat(returnedIds).doesNotContain(3L, 5L, 6L)

                coVerify(exactly = 1) { tournamentRepository.getActiveTournamentCandidates() }
            }
    }

    @Nested
    @DisplayName("parameter validation")
    inner class ParameterValidation {
        @Test
        fun `should throw exception when page is negative`() =
            runTest {
                // Then
                assertThatThrownBy { runBlocking { useCase.execute(page = -1) } }
                    .isInstanceOf(IllegalArgumentException::class.java)
                    .hasMessage("page must be greater than 0")
            }

        @Test
        fun `should throw exception when page is zero`() =
            runTest {
                // Given & When & Then
                assertThatThrownBy { runBlocking { useCase.execute(page = 0) } }
                    .isInstanceOf(IllegalArgumentException::class.java)
                    .hasMessage("page must be greater than 0")
            }

        @Test
        fun `should throw exception when size is zero`() =
            runTest {
                // Then
                assertThatThrownBy { runBlocking { useCase.execute(size = 0) } }
                    .isInstanceOf(IllegalArgumentException::class.java)
                    .hasMessage("size must be between 1 and 100")
            }

        @Test
        fun `should throw exception when size is greater than 100`() =
            runTest {
                // Then
                assertThatThrownBy { runBlocking { useCase.execute(size = 101) } }
                    .isInstanceOf(IllegalArgumentException::class.java)
                    .hasMessage("size must be between 1 and 100")
            }

        @Test
        fun `should accept boundary values for size`() =
            runTest {
                // Given
                coEvery { tournamentRepository.getActiveTournamentCandidates() } returns emptyList()

                // When
                useCase.execute(size = 1)
                useCase.execute(size = 100)

                // Then
                coVerify(exactly = 2) { tournamentRepository.getActiveTournamentCandidates() }
            }
    }

    @Nested
    @DisplayName("edge cases")
    inner class EdgeCases {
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
                            numEntrants = 64,
                            startAt = now.plus(1, ChronoUnit.HOURS),
                        ),
                        Event(
                            id = 2L,
                            name = "Doubles Event",
                            numEntrants = 32,
                            startAt = now.plus(2, ChronoUnit.HOURS),
                        ),
                    )

                val tournament =
                    Tournament(
                        id = 1L,
                        name = "Tournament with Events",
                        slug = "tournament-with-events",
                        countryCode = null,
                        isOnline = false,
                        numAttendees = 150,
                        state = TournamentState.UPCOMING,
                        startAt = now.plus(1, ChronoUnit.HOURS),
                        endAt = now.plus(1, ChronoUnit.DAYS),
                        events = events,
                    )

                coEvery { tournamentRepository.getActiveTournamentCandidates() } returns
                    listOf(tournament)

                // When
                val result = useCase.execute()

                // Then
                assertThat(result.totalElements).isEqualTo(1)
                assertThat(result.content[0].id).isEqualTo(1L)
                assertThat(result.content[0].events).hasSize(2)
                assertThat(result.content[0].events[0].name).isEqualTo("Singles Event")
                assertThat(result.content[0].events[1].name).isEqualTo("Doubles Event")

                coVerify(exactly = 1) { tournamentRepository.getActiveTournamentCandidates() }
            }

        @Test
        fun `should maintain correct pagination metadata for partial last page`() =
            runTest {
                // Given
                val now = Instant.now()
                val tournaments = createTournamentList(7, now)

                coEvery { tournamentRepository.getActiveTournamentCandidates() } returns tournaments

                // When
                val result = useCase.execute(page = 3, size = 3)

                // Then
                assertThat(result.page).isEqualTo(3)
                assertThat(result.size).isEqualTo(3)
                assertThat(result.totalElements).isEqualTo(7)
                assertThat(result.content).hasSize(1)
                assertThat(result.totalPages).isEqualTo(3)
                assertThat(result.hasNext).isFalse()
                assertThat(result.hasPrevious).isTrue()
                assertThat(result.content[0].id).isEqualTo(7L)

                coVerify(exactly = 1) { tournamentRepository.getActiveTournamentCandidates() }
            }
    }

    @Nested
    @DisplayName("repository integration")
    inner class RepositoryIntegration {
        @Test
        fun `should handle repository exceptions gracefully`() =
            runTest {
                // Given
                coEvery { tournamentRepository.getActiveTournamentCandidates() } throws
                    RuntimeException("Repository error")

                // Then
                assertThatThrownBy { runBlocking { useCase.execute() } }
                    .isInstanceOf(RuntimeException::class.java)
                    .hasMessage("Repository error")

                coVerify(exactly = 1) { tournamentRepository.getActiveTournamentCandidates() }
            }

        @Test
        fun `should call repository exactly once per execution`() =
            runTest {
                // Given
                val now = Instant.now()
                val tournaments = createTournamentList(2, now)

                coEvery { tournamentRepository.getActiveTournamentCandidates() } returns tournaments

                // When
                useCase.execute()
                useCase.execute(page = 1)
                useCase.execute(size = 10)

                // Then
                coVerify(exactly = 3) { tournamentRepository.getActiveTournamentCandidates() }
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
            countryCode = null,
            isOnline = false,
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

    private fun createEventList(
        numEvents: Int,
        now: Instant,
    ): List<Event> {
        return (1..numEvents).map { i ->
            createEvent(
                id = i.toLong(),
                name = "Event $i",
                numEntrants = i * 100,
                startAt = now.plus(i.toLong(), ChronoUnit.HOURS),
            )
        }
    }
}
