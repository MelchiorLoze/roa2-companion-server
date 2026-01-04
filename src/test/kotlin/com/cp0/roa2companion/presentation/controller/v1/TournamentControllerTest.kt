package com.cp0.roa2companion.presentation.controller.v1

import com.cp0.roa2companion.application.usecase.GetActiveTournamentsUseCase
import com.cp0.roa2companion.application.usecase.GetPastTournamentsUseCase
import com.cp0.roa2companion.domain.entity.Tournament
import com.cp0.roa2companion.domain.entity.TournamentState
import com.cp0.roa2companion.domain.model.PaginatedResult
import com.neovisionaries.i18n.CountryCode
import com.ninjasquad.springmockk.MockkBean
import io.mockk.*
import org.junit.jupiter.api.DisplayName
import org.junit.jupiter.api.Nested
import org.junit.jupiter.api.Test
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest
import org.springframework.http.MediaType
import org.springframework.test.web.servlet.MockMvc
import org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get
import org.springframework.test.web.servlet.result.MockMvcResultMatchers.content
import org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath
import org.springframework.test.web.servlet.result.MockMvcResultMatchers.status
import java.net.URI
import java.time.Instant
import java.time.temporal.ChronoUnit

@WebMvcTest(TournamentController::class)
class TournamentControllerTest {
    @Autowired private lateinit var mockMvc: MockMvc

    @MockkBean private lateinit var getActiveTournamentsUseCase: GetActiveTournamentsUseCase

    @MockkBean private lateinit var getPastTournamentsUseCase: GetPastTournamentsUseCase

    @Nested
    @DisplayName("basic pagination")
    inner class BasicPagination {
        @Test
        fun `should return paginated tournaments with default parameters`() {
            // Given
            val today = Instant.now()
            val tomorrow = today.plus(1, ChronoUnit.DAYS)

            val tournament1 =
                Tournament(
                    1,
                    "Tournament 1",
                    URI("https://www.start.gg/tournament-1").toURL(),
                    null,
                    CountryCode.US,
                    false,
                    150,
                    TournamentState.ONGOING,
                    today,
                    tomorrow,
                    emptyList(),
                )
            val tournament2 =
                Tournament(
                    2,
                    "Tournament 2",
                    URI("https://www.start.gg/tournament-2").toURL(),
                    null,
                    CountryCode.FR,
                    true,
                    200,
                    TournamentState.ONGOING,
                    today,
                    tomorrow,
                    emptyList(),
                )

            val expectedResult =
                PaginatedResult(
                    content = listOf(tournament1, tournament2),
                    page = 1,
                    size = 20,
                    totalElements = 2,
                )

            coEvery {
                getActiveTournamentsUseCase.execute(
                    page = 1,
                    size = 20,
                    countryCode = null,
                    minEntrants = 0,
                    excludeOnline = false,
                )
            } returns expectedResult

            // When & Then
            mockMvc.perform(get("/v1/tournaments/active"))
                .andExpect(status().isOk)
                .andExpect(content().contentType(MediaType.APPLICATION_JSON))
                .andExpect(jsonPath("$.content.length()").value(2))
                .andExpect(jsonPath("$.content[0].id").value("1"))
                .andExpect(jsonPath("$.content[0].name").value("Tournament 1"))
                .andExpect(jsonPath("$.page").value(1))
                .andExpect(jsonPath("$.size").value(20))
                .andExpect(jsonPath("$.totalElements").value(2))

            coVerify {
                getActiveTournamentsUseCase.execute(
                    page = 1,
                    size = 20,
                    countryCode = null,
                    minEntrants = 0,
                    excludeOnline = false,
                )
            }
        }

        @Test
        fun `should return empty paginated response when no tournaments found`() {
            // Given
            val expectedResult =
                PaginatedResult(
                    content = emptyList<Tournament>(),
                    page = 1,
                    size = 20,
                    totalElements = 0,
                )

            coEvery {
                getActiveTournamentsUseCase.execute(
                    page = 1,
                    size = 20,
                    countryCode = null,
                    minEntrants = 0,
                    excludeOnline = false,
                )
            } returns expectedResult

            // When & Then
            mockMvc.perform(get("/v1/tournaments/active"))
                .andExpect(status().isOk)
                .andExpect(content().contentType(MediaType.APPLICATION_JSON))
                .andExpect(jsonPath("$.content.length()").value(0))
                .andExpect(jsonPath("$.page").value(1))
                .andExpect(jsonPath("$.size").value(20))
                .andExpect(jsonPath("$.totalElements").value(0))

            coVerify {
                getActiveTournamentsUseCase.execute(
                    page = 1,
                    size = 20,
                    countryCode = null,
                    minEntrants = 0,
                    excludeOnline = false,
                )
            }
        }

        @Test
        fun `should handle custom page and size parameters`() {
            // Given
            val today = Instant.now()
            val tomorrow = today.plus(1, ChronoUnit.DAYS)

            val tournament1 =
                Tournament(
                    1,
                    "Tournament 1",
                    URI("https://www.start.gg/tournament-1").toURL(),
                    null,
                    CountryCode.US,
                    false,
                    150,
                    TournamentState.ONGOING,
                    today,
                    tomorrow,
                    emptyList(),
                )

            val expectedResult =
                PaginatedResult(
                    content = listOf(tournament1),
                    page = 2,
                    size = 5,
                    totalElements = 10,
                )

            coEvery {
                getActiveTournamentsUseCase.execute(
                    page = 2,
                    size = 5,
                    countryCode = null,
                    minEntrants = 0,
                    excludeOnline = false,
                )
            } returns expectedResult

            // When & Then
            mockMvc.perform(get("/v1/tournaments/active?page=2&size=5"))
                .andExpect(status().isOk)
                .andExpect(content().contentType(MediaType.APPLICATION_JSON))
                .andExpect(jsonPath("$.content.length()").value(1))
                .andExpect(jsonPath("$.page").value(2))
                .andExpect(jsonPath("$.size").value(5))
                .andExpect(jsonPath("$.totalElements").value(10))

            coVerify {
                getActiveTournamentsUseCase.execute(
                    page = 2,
                    size = 5,
                    countryCode = null,
                    minEntrants = 0,
                    excludeOnline = false,
                )
            }
        }
    }

