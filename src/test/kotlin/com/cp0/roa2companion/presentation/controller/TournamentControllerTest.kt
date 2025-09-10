package com.cp0.roa2companion.presentation.controller

import com.cp0.roa2companion.application.usecase.GetTournamentsUseCase
import com.cp0.roa2companion.domain.entity.Event
import com.cp0.roa2companion.domain.entity.Tournament
import com.cp0.roa2companion.domain.entity.TournamentState
import com.cp0.roa2companion.infrastructure.config.properties.AppProperties
import com.cp0.roa2companion.infrastructure.config.properties.StartGgProperties
import com.ninjasquad.springmockk.MockkBean
import io.mockk.*
import org.junit.jupiter.api.Test
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest
import org.springframework.http.MediaType
import org.springframework.test.web.servlet.MockMvc
import org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get
import org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post
import org.springframework.test.web.servlet.result.MockMvcResultMatchers.content
import org.springframework.test.web.servlet.result.MockMvcResultMatchers.header
import org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath
import org.springframework.test.web.servlet.result.MockMvcResultMatchers.status
import java.time.Duration
import java.time.Instant
import java.time.temporal.ChronoUnit

@WebMvcTest(TournamentController::class)
class TournamentControllerTest {
    @Autowired private lateinit var mockMvc: MockMvc

    @MockkBean private lateinit var getTournamentsUseCase: GetTournamentsUseCase

    @MockkBean private lateinit var appProperties: AppProperties

    @Test
    fun `should return tournaments with default parameters`() {
        // Given
        val tournamentProperties =
            StartGgProperties(
                api =
                    StartGgProperties.ApiProperties(
                        url = "https://api.start.gg/gql/alpha",
                        token = "test-token",
                        timeout = Duration.ofSeconds(30),
                        retryAttempts = 3,
                    ),
                tournament = StartGgProperties.TournamentProperties(perPage = 128),
            )
        every { appProperties.startgg } returns tournamentProperties

        val today = Instant.now()
        val tomorrow = today.plus(1, ChronoUnit.DAYS)
        val tournaments =
            listOf(
                Tournament(
                    1,
                    "Tournament 1",
                    "tournament-1",
                    10,
                    TournamentState.ACTIVE,
                    today,
                    tomorrow,
                    emptyList(),
                ),
                Tournament(
                    2,
                    "Tournament 2",
                    "tournament-2",
                    20,
                    TournamentState.COMPLETED,
                    today,
                    tomorrow,
                    emptyList(),
                ),
            )

        coEvery { getTournamentsUseCase.execute(128) } returns tournaments

        // When & Then
        mockMvc.perform(get("/api/tournaments"))
            .andExpect(status().isOk)
            .andExpect(content().contentType(MediaType.APPLICATION_JSON))
            .andExpect(jsonPath("$.length()").value(2))
            .andExpect(jsonPath("$[0].id").value("1"))
            .andExpect(jsonPath("$[0].name").value("Tournament 1"))
            .andExpect(jsonPath("$[0].slug").value("tournament-1"))
            .andExpect(jsonPath("$[0].numAttendees").value(10))
            .andExpect(jsonPath("$[0].state").value("ACTIVE"))
            .andExpect(jsonPath("$[0].startAt").value(today.toString()))
            .andExpect(jsonPath("$[0].endAt").value(tomorrow.toString()))
            .andExpect(jsonPath("$[1].id").value("2"))
            .andExpect(jsonPath("$[1].name").value("Tournament 2"))

        coVerify { getTournamentsUseCase.execute(128) }
    }

    @Test
    fun `should return empty array when no tournaments found`() {
        // Given
        val tournamentProperties =
            StartGgProperties(
                api =
                    StartGgProperties.ApiProperties(
                        url = "https://api.start.gg/gql/alpha",
                        token = "test-token",
                        timeout = Duration.ofSeconds(30),
                        retryAttempts = 3,
                    ),
                tournament = StartGgProperties.TournamentProperties(perPage = 128),
            )
        every { appProperties.startgg } returns tournamentProperties

        coEvery { getTournamentsUseCase.execute(128) } returns emptyList()

        // When & Then
        mockMvc.perform(get("/api/tournaments"))
            .andExpect(status().isOk)
            .andExpect(content().contentType(MediaType.APPLICATION_JSON))
            .andExpect(jsonPath("$.length()").value(0))

        coVerify { getTournamentsUseCase.execute(128) }
    }

