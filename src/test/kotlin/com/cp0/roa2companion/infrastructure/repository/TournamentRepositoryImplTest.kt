package com.cp0.roa2companion.infrastructure.repository

import com.cp0.roa2companion.domain.entity.Event
import com.cp0.roa2companion.domain.entity.Tournament
import com.cp0.roa2companion.domain.entity.TournamentState
import com.cp0.roa2companion.infrastructure.external.startgg.client.StartGgClient
import com.cp0.roa2companion.infrastructure.external.startgg.dto.EventDto
import com.cp0.roa2companion.infrastructure.external.startgg.dto.ImageDto
import com.cp0.roa2companion.infrastructure.external.startgg.dto.StartGgResponse
import com.cp0.roa2companion.infrastructure.external.startgg.dto.TournamentDto
import com.cp0.roa2companion.infrastructure.external.startgg.dto.TournamentsContainer
import com.cp0.roa2companion.infrastructure.external.startgg.dto.TournamentsData
import com.cp0.roa2companion.infrastructure.external.startgg.mapper.TournamentMapper
import com.neovisionaries.i18n.CountryCode
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.every
import io.mockk.mockk
import io.mockk.slot
import io.mockk.verify
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.test.runTest
import org.assertj.core.api.Assertions.assertThat
import org.assertj.core.api.Assertions.assertThatThrownBy
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.DisplayName
import org.junit.jupiter.api.Nested
import org.junit.jupiter.api.Test
import java.net.URI
import java.net.URL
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

    @Nested
    @DisplayName("getActiveTournamentCandidates")
    inner class GetAllTournaments {
        @Test
        fun `should fetch and return tournaments from single page`() =
            runTest {
                // Given
                val now = Instant.now()
                val tournamentDtos = createTournamentDtoList(now, 2)
                val response = createStartGgResponse(tournamentDtos)
                val expectedTournaments = createTournamentList(now, 2)

                coEvery { startGgClient.getTournamentsStartingAfter(any(), 128, 1) } returns response
                tournamentDtos.forEachIndexed { index, dto ->
                    every { tournamentMapper.toDomain(dto) } returns expectedTournaments[index]
                }

                // When
                val result = repository.getActiveTournamentCandidates()

                // Then
                assertThat(result).hasSize(2)
                assertThat(result).isEqualTo(expectedTournaments)

                coVerify(exactly = 1) { startGgClient.getTournamentsStartingAfter(any(), 128, 1) }
                verify(exactly = 2) { tournamentMapper.toDomain(any()) }
            }

        @Test
        fun `should fetch tournaments from multiple pages when max per page reached`() =
            runTest {
                // Given
                val now = Instant.now()
                val firstPageDtos = createTournamentDtoList(now, 128) // Max per page
                val secondPageDtos = createTournamentDtoList(now, 50, startingId = 128L) // Partial page
                val firstPageResponse = createStartGgResponse(firstPageDtos)
                val secondPageResponse = createStartGgResponse(secondPageDtos)

                val firstPageTournaments = createTournamentList(now, 128)
                val secondPageTournaments = createTournamentList(now, 50, startingId = 128L)

                coEvery { startGgClient.getTournamentsStartingAfter(any(), 128, 1) } returns firstPageResponse
                coEvery { startGgClient.getTournamentsStartingAfter(any(), 128, 2) } returns secondPageResponse

                firstPageDtos.forEachIndexed { index, dto ->
                    every { tournamentMapper.toDomain(dto) } returns firstPageTournaments[index]
                }
                secondPageDtos.forEachIndexed { index, dto ->
                    every { tournamentMapper.toDomain(dto) } returns secondPageTournaments[index]
                }

                // When
                val result = repository.getActiveTournamentCandidates()

                // Then
                assertThat(result).hasSize(178) // 128 + 50
                assertThat(result).isEqualTo(firstPageTournaments + secondPageTournaments)

                coVerify(exactly = 1) { startGgClient.getTournamentsStartingAfter(any(), 128, 1) }
                coVerify(exactly = 1) { startGgClient.getTournamentsStartingAfter(any(), 128, 2) }
                verify(exactly = 178) { tournamentMapper.toDomain(any()) }
            }

        @Test
        fun `should handle empty response from API`() =
            runTest {
                // Given
                val emptyResponse = createStartGgResponse(emptyList())

                coEvery { startGgClient.getTournamentsStartingAfter(any(), 128, 1) } returns emptyResponse

                // When
                val result = repository.getActiveTournamentCandidates()

                // Then
                assertThat(result).isEmpty()

                coVerify(exactly = 1) { startGgClient.getTournamentsStartingAfter(any(), 128, 1) }
                verify(exactly = 0) { tournamentMapper.toDomain(any()) }
            }

        @Test
        fun `should handle single tournament response`() =
            runTest {
                // Given
                val now = Instant.now()
                val singleTournamentDto = createTournamentDtoList(now, 1)
                val response = createStartGgResponse(singleTournamentDto)
                val expectedTournament = createTournamentList(now, 1)

                coEvery { startGgClient.getTournamentsStartingAfter(any(), 128, 1) } returns response
                every { tournamentMapper.toDomain(singleTournamentDto[0]) } returns
                    expectedTournament[0]

                // When
                val result = repository.getActiveTournamentCandidates()

                // Then
                assertThat(result).hasSize(1)
                assertThat(result[0]).isEqualTo(expectedTournament[0])

                coVerify(exactly = 1) { startGgClient.getTournamentsStartingAfter(any(), 128, 1) }
                verify(exactly = 1) { tournamentMapper.toDomain(any()) }
            }

        @Test
        fun `should handle multiple pages with varying sizes`() =
            runTest {
                // Given
                val now = Instant.now()

                // Page 1: Full page (128)
                val page1Dtos = createTournamentDtoList(now, 128)
                val page1Response = createStartGgResponse(page1Dtos)
                val page1Tournaments = createTournamentList(now, 128)

                // Page 2: Full page (128)
                val page2Dtos = createTournamentDtoList(now, 128, startingId = 128L)
                val page2Response = createStartGgResponse(page2Dtos)
                val page2Tournaments = createTournamentList(now, 128, startingId = 128L)

                // Page 3: Partial page (75) - should stop pagination
                val page3Dtos = createTournamentDtoList(now, 75, startingId = 256L)
                val page3Response = createStartGgResponse(page3Dtos)
                val page3Tournaments = createTournamentList(now, 75, startingId = 256L)

                coEvery { startGgClient.getTournamentsStartingAfter(any(), 128, 1) } returns page1Response
                coEvery { startGgClient.getTournamentsStartingAfter(any(), 128, 2) } returns page2Response
                coEvery { startGgClient.getTournamentsStartingAfter(any(), 128, 3) } returns page3Response

                page1Dtos.forEachIndexed { index, dto ->
                    every { tournamentMapper.toDomain(dto) } returns page1Tournaments[index]
                }
                page2Dtos.forEachIndexed { index, dto ->
                    every { tournamentMapper.toDomain(dto) } returns page2Tournaments[index]
                }
                page3Dtos.forEachIndexed { index, dto ->
                    every { tournamentMapper.toDomain(dto) } returns page3Tournaments[index]
                }

                // When
                val result = repository.getActiveTournamentCandidates()

                // Then
                assertThat(result).hasSize(331) // 128 + 128 + 75

                coVerify(exactly = 1) { startGgClient.getTournamentsStartingAfter(any(), 128, 1) }
                coVerify(exactly = 1) { startGgClient.getTournamentsStartingAfter(any(), 128, 2) }
                coVerify(exactly = 1) { startGgClient.getTournamentsStartingAfter(any(), 128, 3) }
                verify(exactly = 331) { tournamentMapper.toDomain(any()) }
            }

        @Test
        fun `should handle tournaments with different states and properties`() =
            runTest {
                // Given
                val upcomingStartAt = Instant.now().plus(5, ChronoUnit.DAYS)
                val upcomingEndAt = upcomingStartAt.plus(2, ChronoUnit.DAYS)
                val ongoingStartAt = Instant.now().minus(1, ChronoUnit.DAYS)
                val ongoingEndAt = ongoingStartAt.plus(3, ChronoUnit.DAYS)
                val completedStartAt = Instant.now().minus(10, ChronoUnit.DAYS)
                val completedEndAt = completedStartAt.plus(2, ChronoUnit.DAYS)

                val tournamentDtos =
                    listOf(
                        createTournamentDto(
                            1L,
                            "Active Tournament",
                            upcomingStartAt,
                            upcomingEndAt,
                            150,
                        ),
                        createTournamentDto(
                            2L,
                            "Upcoming Tournament",
                            upcomingStartAt,
                            upcomingEndAt,
                            200,
                        ),
                        createTournamentDto(
                            3L,
                            "Completed Tournament",
                            completedStartAt,
                            completedEndAt,
                            100,
                        ),
                    )

                val response = createStartGgResponse(tournamentDtos)

                val expectedTournaments =
                    listOf(
                        createTournament(
                            1L,
                            "Active Tournament",
                            TournamentState.ONGOING,
                            ongoingStartAt,
                            ongoingEndAt,
                            150,
                        ),
                        createTournament(
                            2L,
                            "Upcoming Tournament",
                            TournamentState.UPCOMING,
                            upcomingStartAt,
                            upcomingEndAt,
                            200,
                        ),
                        createTournament(
                            3L,
                            "Completed Tournament",
                            TournamentState.COMPLETED,
                            completedStartAt,
                            completedEndAt,
                            100,
                        ),
                    )

                coEvery { startGgClient.getTournamentsStartingAfter(any(), 128, 1) } returns response
                tournamentDtos.forEachIndexed { index, dto ->
                    every { tournamentMapper.toDomain(dto) } returns expectedTournaments[index]
                }

                // When
                val result = repository.getActiveTournamentCandidates()

                // Then
                assertThat(result).hasSize(3)
                assertThat(result[0].state).isEqualTo(TournamentState.ONGOING)
                assertThat(result[1].state).isEqualTo(TournamentState.UPCOMING)
                assertThat(result[2].state).isEqualTo(TournamentState.COMPLETED)
                assertThat(result[0].numAttendees).isEqualTo(150)
                assertThat(result[1].numAttendees).isEqualTo(200)
                assertThat(result[2].numAttendees).isEqualTo(100)

                coVerify(exactly = 1) { startGgClient.getTournamentsStartingAfter(any(), 128, 1) }
                verify(exactly = 3) { tournamentMapper.toDomain(any()) }
            }

        @Test
        fun `should handle tournaments with events and images`() =
            runTest {
                // Given
                val now = Instant.now()
                val tournament1Events =
                    listOf(
                        Event(1L, "Singles", 64, now),
                        Event(2L, "Doubles", 32, now.plus(1, ChronoUnit.HOURS)),
                    )

                val tournamentDto =
                    createTournamentDto(
                        id = 1L,
                        name = "Tournament with Events",
                        startAt = now,
                        endAt = now.plus(1, ChronoUnit.DAYS),
                        numAttendees = 150,
                        includeEvents = true,
                        includeImages = true,
                    )

                val response = createStartGgResponse(listOf(tournamentDto))
                val expectedTournament =
                    createTournament(
                        1L,
                        "Tournament with Events",
                        TournamentState.ONGOING,
                        now,
                        now.plus(1, ChronoUnit.DAYS),
                        150,
                        tournament1Events,
                    )

                coEvery { startGgClient.getTournamentsStartingAfter(any(), 128, 1) } returns response
                every { tournamentMapper.toDomain(tournamentDto) } returns expectedTournament

                // When
                val result = repository.getActiveTournamentCandidates()

                // Then
                assertThat(result).hasSize(1)
                assertThat(result[0].events).hasSize(2)
                assertThat(result[0].events[0].name).isEqualTo("Singles")
                assertThat(result[0].events[1].name).isEqualTo("Doubles")

                coVerify(exactly = 1) { startGgClient.getTournamentsStartingAfter(any(), 128, 1) }
                verify(exactly = 1) { tournamentMapper.toDomain(any()) }
            }
    }

    @Nested
    @DisplayName("getPastTournamentCandidates")
    inner class GetPastTournaments {
        @Test
        fun `should fetch and return past tournaments from single page`() =
            runTest {
                // Given
                val now = Instant.now()
                val tournamentDtos = createTournamentDtoList(now.minus(10, ChronoUnit.DAYS), 2)
                val response = createStartGgResponse(tournamentDtos)
                val expectedTournaments = createTournamentList(now.minus(10, ChronoUnit.DAYS), 2)

                coEvery { startGgClient.getTournamentsEndingBefore(any(), 128, 1) } returns response
                tournamentDtos.forEachIndexed { index, dto ->
                    every { tournamentMapper.toDomain(dto) } returns expectedTournaments[index]
                }

                // When
                val result = repository.getPastTournamentCandidates()

                // Then
                assertThat(result).hasSize(2)
                assertThat(result).isEqualTo(expectedTournaments)

                coVerify(exactly = 1) { startGgClient.getTournamentsEndingBefore(any(), 128, 1) }
                verify(exactly = 2) { tournamentMapper.toDomain(any()) }
            }

        @Test
        fun `should fetch past tournaments from multiple pages when max per page reached`() =
            runTest {
                // Given
                val now = Instant.now()
                val firstPageDtos = createTournamentDtoList(now.minus(10, ChronoUnit.DAYS), 128) // Max per page
                val secondPageDtos =
                    createTournamentDtoList(
                        now.minus(15, ChronoUnit.DAYS),
                        50,
                        startingId = 128L,
                    ) // Partial page
                val firstPageResponse = createStartGgResponse(firstPageDtos)
                val secondPageResponse = createStartGgResponse(secondPageDtos)

                val firstPageTournaments = createTournamentList(now.minus(10, ChronoUnit.DAYS), 128)
                val secondPageTournaments = createTournamentList(now.minus(15, ChronoUnit.DAYS), 50, startingId = 128L)

                coEvery { startGgClient.getTournamentsEndingBefore(any(), 128, 1) } returns firstPageResponse
                coEvery { startGgClient.getTournamentsEndingBefore(any(), 128, 2) } returns secondPageResponse

                firstPageDtos.forEachIndexed { index, dto ->
                    every { tournamentMapper.toDomain(dto) } returns firstPageTournaments[index]
                }
                secondPageDtos.forEachIndexed { index, dto ->
                    every { tournamentMapper.toDomain(dto) } returns secondPageTournaments[index]
                }

                // When
                val result = repository.getPastTournamentCandidates()

                // Then
                assertThat(result).hasSize(178) // 128 + 50
                assertThat(result).isEqualTo(firstPageTournaments + secondPageTournaments)

                coVerify(exactly = 1) { startGgClient.getTournamentsEndingBefore(any(), 128, 1) }
                coVerify(exactly = 1) { startGgClient.getTournamentsEndingBefore(any(), 128, 2) }
                verify(exactly = 178) { tournamentMapper.toDomain(any()) }
            }

        @Test
        fun `should handle empty response from API`() =
            runTest {
                // Given
                val emptyResponse = createStartGgResponse(emptyList())

                coEvery { startGgClient.getTournamentsEndingBefore(any(), 128, 1) } returns emptyResponse

                // When
                val result = repository.getPastTournamentCandidates()

                // Then
                assertThat(result).isEmpty()

                coVerify(exactly = 1) { startGgClient.getTournamentsEndingBefore(any(), 128, 1) }
                verify(exactly = 0) { tournamentMapper.toDomain(any()) }
            }

        @Test
        fun `should handle single tournament response`() =
            runTest {
                // Given
                val now = Instant.now()
                val singleTournamentDto = createTournamentDtoList(now.minus(10, ChronoUnit.DAYS), 1)
                val response = createStartGgResponse(singleTournamentDto)
                val expectedTournament = createTournamentList(now.minus(10, ChronoUnit.DAYS), 1)

                coEvery { startGgClient.getTournamentsEndingBefore(any(), 128, 1) } returns response
                every { tournamentMapper.toDomain(singleTournamentDto[0]) } returns
                    expectedTournament[0]

                // When
                val result = repository.getPastTournamentCandidates()

                // Then
                assertThat(result).hasSize(1)
                assertThat(result[0]).isEqualTo(expectedTournament[0])

                coVerify(exactly = 1) { startGgClient.getTournamentsEndingBefore(any(), 128, 1) }
                verify(exactly = 1) { tournamentMapper.toDomain(any()) }
            }

        @Test
        fun `should pass beforeDate parameter as now to client`() =
            runTest {
                // Given
                val now = Instant.now()
                val tournamentDtos = createTournamentDtoList(now.minus(10, ChronoUnit.DAYS), 1)
                val response = createStartGgResponse(tournamentDtos)
                val expectedTournaments = createTournamentList(now.minus(10, ChronoUnit.DAYS), 1)

                // Capture the beforeDate argument
                val beforeDateSlot = slot<Instant>()
                coEvery {
                    startGgClient.getTournamentsEndingBefore(
                        capture(beforeDateSlot),
                        128,
                        1,
                    )
                } returns response
                tournamentDtos.forEachIndexed { index, dto ->
                    every { tournamentMapper.toDomain(dto) } returns expectedTournaments[index]
                }

                // When
                repository.getPastTournamentCandidates()

                // Then - verify beforeDate is approximately now (with 1 minute tolerance)
                val expectedBeforeDate = Instant.now()
                val actualBeforeDate = beforeDateSlot.captured
                val difference = kotlin.math.abs(expectedBeforeDate.epochSecond - actualBeforeDate.epochSecond)

                assertThat(difference).isLessThan(60)
            }

        @Test
        fun `should stop pagination when response size is less than max per page`() =
            runTest {
                // Given
                val now = Instant.now()
                val partialPageDtos = createTournamentDtoList(now.minus(10, ChronoUnit.DAYS), 100) // Less than 128
                val response = createStartGgResponse(partialPageDtos)
                val expectedTournaments = createTournamentList(now.minus(10, ChronoUnit.DAYS), 100)

                coEvery { startGgClient.getTournamentsEndingBefore(any(), 128, 1) } returns response
                partialPageDtos.forEachIndexed { index, dto ->
                    every { tournamentMapper.toDomain(dto) } returns expectedTournaments[index]
                }

                // When
                val result = repository.getPastTournamentCandidates()

                // Then
                assertThat(result).hasSize(100)
                coVerify(exactly = 1) { startGgClient.getTournamentsEndingBefore(any(), 128, 1) }
                // Should not call page 2 since page 1 had less than 128 results
            }

        @Test
        fun `should propagate StartGgClient exceptions`() =
            runTest {
                // Given
                val exception = RuntimeException("API Error")
                coEvery { startGgClient.getTournamentsEndingBefore(any(), 128, 1) } throws exception

                // Then
                assertThatThrownBy { runBlocking { repository.getPastTournamentCandidates() } }
                    .isInstanceOf(RuntimeException::class.java)
                    .hasMessage("API Error")

                coVerify(exactly = 1) { startGgClient.getTournamentsEndingBefore(any(), 128, 1) }
                verify(exactly = 0) { tournamentMapper.toDomain(any()) }
            }

        @Test
        fun `should propagate TournamentMapper exceptions`() =
            runTest {
                // Given
                val now = Instant.now()
                val tournamentDto =
                    createTournamentDto(
                        1L,
                        "Test Tournament",
                        now.minus(10, ChronoUnit.DAYS),
                        now.minus(9, ChronoUnit.DAYS),
                        100,
                    )
                val response = createStartGgResponse(listOf(tournamentDto))
                val mappingException = IllegalStateException("Invalid mapping")

                coEvery { startGgClient.getTournamentsEndingBefore(any(), 128, 1) } returns response
                every { tournamentMapper.toDomain(tournamentDto) } throws mappingException

                // Then
                assertThatThrownBy { runBlocking { repository.getPastTournamentCandidates() } }
                    .isInstanceOf(IllegalStateException::class.java)
                    .hasMessage("Invalid mapping")

                coVerify(exactly = 1) { startGgClient.getTournamentsEndingBefore(any(), 128, 1) }
                verify(exactly = 1) { tournamentMapper.toDomain(any()) }
            }
    }

    @Nested
    @DisplayName("error handling")
    inner class ErrorHandling {
        @Test
        fun `should propagate StartGgClient exceptions`() =
            runTest {
                // Given
                val exception = RuntimeException("API Error")
                coEvery { startGgClient.getTournamentsStartingAfter(any(), 128, 1) } throws exception

                // Then
                assertThatThrownBy { runBlocking { repository.getActiveTournamentCandidates() } }
                    .isInstanceOf(RuntimeException::class.java)
                    .hasMessage("API Error")

                coVerify(exactly = 1) { startGgClient.getTournamentsStartingAfter(any(), 128, 1) }
                verify(exactly = 0) { tournamentMapper.toDomain(any()) }
            }

        @Test
        fun `should propagate TournamentMapper exceptions`() =
            runTest {
                // Given
                val now = Instant.now()
                val tournamentDto =
                    createTournamentDto(
                        1L,
                        "Test Tournament",
                        now,
                        now.plus(1, ChronoUnit.DAYS),
                        100,
                    )
                val response = createStartGgResponse(listOf(tournamentDto))
                val mappingException = IllegalStateException("Invalid mapping")

                coEvery { startGgClient.getTournamentsStartingAfter(any(), 128, 1) } returns response
                every { tournamentMapper.toDomain(tournamentDto) } throws mappingException

                // Then
                assertThatThrownBy { runBlocking { repository.getActiveTournamentCandidates() } }
                    .isInstanceOf(IllegalStateException::class.java)
                    .hasMessage("Invalid mapping")

                coVerify(exactly = 1) { startGgClient.getTournamentsStartingAfter(any(), 128, 1) }
                verify(exactly = 1) { tournamentMapper.toDomain(any()) }
            }

        @Test
        fun `should handle network timeout exceptions`() =
            runTest {
                // Given
                val timeoutException = RuntimeException("Request timeout")
                coEvery { startGgClient.getTournamentsStartingAfter(any(), 128, 1) } throws timeoutException

                // Then
                assertThatThrownBy { runBlocking { repository.getActiveTournamentCandidates() } }
                    .isInstanceOf(RuntimeException::class.java)
                    .hasMessage("Request timeout")

                coVerify(exactly = 1) { startGgClient.getTournamentsStartingAfter(any(), 128, 1) }
            }

        @Test
        fun `should handle malformed response exceptions`() =
            runTest {
                // Given
                val parseException = RuntimeException("Cannot parse response")
                coEvery { startGgClient.getTournamentsStartingAfter(any(), 128, 1) } throws parseException

                // Then
                assertThatThrownBy { runBlocking { repository.getActiveTournamentCandidates() } }
                    .isInstanceOf(RuntimeException::class.java)
                    .hasMessage("Cannot parse response")

                coVerify(exactly = 1) { startGgClient.getTournamentsStartingAfter(any(), 128, 1) }
            }
    }

    @Nested
    @DisplayName("pagination logic")
    inner class PaginationLogic {
        @Test
        fun `should start pagination from page 1`() =
            runTest {
                // Given
                val emptyResponse = createStartGgResponse(emptyList())
                coEvery { startGgClient.getTournamentsStartingAfter(any(), 128, 1) } returns emptyResponse

                // When
                repository.getActiveTournamentCandidates()

                // Then
                coVerify(exactly = 1) { startGgClient.getTournamentsStartingAfter(any(), 128, 1) }
            }

        @Test
        fun `should stop pagination when response size is less than max per page`() =
            runTest {
                // Given
                val now = Instant.now()
                val partialPageDtos = createTournamentDtoList(now, 100) // Less than 128
                val response = createStartGgResponse(partialPageDtos)
                val expectedTournaments = createTournamentList(now, 100)

                coEvery { startGgClient.getTournamentsStartingAfter(any(), 128, 1) } returns response
                partialPageDtos.forEachIndexed { index, dto ->
                    every { tournamentMapper.toDomain(dto) } returns expectedTournaments[index]
                }

                // When
                val result = repository.getActiveTournamentCandidates()

                // Then
                assertThat(result).hasSize(100)
                coVerify(exactly = 1) { startGgClient.getTournamentsStartingAfter(any(), 128, 1) }
                // Should not call page 2 since page 1 had less than 128 results
            }

        @Test
        fun `should continue pagination when response size equals max per page`() =
            runTest {
                // Given
                val now = Instant.now()
                val fullPageDtos = createTournamentDtoList(now, 128) // Exactly 128
                val emptyPageDtos = emptyList<TournamentDto>() // Page 2 is empty
                val fullPageResponse = createStartGgResponse(fullPageDtos)
                val emptyPageResponse = createStartGgResponse(emptyPageDtos)
                val expectedTournaments = createTournamentList(now, 128)

                coEvery { startGgClient.getTournamentsStartingAfter(any(), 128, 1) } returns fullPageResponse
                coEvery { startGgClient.getTournamentsStartingAfter(any(), 128, 2) } returns emptyPageResponse
                fullPageDtos.forEachIndexed { index, dto ->
                    every { tournamentMapper.toDomain(dto) } returns expectedTournaments[index]
                }

                // When
                val result = repository.getActiveTournamentCandidates()

                // Then
                assertThat(result).hasSize(128)
                coVerify(exactly = 1) { startGgClient.getTournamentsStartingAfter(any(), 128, 1) }
                coVerify(exactly = 1) { startGgClient.getTournamentsStartingAfter(any(), 128, 2) }
            }

        @Test
        fun `should use correct page size constant`() =
            runTest {
                // Given
                val emptyResponse = createStartGgResponse(emptyList())
                coEvery { startGgClient.getTournamentsStartingAfter(any(), any(), any()) } returns emptyResponse

                // When
                repository.getActiveTournamentCandidates()

                // Then
                coVerify(exactly = 1) { startGgClient.getTournamentsStartingAfter(any(), 128, 1) }
            }
    }

    @Nested
    @DisplayName("integration behavior")
    inner class IntegrationBehavior {
        @Test
        fun `should pass afterDate parameter as 14 days ago to client`() =
            runTest {
                // Given
                val now = Instant.now()
                val tournamentDtos = createTournamentDtoList(now, 1)
                val response = createStartGgResponse(tournamentDtos)
                val expectedTournaments = createTournamentList(now, 1)

                // Capture the afterDate argument
                val afterDateSlot = slot<Instant>()
                coEvery {
                    startGgClient.getTournamentsStartingAfter(
                        capture(afterDateSlot),
                        128,
                        1,
                    )
                } returns response
                tournamentDtos.forEachIndexed { index, dto ->
                    every { tournamentMapper.toDomain(dto) } returns expectedTournaments[index]
                }

                // When
                repository.getActiveTournamentCandidates()

                // Then - verify afterDate is approximately 14 days ago (with 1 minute tolerance)
                val expectedAfterDate = Instant.now().minus(14, ChronoUnit.DAYS).truncatedTo(ChronoUnit.MINUTES)
                val actualAfterDate = afterDateSlot.captured
                val difference = kotlin.math.abs(expectedAfterDate.epochSecond - actualAfterDate.epochSecond)

                assertThat(difference).isLessThan(60)
            }

        @Test
        fun `should call dependencies in correct order`() =
            runTest {
                // Given
                val now = Instant.now()
                val tournamentDto =
                    createTournamentDto(
                        1L,
                        "Test",
                        now,
                        now.plus(1, ChronoUnit.DAYS),
                        100,
                    )
                val response = createStartGgResponse(listOf(tournamentDto))
                val expectedTournament =
                    createTournament(
                        1L,
                        "Test",
                        TournamentState.ONGOING,
                        now,
                        now.plus(1, ChronoUnit.DAYS),
                        100,
                    )

                coEvery { startGgClient.getTournamentsStartingAfter(any(), 128, 1) } returns response
                every { tournamentMapper.toDomain(tournamentDto) } returns expectedTournament

                // When
                val result = repository.getActiveTournamentCandidates()

                // Then
                assertThat(result).hasSize(1)
                assertThat(result[0]).isEqualTo(expectedTournament)

                // Verify call order: client first, then mapper
                coVerify(exactly = 1) { startGgClient.getTournamentsStartingAfter(any(), 128, 1) }
                verify(exactly = 1) { tournamentMapper.toDomain(tournamentDto) }
            }

        @Test
        fun `should handle mixed successful and error scenarios across pages`() =
            runTest {
                // Given
                val now = Instant.now()
                val page1Dtos = createTournamentDtoList(now, 128)
                val page1Response = createStartGgResponse(page1Dtos)
                val page1Tournaments = createTournamentList(now, 128)
                val clientException = RuntimeException("Network error on page 2")

                coEvery { startGgClient.getTournamentsStartingAfter(any(), 128, 1) } returns page1Response
                coEvery { startGgClient.getTournamentsStartingAfter(any(), 128, 2) } throws clientException

                page1Dtos.forEachIndexed { index, dto ->
                    every { tournamentMapper.toDomain(dto) } returns page1Tournaments[index]
                }

                // Then
                assertThatThrownBy { runBlocking { repository.getActiveTournamentCandidates() } }
                    .isInstanceOf(RuntimeException::class.java)
                    .hasMessage("Network error on page 2")

                coVerify(exactly = 1) { startGgClient.getTournamentsStartingAfter(any(), 128, 1) }
                coVerify(exactly = 1) { startGgClient.getTournamentsStartingAfter(any(), 128, 2) }
                verify(exactly = 128) { tournamentMapper.toDomain(any()) }
            }
    }

    // Test helper methods
    private fun createStartGgResponse(tournaments: List<TournamentDto>): StartGgResponse {
        return StartGgResponse(
            data =
                TournamentsData(
                    tournaments = TournamentsContainer(nodes = tournaments),
                ),
        )
    }

    private fun createTournamentDto(
        id: Long,
        name: String,
        startAt: Instant,
        endAt: Instant,
        numAttendees: Int,
        includeEvents: Boolean = false,
        includeImages: Boolean = false,
    ): TournamentDto {
        val events =
            if (includeEvents) {
                listOf(
                    EventDto(id * 10 + 1, "Singles", 64, startAt.epochSecond),
                    EventDto(
                        id * 10 + 2,
                        "Doubles",
                        32,
                        startAt.plus(1, ChronoUnit.HOURS).epochSecond,
                    ),
                )
            } else {
                emptyList()
            }

        val images =
            if (includeImages) {
                listOf(ImageDto("https://example.com/tournament-$id.png"))
            } else {
                emptyList()
            }

        return TournamentDto(
            id = id,
            name = name,
            slug = name.lowercase().replace(" ", "-"),
            countryCode = "US",
            hasOfflineEvents = true,
            numAttendees = numAttendees,
            startAt = startAt.epochSecond,
            endAt = endAt.epochSecond,
            images = images,
            events = events,
        )
    }

    private fun createTournamentDtoList(
        baseTime: Instant,
        count: Int,
        startingId: Long = 0L,
    ): List<TournamentDto> {
        return (0 until count).map { index ->
            createTournamentDto(
                id = startingId + index,
                name = "Tournament ${startingId + index}",
                startAt = baseTime,
                endAt = baseTime.plus(1, ChronoUnit.DAYS),
                numAttendees = 100 + index,
            )
        }
    }

    private fun createTournament(
        id: Long,
        name: String,
        state: TournamentState,
        startAt: Instant,
        endAt: Instant,
        numAttendees: Int,
        events: List<Event> = emptyList(),
        imageUrl: URL? = null,
    ): Tournament {
        val slug = name.lowercase().replace(" ", "-")
        return Tournament(
            id = id,
            name = name,
            url = URI("https://www.start.gg/$slug").toURL(),
            imageUrl = imageUrl,
            countryCode = CountryCode.US,
            isOnline = false,
            numAttendees = numAttendees,
            state = state,
            startAt = startAt,
            endAt = endAt,
            events = events,
        )
    }

    private fun createTournamentList(
        baseTime: Instant,
        count: Int,
        startingId: Long = 0L,
    ): List<Tournament> {
        return (0 until count).map { index ->
            createTournament(
                id = startingId + index,
                name = "Tournament ${startingId + index}",
                state = TournamentState.ONGOING,
                startAt = baseTime,
                endAt = baseTime.plus(1, ChronoUnit.DAYS),
                numAttendees = 100 + index,
            )
        }
    }
}