    @Nested
    @DisplayName("country code filtering")
    inner class CountryCodeFiltering {
        @Test
        fun `should filter by country code`() {
            // Given
            val today = Instant.now()
            val tomorrow = today.plus(1, ChronoUnit.DAYS)

            val usTournament =
                Tournament(
                    1,
                    "US Tournament",
                    URI("https://www.start.gg/us-tournament").toURL(),
                    null,
                    CountryCode.US,
                    false,
                    150,
                    TournamentState.ONGOING,
                    today,
                    tomorrow,
                    emptyList(),
                )

            val expectedResult =
                PaginatedResult(
                    content = listOf(usTournament),
                    page = 1,
                    size = 20,
                    totalElements = 1,
                )

            coEvery {
                getActiveTournamentsUseCase.execute(
                    page = 1,
                    size = 20,
                    countryCode = CountryCode.US,
                    minEntrants = 0,
                    excludeOnline = false,
                )
            } returns expectedResult

            // When & Then
            mockMvc.perform(get("/v1/tournaments/active?countryCode=US"))
                .andExpect(status().isOk)
                .andExpect(content().contentType(MediaType.APPLICATION_JSON))
                .andExpect(jsonPath("$.content.length()").value(1))
                .andExpect(jsonPath("$.content[0].countryCode").value("US"))
                .andExpect(jsonPath("$.totalElements").value(1))

            coVerify {
                getActiveTournamentsUseCase.execute(
                    page = 1,
                    size = 20,
                    countryCode = CountryCode.US,
                    minEntrants = 0,
                    excludeOnline = false,
                )
            }
        }
    }

    @Nested
    @DisplayName("minEntrants filtering")
    inner class MinEntrantsFiltering {
        @Test
        fun `should filter by minimum entrants`() {
            // Given
            val today = Instant.now()
            val tomorrow = today.plus(1, ChronoUnit.DAYS)

            val bigTournament =
                Tournament(
                    1,
                    "Big Tournament",
                    URI("https://www.start.gg/big-tournament").toURL(),
                    null,
                    CountryCode.US,
                    false,
                    150,
                    TournamentState.ONGOING,
                    today,
                    tomorrow,
                    emptyList(),
                )

            val expectedResult =
                PaginatedResult(
                    content = listOf(bigTournament),
                    page = 1,
                    size = 20,
                    totalElements = 1,
                )

            coEvery {
                getActiveTournamentsUseCase.execute(
                    page = 1,
                    size = 20,
                    countryCode = null,
                    minEntrants = 50,
                    excludeOnline = false,
                )
            } returns expectedResult

            // When & Then
            mockMvc.perform(get("/v1/tournaments/active?minEntrants=50"))
                .andExpect(status().isOk)
                .andExpect(content().contentType(MediaType.APPLICATION_JSON))
                .andExpect(jsonPath("$.content.length()").value(1))
                .andExpect(jsonPath("$.totalElements").value(1))

            coVerify {
                getActiveTournamentsUseCase.execute(
                    page = 1,
                    size = 20,
                    countryCode = null,
                    minEntrants = 50,
                    excludeOnline = false,
                )
            }
        }
    }