    @Test
    fun `should handle tournaments with zero attendees`() {
        // Given
        val tournamentProperties =
            StartGgProperties(
                api =
                    StartGgProperties.ApiProperties(
                        url = "https://api.start.gg/gql/alpha",
                        token = "test-token",
                        timeout = Duration.ofSeconds(30),
                        retryAttempts = 3,
                    ),
                tournament = StartGgProperties.TournamentProperties(perPage = 128),
            )
        every { appProperties.startgg } returns tournamentProperties

        val today = Instant.now()
        val tomorrow = today.plus(1, ChronoUnit.DAYS)
        val tournaments =
            listOf(
                Tournament(
                    1,
                    "Tournament 1",
                    "tournament-1",
                    0,
                    TournamentState.CREATED,
                    today,
                    tomorrow,
                    emptyList(),
                ),
            )

        coEvery { getTournamentsUseCase.execute(128) } returns tournaments

        // When & Then
        mockMvc.perform(get("/api/tournaments"))
            .andExpect(status().isOk)
            .andExpect(content().contentType(MediaType.APPLICATION_JSON))
            .andExpect(jsonPath("$[0].numAttendees").value(0))

        coVerify { getTournamentsUseCase.execute(128) }
    }

    @Test
    fun `should return tournaments with events`() {
        // Given
        val tournamentProperties =
            StartGgProperties(
                api =
                    StartGgProperties.ApiProperties(
                        url = "https://api.start.gg/gql/alpha",
                        token = "test-token",
                        timeout = Duration.ofSeconds(30),
                        retryAttempts = 3,
                    ),
                tournament = StartGgProperties.TournamentProperties(perPage = 128),
            )
        every { appProperties.startgg } returns tournamentProperties

        val today = Instant.now()
        val tomorrow = today.plus(1, ChronoUnit.DAYS)
        val events =
            listOf(
                Event(1L, "Singles", false, 32, today),
                Event(2L, "Doubles", true, 16, today.plus(1, ChronoUnit.HOURS)),
            )
        val tournament =
            Tournament(
                1,
                "Tournament with Events",
                "tournament-with-events",
                50,
                TournamentState.ACTIVE,
                today,
                tomorrow,
                events,
            )

        coEvery { getTournamentsUseCase.execute(128) } returns listOf(tournament)

        // When & Then
        mockMvc.perform(get("/api/tournaments"))
            .andExpect(status().isOk)
            .andExpect(content().contentType(MediaType.APPLICATION_JSON))
            .andExpect(jsonPath("$[0].events.length()").value(2))
            .andExpect(jsonPath("$[0].events[0].name").value("Singles"))
            .andExpect(jsonPath("$[0].events[0].isOnline").value(false))
            .andExpect(jsonPath("$[0].events[0].numEntrants").value(32))
            .andExpect(jsonPath("$[0].events[1].name").value("Doubles"))
            .andExpect(jsonPath("$[0].events[1].isOnline").value(true))
            .andExpect(jsonPath("$[0].events[1].numEntrants").value(16))

        coVerify { getTournamentsUseCase.execute(128) }
    }

    @Test
    fun `should have CORS headers`() {
        // Given
        val tournamentProperties =
            StartGgProperties(
                api =
                    StartGgProperties.ApiProperties(
                        url = "https://api.start.gg/gql/alpha",
                        token = "test-token",
                        timeout = Duration.ofSeconds(30),
                        retryAttempts = 3,
                    ),
                tournament = StartGgProperties.TournamentProperties(perPage = 128),
            )
        every { appProperties.startgg } returns tournamentProperties

        coEvery { getTournamentsUseCase.execute(128) } returns emptyList()

        // When & Then
        mockMvc.perform(get("/api/tournaments").header("Origin", "http://localhost:3000"))
            .andExpect(status().isOk)
            .andExpect(header().string("Access-Control-Allow-Origin", "*"))

        coVerify { getTournamentsUseCase.execute(128) }
    }

    @Test
    fun `should return 405 Method Not Allowed for POST request`() {
        // When & Then
        mockMvc.perform(post("/api/tournaments")).andExpect(status().isMethodNotAllowed)
    }

    @Test
    fun `should use configuration properties correctly`() {
        // Given
        val tournamentProperties =
            StartGgProperties(
                api =
                    StartGgProperties.ApiProperties(
                        url = "https://api.start.gg/gql/alpha",
                        token = "test-token",
                        timeout = Duration.ofSeconds(30),
                        retryAttempts = 3,
                    ),
                tournament = StartGgProperties.TournamentProperties(perPage = 64),
            )

        every { appProperties.startgg } returns tournamentProperties

        coEvery { getTournamentsUseCase.execute(64) } returns emptyList()

        // When & Then
        mockMvc.perform(get("/api/tournaments")).andExpect(status().isOk)

        coVerify { getTournamentsUseCase.execute(64) }
        verify { appProperties.startgg }
    }
}
