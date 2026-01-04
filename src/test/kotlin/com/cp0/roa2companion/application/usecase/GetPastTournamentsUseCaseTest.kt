package com.cp0.roa2companion.application.usecase

import com.cp0.roa2companion.domain.entity.Event
import com.cp0.roa2companion.domain.entity.Tournament
import com.cp0.roa2companion.domain.entity.TournamentState
import com.cp0.roa2companion.domain.repository.TournamentRepository
import com.neovisionaries.i18n.CountryCode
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
import java.net.URI
import java.time.Instant
import java.time.temporal.ChronoUnit

class GetPastTournamentsUseCaseTest {
    private lateinit var tournamentRepository: TournamentRepository
    private lateinit var useCase: GetPastTournamentsUseCase

    @BeforeEach
    fun setUp() {
        tournamentRepository = mockk()
        useCase = GetPastTournamentsUseCase(tournamentRepository)
    }

    @Nested
    @DisplayName("execute")
    inner class Execute {
        @Test
        fun `should return paginated tournaments with default parameters`() =
            runTest {
                // Given
                val now = Instant.now()
                val tournaments = createPastTournamentList(2, now)

                coEvery { tournamentRepository.getPastTournamentCandidates() } returns tournaments

                // When
                val result = useCase.execute()

                // Then
                assertThat(result.page).isEqualTo(1)
                assertThat(result.size).isEqualTo(20)
                assertThat(result.totalElements).isEqualTo(2)
                assertThat(result.content).hasSize(2)

                coVerify(exactly = 1) { tournamentRepository.getPastTournamentCandidates() }
            }

        @Test
        fun `should return paginated tournaments with custom page parameters`() =
            runTest {
                // Given
                val now = Instant.now()
                val tournaments = createPastTournamentList(5, now)

                coEvery { tournamentRepository.getPastTournamentCandidates() } returns tournaments

                // When
                val result = useCase.execute(page = 2, size = 3)

                // Then
                assertThat(result.page).isEqualTo(2)
                assertThat(result.size).isEqualTo(3)
                assertThat(result.totalElements).isEqualTo(5)
                assertThat(result.content).hasSize(2)
                assertThat(result.content[0].id).isEqualTo(4L)
                assertThat(result.content[1].id).isEqualTo(5L)

                coVerify(exactly = 1) { tournamentRepository.getPastTournamentCandidates() }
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
                            "Ongoing Tournament",
                            TournamentState.ONGOING,
                            now.minus(2, ChronoUnit.DAYS),
                            now.plus(1, ChronoUnit.DAYS),
                            150,
                        ),
                        createTournament(
                            2L,
                            "Tournament with no events",
                            TournamentState.COMPLETED,
                            now.minus(2, ChronoUnit.DAYS),
                            now.minus(1, ChronoUnit.DAYS),
                            100,
                            events = emptyList(),
                        ),
                    )

                coEvery { tournamentRepository.getPastTournamentCandidates() } returns
                    inactiveTournaments

                // When
                val result = useCase.execute()

                // Then
                assertThat(result.totalElements).isZero()
                assertThat(result.content).isEmpty()