    @Nested
    @DisplayName("excludeOnline filtering")
    inner class ExcludeOnlineFiltering {
        @Test
        fun `should exclude online tournaments when excludeOnline is true`() {
            // Given
            val today = Instant.now()
            val tomorrow = today.plus(1, ChronoUnit.DAYS)

            val offlineTournament =
                Tournament(
                    1,
                    "Offline Tournament",
                    URI("https://www.start.gg/offline-tournament").toURL(),
                    null,
                    CountryCode.US,
                    false,
                    150,
                    TournamentState.ONGOING,
                    today,
                    tomorrow,
                    emptyList(),
                )

            val expectedResult =
                PaginatedResult(
                    content = listOf(offlineTournament),
                    page = 1,
                    size = 20,
                    totalElements = 1,
                )

            coEvery {
                getActiveTournamentsUseCase.execute(
                    page = 1,
                    size = 20,
                    countryCode = null,
                    minEntrants = 0,
                    excludeOnline = true,
                )
            } returns expectedResult

            // When & Then
            mockMvc.perform(get("/v1/tournaments/active?excludeOnline=true"))
                .andExpect(status().isOk)
                .andExpect(content().contentType(MediaType.APPLICATION_JSON))
                .andExpect(jsonPath("$.content.length()").value(1))
                .andExpect(jsonPath("$.content[0].isOnline").value(false))
                .andExpect(jsonPath("$.totalElements").value(1))

            coVerify {
                getActiveTournamentsUseCase.execute(
                    page = 1,
                    size = 20,
                    countryCode = null,
                    minEntrants = 0,
                    excludeOnline = true,
                )
            }
        }
    }

    @Nested
    @DisplayName("combined filtering")
    inner class CombinedFiltering {
        @Test
        fun `should handle multiple filters together`() {
            // Given
            val today = Instant.now()
            val tomorrow = today.plus(1, ChronoUnit.DAYS)

            val tournament =
                Tournament(
                    1,
                    "Filtered Tournament",
                    URI("https://www.start.gg/filtered-tournament").toURL(),
                    null,
                    CountryCode.FR,
                    false,
                    150,
                    TournamentState.ONGOING,
                    today,
                    tomorrow,
                    emptyList(),
                )

            val expectedResult =
                PaginatedResult(
                    content = listOf(tournament),
                    page = 1,
                    size = 20,
                    totalElements = 1,
                )

            coEvery {
                getActiveTournamentsUseCase.execute(
                    page = 1,
                    size = 20,
                    countryCode = CountryCode.FR,
                    minEntrants = 30,
                    excludeOnline = true,
                )
            } returns expectedResult

            // When & Then
            mockMvc.perform(
                get("/v1/tournaments/active?countryCode=FR&minEntrants=30&excludeOnline=true"),
            ).andExpect(status().isOk)
                .andExpect(content().contentType(MediaType.APPLICATION_JSON))
                .andExpect(jsonPath("$.content.length()").value(1))
                .andExpect(jsonPath("$.content[0].countryCode").value("FR"))
                .andExpect(jsonPath("$.content[0].isOnline").value(false))
                .andExpect(jsonPath("$.totalElements").value(1))

            coVerify {
                getActiveTournamentsUseCase.execute(
                    page = 1,
                    size = 20,
                    countryCode = CountryCode.FR,
                    minEntrants = 30,
                    excludeOnline = true,
                )
            }
        }

        @Test
        fun `should combine filters with custom pagination`() {
            // Given
            val today = Instant.now()
            val tomorrow = today.plus(1, ChronoUnit.DAYS)

            val tournament =
                Tournament(
                    1,
                    "Tournament",
                    URI("https://www.start.gg/tournament").toURL(),
                    null,
                    CountryCode.JP,
                    false,
                    150,
                    TournamentState.ONGOING,
                    today,
                    tomorrow,
                    emptyList(),
                )

            val expectedResult =
                PaginatedResult(
                    content = listOf(tournament),
                    page = 2,
                    size = 10,
                    totalElements = 15,
                )

            coEvery {
                getActiveTournamentsUseCase.execute(
                    page = 2,
                    size = 10,
                    countryCode = CountryCode.JP,
                    minEntrants = 25,
                    excludeOnline = false,
                )
            } returns expectedResult

            // When & Then
            mockMvc.perform(
                get("/v1/tournaments/active?page=2&size=10&countryCode=JP&minEntrants=25"),
            ).andExpect(status().isOk)
                .andExpect(content().contentType(MediaType.APPLICATION_JSON))
                .andExpect(jsonPath("$.page").value(2))
                .andExpect(jsonPath("$.size").value(10))
                .andExpect(jsonPath("$.totalElements").value(15))

            coVerify {
                getActiveTournamentsUseCase.execute(
                    page = 2,
                    size = 10,
                    countryCode = CountryCode.JP,
                    minEntrants = 25,
                    excludeOnline = false,
                )
            }
        }
    }

