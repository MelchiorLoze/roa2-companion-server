package com.cp0.roa2companion.presentation.controller.v1

import com.cp0.roa2companion.application.usecase.GetActiveTournamentsUseCase
import com.cp0.roa2companion.domain.entity.Tournament
import com.cp0.roa2companion.domain.entity.TournamentState
import com.cp0.roa2companion.domain.model.PaginatedResult
import com.neovisionaries.i18n.CountryCode
import com.ninjasquad.springmockk.MockkBean
import io.mockk.*
import org.junit.jupiter.api.Test
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest
import org.springframework.http.MediaType
import org.springframework.test.web.servlet.MockMvc
import org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get
import org.springframework.test.web.servlet.result.MockMvcResultMatchers.content
import org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath
import org.springframework.test.web.servlet.result.MockMvcResultMatchers.status
import java.time.Instant
import java.time.temporal.ChronoUnit

@WebMvcTest(TournamentController::class)
class TournamentControllerTest {
    @Autowired private lateinit var mockMvc: MockMvc

    @MockkBean private lateinit var getActiveTournamentsUseCase: GetActiveTournamentsUseCase

    @Test
    fun `should return paginated tournaments with default parameters`() {
        // Given
        val today = Instant.now()
        val tomorrow = today.plus(1, ChronoUnit.DAYS)

        val tournament1 =
            Tournament(
                1,
                "Tournament 1",
                "tournament-1",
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
                "tournament-2",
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

        coEvery { getActiveTournamentsUseCase.execute(1, 20) } returns expectedResult

        // When & Then
        mockMvc.perform(get("/api/v1/tournaments/active"))
            .andExpect(status().isOk)
            .andExpect(content().contentType(MediaType.APPLICATION_JSON))
            .andExpect(jsonPath("$.content.length()").value(2))
            .andExpect(jsonPath("$.content[0].id").value("1"))
            .andExpect(jsonPath("$.content[0].name").value("Tournament 1"))
            .andExpect(jsonPath("$.page").value(1))
            .andExpect(jsonPath("$.size").value(20))
            .andExpect(jsonPath("$.totalElements").value(2))

        coVerify { getActiveTournamentsUseCase.execute(1, 20) }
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

        coEvery { getActiveTournamentsUseCase.execute(1, 20) } returns expectedResult

        // When & Then
        mockMvc.perform(get("/api/v1/tournaments/active"))
            .andExpect(status().isOk)
            .andExpect(content().contentType(MediaType.APPLICATION_JSON))
            .andExpect(jsonPath("$.content.length()").value(0))
            .andExpect(jsonPath("$.page").value(1))
            .andExpect(jsonPath("$.size").value(20))
            .andExpect(jsonPath("$.totalElements").value(0))

        coVerify { getActiveTournamentsUseCase.execute(1, 20) }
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
                "tournament-1",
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

        coEvery { getActiveTournamentsUseCase.execute(2, 5) } returns expectedResult

        // When & Then
        mockMvc.perform(get("/api/v1/tournaments/active?page=2&size=5"))
            .andExpect(status().isOk)
            .andExpect(content().contentType(MediaType.APPLICATION_JSON))
            .andExpect(jsonPath("$.content.length()").value(1))
            .andExpect(jsonPath("$.page").value(2))
            .andExpect(jsonPath("$.size").value(5))
            .andExpect(jsonPath("$.totalElements").value(10))

        coVerify { getActiveTournamentsUseCase.execute(2, 5) }
    }
}