                coVerify(exactly = 1) { tournamentRepository.getPastTournamentCandidates() }
            }

        @Test
        fun `should handle empty tournament list from repository`() =
            runTest {
                // Given
                coEvery { tournamentRepository.getPastTournamentCandidates() } returns emptyList()

                // When
                val result = useCase.execute()

                // Then
                assertThat(result.totalElements).isZero()
                assertThat(result.content).isEmpty()

                coVerify(exactly = 1) { tournamentRepository.getPastTournamentCandidates() }
            }

        @Test
        fun `should filter tournaments by business logic criteria`() =
            runTest {
                // Given
                val now = Instant.now()
                val allTournaments =
                    listOf(
                        // Should be included: COMPLETED, has events with entrants >= 0
                        createTournament(
                            1L,
                            "Past Tournament 1",
                            TournamentState.COMPLETED,
                            now.minus(10, ChronoUnit.DAYS),
                            now.minus(8, ChronoUnit.DAYS),
                            150,
                        ),
                        // Should be included: COMPLETED, has events with entrants >= 0
                        createTournament(
                            2L,
                            "Past Tournament 2",
                            TournamentState.COMPLETED,
                            now.minus(5, ChronoUnit.DAYS),
                            now.minus(3, ChronoUnit.DAYS),
                            200,
                        ),
                        // Should be excluded: ONGOING state
                        createTournament(
                            3L,
                            "Ongoing Tournament",
                            TournamentState.ONGOING,
                            now.minus(1, ChronoUnit.DAYS),
                            now.plus(1, ChronoUnit.DAYS),
                            250,
                        ),
                        // Should be excluded: UPCOMING state
                        createTournament(
                            4L,
                            "Upcoming Tournament",
                            TournamentState.UPCOMING,
                            now.plus(1, ChronoUnit.DAYS),
                            now.plus(2, ChronoUnit.DAYS),
                            180,
                        ),
                        // Should be included: COMPLETED with events >= 0 entrants
                        createTournament(
                            5L,
                            "Small Past Tournament",
                            TournamentState.COMPLETED,
                            now.minus(15, ChronoUnit.DAYS),
                            now.minus(14, ChronoUnit.DAYS),
                            110,
                            events =
                                listOf(
                                    createEvent(
                                        1L,
                                        "Event 1",
                                        10,
                                        now.minus(15, ChronoUnit.DAYS),
                                    ),
                                    createEvent(
                                        2L,
                                        "Event 2",
                                        15,
                                        now.minus(14, ChronoUnit.DAYS),
                                    ),
                                ),
                        ),
                        // Should be excluded: no events
                        createTournament(
                            6L,
                            "Past Tournament no events",
                            TournamentState.COMPLETED,
                            now.minus(20, ChronoUnit.DAYS),
                            now.minus(19, ChronoUnit.DAYS),
                            50,
                            events = emptyList(),
                        ),
                    )

                coEvery { tournamentRepository.getPastTournamentCandidates() } returns allTournaments

                // When
                val result = useCase.execute()

                // Then
                assertThat(result.totalElements).isEqualTo(3)
                assertThat(result.content).hasSize(3)

                val returnedIds = result.content.map { it.id }
                assertThat(returnedIds).containsExactlyInAnyOrder(1L, 2L, 5L)
                assertThat(returnedIds).doesNotContain(3L, 4L, 6L)

                coVerify(exactly = 1) { tournamentRepository.getPastTournamentCandidates() }
            }

        @Test
        fun `should sort tournaments by startAt in descending order`() =
            runTest {
                // Given
                val now = Instant.now()
                val tournaments =
                    listOf(
                        // Third most recent (started 30 days ago)
                        createTournament(
                            1L,
                            "Oldest Tournament",
                            TournamentState.COMPLETED,
                            now.minus(30, ChronoUnit.DAYS),
                            now.minus(29, ChronoUnit.DAYS),
                            150,
                        ),
                        // Most recent (started 5 days ago)
                        createTournament(
                            2L,
                            "Most Recent Tournament",
                            TournamentState.COMPLETED,
                            now.minus(5, ChronoUnit.DAYS),
                            now.minus(4, ChronoUnit.DAYS),
                            200,
                        ),
                        // Second most recent (started 15 days ago)
                        createTournament(
                            3L,
                            "Middle Tournament",
                            TournamentState.COMPLETED,
                            now.minus(15, ChronoUnit.DAYS),
                            now.minus(14, ChronoUnit.DAYS),
                            180,
                        ),
                    )

                coEvery { tournamentRepository.getPastTournamentCandidates() } returns tournaments

                // When
                val result = useCase.execute()

                // Then
                assertThat(result.content).hasSize(3)
                // Should be sorted by startAt descending (most recent first)
                assertThat(result.content[0].id).isEqualTo(2L) // Most recent
                assertThat(result.content[1].id).isEqualTo(3L) // Middle
                assertThat(result.content[2].id).isEqualTo(1L) // Oldest

                coVerify(exactly = 1) { tournamentRepository.getPastTournamentCandidates() }
            }
    }

    @Nested
    @DisplayName("parameter validation")
    inner class ParameterValidation {
        @Test
        fun `should throw exception when minEntrants is negative`() =
            runTest {
                // Then
                assertThatThrownBy { runBlocking { useCase.execute(minEntrants = -1) } }
                    .isInstanceOf(IllegalArgumentException::class.java)
                    .hasMessage("minEntrants must be greater than or equal to 0")
            }

        @Test
        fun `should accept zero as minEntrants`() =
            runTest {
                // Given
                val now = Instant.now()
                val tournaments = createPastTournamentList(2, now)
                coEvery { tournamentRepository.getPastTournamentCandidates() } returns tournaments

                // When
                val result = useCase.execute(minEntrants = 0)

                // Then
                assertThat(result.totalElements).isEqualTo(2)
                coVerify(exactly = 1) { tournamentRepository.getPastTournamentCandidates() }
            }

        @Test
        fun `should accept boundary values for size`() =
            runTest {
                // Given
                coEvery { tournamentRepository.getPastTournamentCandidates() } returns emptyList()

                // When & Then - should not throw
                useCase.execute(size = 1)
                useCase.execute(size = 100)

                coVerify(exactly = 2) { tournamentRepository.getPastTournamentCandidates() }
            }
    }

    @Nested
    @DisplayName("country code filtering")
    inner class CountryCodeFiltering {
        @Test
        fun `should filter tournaments by country code`() =
            runTest {
                // Given
                val now = Instant.now()
                val usTournament =
                    createTournament(
                        1L,
                        "US Tournament",
                        TournamentState.COMPLETED,
                        now.minus(5, ChronoUnit.DAYS),
                        now.minus(4, ChronoUnit.DAYS),
                        150,
                        countryCode = CountryCode.US,
                    )
                val frTournament =
                    createTournament(
                        2L,
                        "France Tournament",
                        TournamentState.COMPLETED,
                        now.minus(10, ChronoUnit.DAYS),
                        now.minus(9, ChronoUnit.DAYS),
                        150,
                        countryCode = CountryCode.FR,
                    )
                val jpTournament =
                    createTournament(
                        3L,
                        "Japan Tournament",
                        TournamentState.COMPLETED,
                        now.minus(15, ChronoUnit.DAYS),
                        now.minus(14, ChronoUnit.DAYS),
                        150,
                        countryCode = CountryCode.JP,
                    )

                coEvery { tournamentRepository.getPastTournamentCandidates() } returns
                    listOf(usTournament, frTournament, jpTournament)

                // When
                val result = useCase.execute(countryCode = CountryCode.US)

                // Then
                assertThat(result.totalElements).isEqualTo(1)
                assertThat(result.content).hasSize(1)
                assertThat(result.content[0].id).isEqualTo(1L)
                assertThat(result.content[0].countryCode).isEqualTo(CountryCode.US)

                coVerify(exactly = 1) { tournamentRepository.getPastTournamentCandidates() }
            }

        @Test
        fun `should return all tournaments when no country code is specified`() =
            runTest {
                // Given
                val now = Instant.now()
                val usTournament =
                    createTournament(
                        1L,
                        "US Tournament",
                        TournamentState.COMPLETED,
                        now.minus(5, ChronoUnit.DAYS),
                        now.minus(4, ChronoUnit.DAYS),
                        150,
                        countryCode = CountryCode.US,
                    )
                val frTournament =
                    createTournament(
                        2L,
                        "France Tournament",
                        TournamentState.COMPLETED,
                        now.minus(10, ChronoUnit.DAYS),
                        now.minus(9, ChronoUnit.DAYS),
                        150,
                        countryCode = CountryCode.FR,
                    )

                coEvery { tournamentRepository.getPastTournamentCandidates() } returns
                    listOf(usTournament, frTournament)

                // When
                val result = useCase.execute()

                // Then
                assertThat(result.totalElements).isEqualTo(2)
                assertThat(result.content).hasSize(2)

                coVerify(exactly = 1) { tournamentRepository.getPastTournamentCandidates() }
            }

        @Test
        fun `should return empty result when no tournaments match country code`() =
            runTest {
                // Given
                val now = Instant.now()
                val usTournament =
                    createTournament(
                        1L,
                        "US Tournament",
                        TournamentState.COMPLETED,
                        now.minus(5, ChronoUnit.DAYS),
                        now.minus(4, ChronoUnit.DAYS),
                        150,
                        countryCode = CountryCode.US,
                    )

                coEvery { tournamentRepository.getPastTournamentCandidates() } returns
                    listOf(usTournament)

                // When
                val result = useCase.execute(countryCode = CountryCode.FR)

                // Then
                assertThat(result.totalElements).isZero()
                assertThat(result.content).isEmpty()

                coVerify(exactly = 1) { tournamentRepository.getPastTournamentCandidates() }
            }

        @Test
        fun `should handle tournaments with null country code when filtering`() =
            runTest {
                // Given
                val now = Instant.now()
                val nullCountryTournament =
                    createTournament(
                        1L,
                        "Online Tournament",
                        TournamentState.COMPLETED,
                        now.minus(5, ChronoUnit.DAYS),
                        now.minus(4, ChronoUnit.DAYS),
                        150,
                        countryCode = null,
                    )
                val usTournament =
                    createTournament(
                        2L,
                        "US Tournament",
                        TournamentState.COMPLETED,
                        now.minus(10, ChronoUnit.DAYS),
                        now.minus(9, ChronoUnit.DAYS),
                        150,
                        countryCode = CountryCode.US,
                    )

                coEvery { tournamentRepository.getPastTournamentCandidates() } returns
                    listOf(nullCountryTournament, usTournament)

                // When
                val result = useCase.execute(countryCode = CountryCode.US)

                // Then
                assertThat(result.totalElements).isEqualTo(1)
                assertThat(result.content).hasSize(1)
                assertThat(result.content[0].id).isEqualTo(2L)

                coVerify(exactly = 1) { tournamentRepository.getPastTournamentCandidates() }
            }
    }

    @Nested
    @DisplayName("minEntrants filtering")
    inner class MinEntrantsFiltering {
        @Test
        fun `should filter tournaments by custom minEntrants`() =
            runTest {
                // Given
                val now = Instant.now()
                val bigEvent =
                    createTournament(
                        1L,
                        "Big Tournament",
                        TournamentState.COMPLETED,
                        now.minus(5, ChronoUnit.DAYS),
                        now.minus(4, ChronoUnit.DAYS),
                        150,
                        events =
                            listOf(
                                createEvent(1L, "Event 1", 50, now.minus(5, ChronoUnit.DAYS)),
                            ),
                    )
                val smallEvent =
                    createTournament(
                        2L,
                        "Small Tournament",
                        TournamentState.COMPLETED,
                        now.minus(10, ChronoUnit.DAYS),
                        now.minus(9, ChronoUnit.DAYS),
                        100,
                        events =
                            listOf(
                                createEvent(2L, "Event 2", 10, now.minus(10, ChronoUnit.DAYS)),
                            ),
                    )

                coEvery { tournamentRepository.getPastTournamentCandidates() } returns
                    listOf(bigEvent, smallEvent)

                // When
                val result = useCase.execute(minEntrants = 30)

                // Then
                assertThat(result.totalElements).isEqualTo(1)
                assertThat(result.content).hasSize(1)
                assertThat(result.content[0].id).isEqualTo(1L)

                coVerify(exactly = 1) { tournamentRepository.getPastTournamentCandidates() }
            }

        @Test
        fun `should use default minEntrants of 0 when not specified`() =
            runTest {
                // Given
                val now = Instant.now()
                val tournament =
                    createTournament(
                        1L,
                        "Tournament",
                        TournamentState.COMPLETED,
                        now.minus(5, ChronoUnit.DAYS),
                        now.minus(4, ChronoUnit.DAYS),
                        100,
                        events =
                            listOf(
                                // 0 entrants should be included with default
                                createEvent(1L, "Event 1", 0, now.minus(5, ChronoUnit.DAYS)),
                            ),
                    )

                coEvery { tournamentRepository.getPastTournamentCandidates() } returns
                    listOf(tournament)

                // When
                val result = useCase.execute()

                // Then
                assertThat(result.totalElements).isEqualTo(1)
                assertThat(result.content).hasSize(1)

                coVerify(exactly = 1) { tournamentRepository.getPastTournamentCandidates() }
            }

        @Test
        fun `should include tournaments when at least one event meets minEntrants`() =
            runTest {
                // Given
                val now = Instant.now()
                val tournament =
                    createTournament(
                        1L,
                        "Mixed Tournament",
                        TournamentState.COMPLETED,
                        now.minus(5, ChronoUnit.DAYS),
                        now.minus(4, ChronoUnit.DAYS),
                        100,
                        events =
                            listOf(
                                createEvent(1L, "Small Event", 5, now.minus(5, ChronoUnit.DAYS)),
                                createEvent(2L, "Big Event", 50, now.minus(5, ChronoUnit.DAYS)),
                                createEvent(3L, "Medium Event", 15, now.minus(4, ChronoUnit.DAYS)),
                            ),
                    )

                coEvery { tournamentRepository.getPastTournamentCandidates() } returns
                    listOf(tournament)

                // When
                val result = useCase.execute(minEntrants = 20)

                // Then
                assertThat(result.totalElements).isEqualTo(1)
                assertThat(result.content).hasSize(1)
                assertThat(result.content[0].id).isEqualTo(1L)

                coVerify(exactly = 1) { tournamentRepository.getPastTournamentCandidates() }
            }

        @Test
        fun `should allow minEntrants of zero to include all tournaments`() =
            runTest {
                // Given
                val now = Instant.now()
                val tournament =
                    createTournament(
                        1L,
                        "Tournament",
                        TournamentState.COMPLETED,
                        now.minus(5, ChronoUnit.DAYS),
                        now.minus(4, ChronoUnit.DAYS),
                        100,
                        events =
                            listOf(
                                createEvent(1L, "Event 1", 0, now.minus(5, ChronoUnit.DAYS)),
                            ),
                    )

                coEvery { tournamentRepository.getPastTournamentCandidates() } returns
                    listOf(tournament)

                // When
                val result = useCase.execute(minEntrants = 0)

                // Then
                assertThat(result.totalElements).isEqualTo(1)
                assertThat(result.content).hasSize(1)

                coVerify(exactly = 1) { tournamentRepository.getPastTournamentCandidates() }
            }
    }

    @Nested
    @DisplayName("excludeOnline filtering")
    inner class ExcludeOnlineFiltering {
        @Test
        fun `should exclude online tournaments when excludeOnline is true`() =
            runTest {
                // Given
                val now = Instant.now()
                val onlineTournament =
                    createTournament(
                        1L,
                        "Online Tournament",
                        TournamentState.COMPLETED,
                        now.minus(5, ChronoUnit.DAYS),
                        now.minus(4, ChronoUnit.DAYS),
                        150,
                        isOnline = true,
                    )
                val offlineTournament =
                    createTournament(
                        2L,
                        "Offline Tournament",
                        TournamentState.COMPLETED,
                        now.minus(10, ChronoUnit.DAYS),
                        now.minus(9, ChronoUnit.DAYS),
                        150,
                        isOnline = false,
                    )

                coEvery { tournamentRepository.getPastTournamentCandidates() } returns
                    listOf(onlineTournament, offlineTournament)

                // When
                val result = useCase.execute(excludeOnline = true)

                // Then
                assertThat(result.totalElements).isEqualTo(1)
                assertThat(result.content).hasSize(1)
                assertThat(result.content[0].id).isEqualTo(2L)
                assertThat(result.content[0].isOnline).isFalse()

                coVerify(exactly = 1) { tournamentRepository.getPastTournamentCandidates() }
            }

        @Test
        fun `should include all tournaments when excludeOnline is false`() =
            runTest {
                // Given
                val now = Instant.now()
                val onlineTournament =
                    createTournament(
                        1L,
                        "Online Tournament",
                        TournamentState.COMPLETED,
                        now.minus(5, ChronoUnit.DAYS),
                        now.minus(4, ChronoUnit.DAYS),
                        150,
                        isOnline = true,
                    )
                val offlineTournament =
                    createTournament(
                        2L,
                        "Offline Tournament",
                        TournamentState.COMPLETED,
                        now.minus(10, ChronoUnit.DAYS),
                        now.minus(9, ChronoUnit.DAYS),
                        150,
                        isOnline = false,
                    )

                coEvery { tournamentRepository.getPastTournamentCandidates() } returns
                    listOf(onlineTournament, offlineTournament)

                // When
                val result = useCase.execute(excludeOnline = false)

                // Then
                assertThat(result.totalElements).isEqualTo(2)
                assertThat(result.content).hasSize(2)

                coVerify(exactly = 1) { tournamentRepository.getPastTournamentCandidates() }
            }

        @Test
        fun `should return empty result when all tournaments are online and excludeOnline is true`() =
            runTest {
                // Given
                val now = Instant.now()
                val onlineTournament1 =
                    createTournament(
                        1L,
                        "Online Tournament 1",
                        TournamentState.COMPLETED,
                        now.minus(5, ChronoUnit.DAYS),
                        now.minus(4, ChronoUnit.DAYS),
                        150,
                        isOnline = true,
                    )
                val onlineTournament2 =
                    createTournament(
                        2L,
                        "Online Tournament 2",
                        TournamentState.COMPLETED,
                        now.minus(10, ChronoUnit.DAYS),
                        now.minus(9, ChronoUnit.DAYS),
                        150,
                        isOnline = true,
                    )

                coEvery { tournamentRepository.getPastTournamentCandidates() } returns
                    listOf(onlineTournament1, onlineTournament2)

                // When
                val result = useCase.execute(excludeOnline = true)

                // Then
                assertThat(result.totalElements).isZero()
                assertThat(result.content).isEmpty()

                coVerify(exactly = 1) { tournamentRepository.getPastTournamentCandidates() }
            }
    }

    @Nested
    @DisplayName("combined filtering")
    inner class CombinedFiltering {
        @Test
        fun `should apply all filters together`() =
            runTest {
                // Given
                val now = Instant.now()
                val tournaments =
                    listOf(
                        // Should match: US, offline, 50 entrants, COMPLETED
                        createTournament(
                            1L,
                            "US Offline Big",
                            TournamentState.COMPLETED,
                            now.minus(5, ChronoUnit.DAYS),
                            now.minus(4, ChronoUnit.DAYS),
                            150,
                            countryCode = CountryCode.US,
                            isOnline = false,
                            events = listOf(createEvent(1L, "Event", 50, now.minus(5, ChronoUnit.DAYS))),
                        ),
                        // Should not match: FR (wrong country)
                        createTournament(
                            2L,
                            "FR Offline Big",
                            TournamentState.COMPLETED,
                            now.minus(10, ChronoUnit.DAYS),
                            now.minus(9, ChronoUnit.DAYS),
                            150,
                            countryCode = CountryCode.FR,
                            isOnline = false,
                            events = listOf(createEvent(2L, "Event", 50, now.minus(10, ChronoUnit.DAYS))),
                        ),
                        // Should not match: online
                        createTournament(
                            3L,
                            "US Online Big",
                            TournamentState.COMPLETED,
                            now.minus(15, ChronoUnit.DAYS),
                            now.minus(14, ChronoUnit.DAYS),
                            150,
                            countryCode = CountryCode.US,
                            isOnline = true,
                            events = listOf(createEvent(3L, "Event", 50, now.minus(15, ChronoUnit.DAYS))),
                        ),
                        // Should not match: too few entrants
                        createTournament(
                            4L,
                            "US Offline Small",
                            TournamentState.COMPLETED,
                            now.minus(20, ChronoUnit.DAYS),
                            now.minus(19, ChronoUnit.DAYS),
                            150,
                            countryCode = CountryCode.US,
                            isOnline = false,
                            events = listOf(createEvent(4L, "Event", 10, now.minus(20, ChronoUnit.DAYS))),
                        ),
                        // Should match: US, offline, 30 entrants, COMPLETED
                        createTournament(
                            5L,
                            "US Offline Medium",
                            TournamentState.COMPLETED,
                            now.minus(25, ChronoUnit.DAYS),
                            now.minus(24, ChronoUnit.DAYS),
                            150,
                            countryCode = CountryCode.US,
                            isOnline = false,
                            events = listOf(createEvent(5L, "Event", 30, now.minus(25, ChronoUnit.DAYS))),
                        ),
                    )

                coEvery { tournamentRepository.getPastTournamentCandidates() } returns tournaments

                // When
                val result =
                    useCase.execute(
                        countryCode = CountryCode.US,
                        minEntrants = 20,
                        excludeOnline = true,
                    )

                // Then
                assertThat(result.totalElements).isEqualTo(2)
                assertThat(result.content).hasSize(2)
                // Should be sorted by startAt descending (most recent first)
                assertThat(result.content.map { it.id }).containsExactly(1L, 5L)

                coVerify(exactly = 1) { tournamentRepository.getPastTournamentCandidates() }
            }

        @Test
        fun `should paginate after applying all filters`() =
            runTest {
                // Given
                val now = Instant.now()
                val tournaments =
                    (1..10).map { i ->
                        createTournament(
                            i.toLong(),
                            "US Tournament $i",
                            TournamentState.COMPLETED,
                            now.minus(i.toLong() * 5, ChronoUnit.DAYS),
                            now.minus(i.toLong() * 5 - 1, ChronoUnit.DAYS),
                            150,
                            countryCode = CountryCode.US,
                            isOnline = false,
                            events =
                                listOf(
                                    createEvent(i.toLong(), "Event", 50, now.minus(i.toLong() * 5, ChronoUnit.DAYS)),
                                ),
                        )
                    }

                coEvery { tournamentRepository.getPastTournamentCandidates() } returns tournaments

                // When
                val result =
                    useCase.execute(
                        page = 2,
                        size = 3,
                        countryCode = CountryCode.US,
                        excludeOnline = true,
                    )

                // Then
                assertThat(result.page).isEqualTo(2)
                assertThat(result.size).isEqualTo(3)
                assertThat(result.totalElements).isEqualTo(10)
                assertThat(result.content).hasSize(3)
                // Sorted descending (most recent first), page 2 should have items 4-6
                assertThat(result.content.map { it.id }).containsExactly(4L, 5L, 6L)

                coVerify(exactly = 1) { tournamentRepository.getPastTournamentCandidates() }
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
                            startAt = now.minus(5, ChronoUnit.DAYS),
                        ),
                        Event(
                            id = 2L,
                            name = "Doubles Event",
                            numEntrants = 32,
                            startAt = now.minus(4, ChronoUnit.DAYS),
                        ),
                    )

                val tournament =
                    Tournament(
                        id = 1L,
                        name = "Tournament with Events",
                        url = URI("https://www.start.gg/tournament-with-events").toURL(),
                        imageUrl = null,
                        countryCode = null,
                        isOnline = false,
                        numAttendees = 150,
                        state = TournamentState.COMPLETED,
                        startAt = now.minus(5, ChronoUnit.DAYS),
                        endAt = now.minus(4, ChronoUnit.DAYS),
                        events = events,
                    )

                coEvery { tournamentRepository.getPastTournamentCandidates() } returns
                    listOf(tournament)

                // When
                val result = useCase.execute()

                // Then
                assertThat(result.totalElements).isEqualTo(1)
                assertThat(result.content[0].id).isEqualTo(1L)
                assertThat(result.content[0].events).hasSize(2)
                assertThat(result.content[0].events[0].name).isEqualTo("Singles Event")
                assertThat(result.content[0].events[1].name).isEqualTo("Doubles Event")

                coVerify(exactly = 1) { tournamentRepository.getPastTournamentCandidates() }
            }
    }

    @Nested
    @DisplayName("repository integration")
    inner class RepositoryIntegration {
        @Test
        fun `should handle repository exceptions gracefully`() =
            runTest {
                // Given
                coEvery { tournamentRepository.getPastTournamentCandidates() } throws
                    RuntimeException("Repository error")

                // Then
                assertThatThrownBy { runBlocking { useCase.execute() } }
                    .isInstanceOf(RuntimeException::class.java)
                    .hasMessage("Repository error")

                coVerify(exactly = 1) { tournamentRepository.getPastTournamentCandidates() }
            }

        @Test
        fun `should call repository exactly once per execution`() =
            runTest {
                // Given
                val now = Instant.now()
                val tournaments = createPastTournamentList(2, now)

                coEvery { tournamentRepository.getPastTournamentCandidates() } returns tournaments

                // When
                useCase.execute()
                useCase.execute(page = 1)
                useCase.execute(size = 10)

                // Then
                coVerify(exactly = 3) { tournamentRepository.getPastTournamentCandidates() }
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
        countryCode: CountryCode? = null,
        isOnline: Boolean = false,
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

    private fun createPastTournamentList(
        numTournaments: Int,
        now: Instant,
    ): List<Tournament> {
        return (1..numTournaments).map { i ->
            createTournament(
                id = i.toLong(),
                name = "Past Tournament $i",
                state = TournamentState.COMPLETED,
                startAt = now.minus(i.toLong() * 5, ChronoUnit.DAYS),
                endAt = now.minus(i.toLong() * 5 - 1, ChronoUnit.DAYS),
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