    @Nested
    @DisplayName("parameter validation")
    inner class ParameterValidation {
        @Test
        fun `should reject negative minEntrants`() {
            // When & Then
            mockMvc.perform(get("/v1/tournaments/active?minEntrants=-1"))
                .andExpect(status().isBadRequest)
        }

        @Test
        fun `should accept zero minEntrants`() {
            // Given
            val expectedResult =
                PaginatedResult<Tournament>(
                    content = emptyList(),
                    page = 1,
                    size = 20,
                    totalElements = 0,
                )

            coEvery {
                getActiveTournamentsUseCase.execute(
                    page = 1,
                    size = 20,
                    countryCode = null,
                    minEntrants = 0,
                    excludeOnline = false,
                )
            } returns expectedResult

            // When & Then
            mockMvc.perform(get("/v1/tournaments/active?minEntrants=0"))
                .andExpect(status().isOk)

            coVerify {
                getActiveTournamentsUseCase.execute(
                    page = 1,
                    size = 20,
                    countryCode = null,
                    minEntrants = 0,
                    excludeOnline = false,
                )
            }
        }

        @Test
        fun `should reject page less than 1`() {
            // When & Then
            mockMvc.perform(get("/v1/tournaments/active?page=0"))
                .andExpect(status().isBadRequest)
        }

        @Test
        fun `should accept page equal to 1`() {
            // Given
            val expectedResult =
                PaginatedResult<Tournament>(
                    content = emptyList(),
                    page = 1,
                    size = 20,
                    totalElements = 0,
                )

            coEvery {
                getActiveTournamentsUseCase.execute(
                    page = 1,
                    size = 20,
                    countryCode = null,
                    minEntrants = 0,
                    excludeOnline = false,
                )
            } returns expectedResult

            // When & Then
            mockMvc.perform(get("/v1/tournaments/active?page=1"))
                .andExpect(status().isOk)

            coVerify {
                getActiveTournamentsUseCase.execute(
                    page = 1,
                    size = 20,
                    countryCode = null,
                    minEntrants = 0,
                    excludeOnline = false,
                )
            }
        }

        @Test
        fun `should reject size less than 1`() {
            // When & Then
            mockMvc.perform(get("/v1/tournaments/active?size=0"))
                .andExpect(status().isBadRequest)
        }

        @Test
        fun `should reject size greater than 100`() {
            // When & Then
            mockMvc.perform(get("/v1/tournaments/active?size=101"))
                .andExpect(status().isBadRequest)
        }

        @Test
        fun `should accept size equal to 1`() {
            // Given
            val expectedResult =
                PaginatedResult<Tournament>(
                    content = emptyList(),
                    page = 1,
                    size = 1,
                    totalElements = 0,
                )

            coEvery {
                getActiveTournamentsUseCase.execute(
                    page = 1,
                    size = 1,
                    countryCode = null,
                    minEntrants = 0,
                    excludeOnline = false,
                )
            } returns expectedResult

            // When & Then
            mockMvc.perform(get("/v1/tournaments/active?size=1"))
                .andExpect(status().isOk)

            coVerify {
                getActiveTournamentsUseCase.execute(
                    page = 1,
                    size = 1,
                    countryCode = null,
                    minEntrants = 0,
                    excludeOnline = false,
                )
            }
        }

        @Test
        fun `should accept size equal to 100`() {
            // Given
            val expectedResult =
                PaginatedResult<Tournament>(
                    content = emptyList(),
                    page = 1,
                    size = 100,
                    totalElements = 0,
                )

            coEvery {
                getActiveTournamentsUseCase.execute(
                    page = 1,
                    size = 100,
                    countryCode = null,
                    minEntrants = 0,
                    excludeOnline = false,
                )
            } returns expectedResult

            // When & Then
            mockMvc.perform(get("/v1/tournaments/active?size=100"))
                .andExpect(status().isOk)

            coVerify {
                getActiveTournamentsUseCase.execute(
                    page = 1,
                    size = 100,
                    countryCode = null,
                    minEntrants = 0,
                    excludeOnline = false,
                )
            }
        }
    }

    @Nested
    @DisplayName("GET /v1/tournaments/past")
    inner class GetPastTournaments {
        @Nested
        @DisplayName("basic pagination")
        inner class BasicPagination {
            @Test
            fun `should return paginated past tournaments with default parameters`() {
                // Given
                val yesterday = Instant.now().minus(1, ChronoUnit.DAYS)
                val twoDaysAgo = yesterday.minus(1, ChronoUnit.DAYS)

                val tournament1 =
                    Tournament(
                        1,
                        "Past Tournament 1",
                        URI("https://www.start.gg/past-tournament-1").toURL(),
                        null,
                        CountryCode.US,
                        false,
                        150,
                        TournamentState.COMPLETED,
                        twoDaysAgo,
                        yesterday,
                        emptyList(),
                    )
                val tournament2 =
                    Tournament(
                        2,
                        "Past Tournament 2",
                        URI("https://www.start.gg/past-tournament-2").toURL(),
                        null,
                        CountryCode.FR,
                        true,
                        200,
                        TournamentState.COMPLETED,
                        twoDaysAgo.minus(5, ChronoUnit.DAYS),
                        twoDaysAgo.minus(4, ChronoUnit.DAYS),
                        emptyList(),
                    )

                val expectedResult =
                    PaginatedResult(
                        content = listOf(tournament1, tournament2),
                        page = 1,
                        size = 20,
                        totalElements = 2,
                    )

                coEvery {
                    getPastTournamentsUseCase.execute(
                        page = 1,
                        size = 20,
                        countryCode = null,
                        minEntrants = 0,
                        excludeOnline = false,
                    )
                } returns expectedResult

                // When & Then
                mockMvc.perform(get("/v1/tournaments/past"))
                    .andExpect(status().isOk)
                    .andExpect(content().contentType(MediaType.APPLICATION_JSON))
                    .andExpect(jsonPath("$.content.length()").value(2))
                    .andExpect(jsonPath("$.content[0].id").value("1"))
                    .andExpect(jsonPath("$.content[0].name").value("Past Tournament 1"))
                    .andExpect(jsonPath("$.page").value(1))
                    .andExpect(jsonPath("$.size").value(20))
                    .andExpect(jsonPath("$.totalElements").value(2))

                coVerify {
                    getPastTournamentsUseCase.execute(
                        page = 1,
                        size = 20,
                        countryCode = null,
                        minEntrants = 0,
                        excludeOnline = false,
                    )
                }
            }

            @Test
            fun `should return empty paginated response when no past tournaments found`() {
                // Given
                val expectedResult =
                    PaginatedResult(
                        content = emptyList<Tournament>(),
                        page = 1,
                        size = 20,
                        totalElements = 0,
                    )

                coEvery {
                    getPastTournamentsUseCase.execute(
                        page = 1,
                        size = 20,
                        countryCode = null,
                        minEntrants = 0,
                        excludeOnline = false,
                    )
                } returns expectedResult

                // When & Then
                mockMvc.perform(get("/v1/tournaments/past"))
                    .andExpect(status().isOk)
                    .andExpect(content().contentType(MediaType.APPLICATION_JSON))
                    .andExpect(jsonPath("$.content.length()").value(0))
                    .andExpect(jsonPath("$.page").value(1))
                    .andExpect(jsonPath("$.size").value(20))
                    .andExpect(jsonPath("$.totalElements").value(0))

                coVerify {
                    getPastTournamentsUseCase.execute(
                        page = 1,
                        size = 20,
                        countryCode = null,
                        minEntrants = 0,
                        excludeOnline = false,
                    )
                }
            }

            @Test
            fun `should handle custom page and size parameters`() {
                // Given
                val yesterday = Instant.now().minus(1, ChronoUnit.DAYS)
                val twoDaysAgo = yesterday.minus(1, ChronoUnit.DAYS)

                val tournament1 =
                    Tournament(
                        1,
                        "Past Tournament 1",
                        URI("https://www.start.gg/past-tournament-1").toURL(),
                        null,
                        CountryCode.US,
                        false,
                        150,
                        TournamentState.COMPLETED,
                        twoDaysAgo,
                        yesterday,
                        emptyList(),
                    )

                val expectedResult =
                    PaginatedResult(
                        content = listOf(tournament1),
                        page = 2,
                        size = 5,
                        totalElements = 10,
                    )

                coEvery {
                    getPastTournamentsUseCase.execute(
                        page = 2,
                        size = 5,
                        countryCode = null,
                        minEntrants = 0,
                        excludeOnline = false,
                    )
                } returns expectedResult

                // When & Then
                mockMvc.perform(get("/v1/tournaments/past?page=2&size=5"))
                    .andExpect(status().isOk)
                    .andExpect(content().contentType(MediaType.APPLICATION_JSON))
                    .andExpect(jsonPath("$.content.length()").value(1))
                    .andExpect(jsonPath("$.page").value(2))
                    .andExpect(jsonPath("$.size").value(5))
                    .andExpect(jsonPath("$.totalElements").value(10))

                coVerify {
                    getPastTournamentsUseCase.execute(
                        page = 2,
                        size = 5,
                        countryCode = null,
                        minEntrants = 0,
                        excludeOnline = false,
                    )
                }
            }
        }

        @Nested
        @DisplayName("country code filtering")
        inner class CountryCodeFiltering {
            @Test
            fun `should filter by country code`() {
                // Given
                val yesterday = Instant.now().minus(1, ChronoUnit.DAYS)
                val twoDaysAgo = yesterday.minus(1, ChronoUnit.DAYS)

                val usTournament =
                    Tournament(
                        1,
                        "US Past Tournament",
                        URI("https://www.start.gg/us-past-tournament").toURL(),
                        null,
                        CountryCode.US,
                        false,
                        150,
                        TournamentState.COMPLETED,
                        twoDaysAgo,
                        yesterday,
                        emptyList(),
                    )

                val expectedResult =
                    PaginatedResult(
                        content = listOf(usTournament),
                        page = 1,
                        size = 20,
                        totalElements = 1,
                    )

                coEvery {
                    getPastTournamentsUseCase.execute(
                        page = 1,
                        size = 20,
                        countryCode = CountryCode.US,
                        minEntrants = 0,
                        excludeOnline = false,
                    )
                } returns expectedResult

                // When & Then
                mockMvc.perform(get("/v1/tournaments/past?countryCode=US"))
                    .andExpect(status().isOk)
                    .andExpect(content().contentType(MediaType.APPLICATION_JSON))
                    .andExpect(jsonPath("$.content.length()").value(1))
                    .andExpect(jsonPath("$.content[0].countryCode").value("US"))
                    .andExpect(jsonPath("$.totalElements").value(1))

                coVerify {
                    getPastTournamentsUseCase.execute(
                        page = 1,
                        size = 20,
                        countryCode = CountryCode.US,
                        minEntrants = 0,
                        excludeOnline = false,
                    )
                }
            }
        }

        @Nested
        @DisplayName("minEntrants filtering")
        inner class MinEntrantsFiltering {
            @Test
            fun `should filter by minimum entrants`() {
                // Given
                val yesterday = Instant.now().minus(1, ChronoUnit.DAYS)
                val twoDaysAgo = yesterday.minus(1, ChronoUnit.DAYS)

                val bigTournament =
                    Tournament(
                        1,
                        "Big Past Tournament",
                        URI("https://www.start.gg/big-past-tournament").toURL(),
                        null,
                        CountryCode.US,
                        false,
                        150,
                        TournamentState.COMPLETED,
                        twoDaysAgo,
                        yesterday,
                        emptyList(),
                    )

                val expectedResult =
                    PaginatedResult(
                        content = listOf(bigTournament),
                        page = 1,
                        size = 20,
                        totalElements = 1,
                    )

                coEvery {
                    getPastTournamentsUseCase.execute(
                        page = 1,
                        size = 20,
                        countryCode = null,
                        minEntrants = 50,
                        excludeOnline = false,
                    )
                } returns expectedResult

                // When & Then
                mockMvc.perform(get("/v1/tournaments/past?minEntrants=50"))
                    .andExpect(status().isOk)
                    .andExpect(content().contentType(MediaType.APPLICATION_JSON))
                    .andExpect(jsonPath("$.content.length()").value(1))
                    .andExpect(jsonPath("$.totalElements").value(1))

                coVerify {
                    getPastTournamentsUseCase.execute(
                        page = 1,
                        size = 20,
                        countryCode = null,
                        minEntrants = 50,
                        excludeOnline = false,
                    )
                }
            }
        }

        @Nested
        @DisplayName("excludeOnline filtering")
        inner class ExcludeOnlineFiltering {
            @Test
            fun `should exclude online tournaments when excludeOnline is true`() {
                // Given
                val yesterday = Instant.now().minus(1, ChronoUnit.DAYS)
                val twoDaysAgo = yesterday.minus(1, ChronoUnit.DAYS)

                val offlineTournament =
                    Tournament(
                        1,
                        "Offline Past Tournament",
                        URI("https://www.start.gg/offline-past-tournament").toURL(),
                        null,
                        CountryCode.US,
                        false,
                        150,
                        TournamentState.COMPLETED,
                        twoDaysAgo,
                        yesterday,
                        emptyList(),
                    )

                val expectedResult =
                    PaginatedResult(
                        content = listOf(offlineTournament),
                        page = 1,
                        size = 20,
                        totalElements = 1,
                    )

                coEvery {
                    getPastTournamentsUseCase.execute(
                        page = 1,
                        size = 20,
                        countryCode = null,
                        minEntrants = 0,
                        excludeOnline = true,
                    )
                } returns expectedResult

                // When & Then
                mockMvc.perform(get("/v1/tournaments/past?excludeOnline=true"))
                    .andExpect(status().isOk)
                    .andExpect(content().contentType(MediaType.APPLICATION_JSON))
                    .andExpect(jsonPath("$.content.length()").value(1))
                    .andExpect(jsonPath("$.content[0].isOnline").value(false))
                    .andExpect(jsonPath("$.totalElements").value(1))

                coVerify {
                    getPastTournamentsUseCase.execute(
                        page = 1,
                        size = 20,
                        countryCode = null,
                        minEntrants = 0,
                        excludeOnline = true,
                    )
                }
            }
        }

        @Nested
        @DisplayName("combined filtering")
        inner class CombinedFiltering {
            @Test
            fun `should handle multiple filters together`() {
                // Given
                val yesterday = Instant.now().minus(1, ChronoUnit.DAYS)
                val twoDaysAgo = yesterday.minus(1, ChronoUnit.DAYS)

                val tournament =
                    Tournament(
                        1,
                        "Filtered Past Tournament",
                        URI("https://www.start.gg/filtered-past-tournament").toURL(),
                        null,
                        CountryCode.FR,
                        false,
                        150,
                        TournamentState.COMPLETED,
                        twoDaysAgo,
                        yesterday,
                        emptyList(),
                    )

                val expectedResult =
                    PaginatedResult(
                        content = listOf(tournament),
                        page = 1,
                        size = 20,
                        totalElements = 1,
                    )

                coEvery {
                    getPastTournamentsUseCase.execute(
                        page = 1,
                        size = 20,
                        countryCode = CountryCode.FR,
                        minEntrants = 30,
                        excludeOnline = true,
                    )
                } returns expectedResult

                // When & Then
                mockMvc.perform(
                    get("/v1/tournaments/past?countryCode=FR&minEntrants=30&excludeOnline=true"),
                ).andExpect(status().isOk)
                    .andExpect(content().contentType(MediaType.APPLICATION_JSON))
                    .andExpect(jsonPath("$.content.length()").value(1))
                    .andExpect(jsonPath("$.content[0].countryCode").value("FR"))
                    .andExpect(jsonPath("$.content[0].isOnline").value(false))
                    .andExpect(jsonPath("$.totalElements").value(1))

                coVerify {
                    getPastTournamentsUseCase.execute(
                        page = 1,
                        size = 20,
                        countryCode = CountryCode.FR,
                        minEntrants = 30,
                        excludeOnline = true,
                    )
                }
            }

            @Test
            fun `should combine filters with custom pagination`() {
                // Given
                val yesterday = Instant.now().minus(1, ChronoUnit.DAYS)
                val twoDaysAgo = yesterday.minus(1, ChronoUnit.DAYS)

                val tournament =
                    Tournament(
                        1,
                        "Tournament",
                        URI("https://www.start.gg/tournament").toURL(),
                        null,
                        CountryCode.JP,
                        false,
                        150,
                        TournamentState.COMPLETED,
                        twoDaysAgo,
                        yesterday,
                        emptyList(),
                    )

                val expectedResult =
                    PaginatedResult(
                        content = listOf(tournament),
                        page = 2,
                        size = 10,
                        totalElements = 15,
                    )

                coEvery {
                    getPastTournamentsUseCase.execute(
                        page = 2,
                        size = 10,
                        countryCode = CountryCode.JP,
                        minEntrants = 25,
                        excludeOnline = false,
                    )
                } returns expectedResult

                // When & Then
                mockMvc.perform(
                    get("/v1/tournaments/past?page=2&size=10&countryCode=JP&minEntrants=25"),
                ).andExpect(status().isOk)
                    .andExpect(content().contentType(MediaType.APPLICATION_JSON))
                    .andExpect(jsonPath("$.page").value(2))
                    .andExpect(jsonPath("$.size").value(10))
                    .andExpect(jsonPath("$.totalElements").value(15))

                coVerify {
                    getPastTournamentsUseCase.execute(
                        page = 2,
                        size = 10,
                        countryCode = CountryCode.JP,
                        minEntrants = 25,
                        excludeOnline = false,
                    )
                }
            }
        }

        @Nested
        @DisplayName("parameter validation")
        inner class ParameterValidation {
            @Test
            fun `should reject negative minEntrants`() {
                // When & Then
                mockMvc.perform(get("/v1/tournaments/past?minEntrants=-1"))
                    .andExpect(status().isBadRequest)
            }

            @Test
            fun `should accept zero minEntrants`() {
                // Given
                val expectedResult =
                    PaginatedResult<Tournament>(
                        content = emptyList(),
                        page = 1,
                        size = 20,
                        totalElements = 0,
                    )

                coEvery {
                    getPastTournamentsUseCase.execute(
                        page = 1,
                        size = 20,
                        countryCode = null,
                        minEntrants = 0,
                        excludeOnline = false,
                    )
                } returns expectedResult

                // When & Then
                mockMvc.perform(get("/v1/tournaments/past?minEntrants=0"))
                    .andExpect(status().isOk)

                coVerify {
                    getPastTournamentsUseCase.execute(
                        page = 1,
                        size = 20,
                        countryCode = null,
                        minEntrants = 0,
                        excludeOnline = false,
                    )
                }
            }

            @Test
            fun `should reject page less than 1`() {
                // When & Then
                mockMvc.perform(get("/v1/tournaments/past?page=0"))
                    .andExpect(status().isBadRequest)
            }

            @Test
            fun `should accept page equal to 1`() {
                // Given
                val expectedResult =
                    PaginatedResult<Tournament>(
                        content = emptyList(),
                        page = 1,
                        size = 20,
                        totalElements = 0,
                    )

                coEvery {
                    getPastTournamentsUseCase.execute(
                        page = 1,
                        size = 20,
                        countryCode = null,
                        minEntrants = 0,
                        excludeOnline = false,
                    )
                } returns expectedResult

                // When & Then
                mockMvc.perform(get("/v1/tournaments/past?page=1"))
                    .andExpect(status().isOk)

                coVerify {
                    getPastTournamentsUseCase.execute(
                        page = 1,
                        size = 20,
                        countryCode = null,
                        minEntrants = 0,
                        excludeOnline = false,
                    )
                }
            }

            @Test
            fun `should reject size less than 1`() {
                // When & Then
                mockMvc.perform(get("/v1/tournaments/past?size=0"))
                    .andExpect(status().isBadRequest)
            }

            @Test
            fun `should reject size greater than 100`() {
                // When & Then
                mockMvc.perform(get("/v1/tournaments/past?size=101"))
                    .andExpect(status().isBadRequest)
            }

            @Test
            fun `should accept size equal to 1`() {
                // Given
                val expectedResult =
                    PaginatedResult<Tournament>(
                        content = emptyList(),
                        page = 1,
                        size = 1,
                        totalElements = 0,
                    )

                coEvery {
                    getPastTournamentsUseCase.execute(
                        page = 1,
                        size = 1,
                        countryCode = null,
                        minEntrants = 0,
                        excludeOnline = false,
                    )
                } returns expectedResult

                // When & Then
                mockMvc.perform(get("/v1/tournaments/past?size=1"))
                    .andExpect(status().isOk)

                coVerify {
                    getPastTournamentsUseCase.execute(
                        page = 1,
                        size = 1,
                        countryCode = null,
                        minEntrants = 0,
                        excludeOnline = false,
                    )
                }
            }

            @Test
            fun `should accept size equal to 100`() {
                // Given
                val expectedResult =
                    PaginatedResult<Tournament>(
                        content = emptyList(),
                        page = 1,
                        size = 100,
                        totalElements = 0,
                    )

                coEvery {
                    getPastTournamentsUseCase.execute(
                        page = 1,
                        size = 100,
                        countryCode = null,
                        minEntrants = 0,
                        excludeOnline = false,
                    )
                } returns expectedResult

                // When & Then
                mockMvc.perform(get("/v1/tournaments/past?size=100"))
                    .andExpect(status().isOk)

                coVerify {
                    getPastTournamentsUseCase.execute(
                        page = 1,
                        size = 100,
                        countryCode = null,
                        minEntrants = 0,
                        excludeOnline = false,
                    )
                }
            }
        }
    }
}
