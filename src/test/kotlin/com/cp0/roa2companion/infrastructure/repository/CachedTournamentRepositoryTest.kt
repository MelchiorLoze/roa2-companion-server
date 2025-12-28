package com.cp0.roa2companion.infrastructure.repository

import com.cp0.roa2companion.domain.entity.Event
import com.cp0.roa2companion.domain.entity.Tournament
import com.cp0.roa2companion.domain.entity.TournamentState
import com.cp0.roa2companion.infrastructure.config.TournamentCache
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
import java.util.concurrent.CompletableFuture

class CachedTournamentRepositoryTest {
    private lateinit var tournamentCache: TournamentCache
    private lateinit var cachedRepository: CachedTournamentRepository

    @BeforeEach
    fun setup() {
        tournamentCache = mockk()
        cachedRepository = CachedTournamentRepository(tournamentCache)
    }

    @Nested
    @DisplayName("getActiveTournamentCandidates")
    inner class GetActiveTournamentCandidates {
        @Test
        fun `should return tournaments from cache`() =
            runTest {
                // Given
                val expectedTournaments =
                    listOf(
                        Tournament(
                            id = 1L,
                            name = "Test Tournament",
                            url = URI("https://www.start.gg/test-tournament").toURL(),
                            imageUrl = null,
                            countryCode = CountryCode.US,
                            isOnline = false,
                            numAttendees = 100,
                            state = TournamentState.ONGOING,
                            startAt = Instant.now(),
                            endAt = Instant.now().plusSeconds(3600),
                            events = emptyList(),
                        ),
                    )

                coEvery { tournamentCache.get(TournamentCacheKey.ACTIVE_TOURNAMENTS_CANDIDATES) } returns
                    CompletableFuture.completedFuture(expectedTournaments)

                // When
                val result = cachedRepository.getActiveTournamentCandidates()

                // Then
                assertThat(result).isEqualTo(expectedTournaments)
                coVerify(exactly = 1) { tournamentCache.get(TournamentCacheKey.ACTIVE_TOURNAMENTS_CANDIDATES) }
            }

        @Test
        fun `should return empty list when cache returns empty`() =
            runTest {
                // Given
                coEvery { tournamentCache.get(TournamentCacheKey.ACTIVE_TOURNAMENTS_CANDIDATES) } returns
                    CompletableFuture.completedFuture(emptyList())

                // When
                val result = cachedRepository.getActiveTournamentCandidates()

                // Then
                assertThat(result).isEmpty()
                coVerify(exactly = 1) { tournamentCache.get(TournamentCacheKey.ACTIVE_TOURNAMENTS_CANDIDATES) }
            }

        @Test
        fun `should return multiple tournaments with complete data`() =
            runTest {
                // Given
                val now = Instant.now()
                val expectedTournaments =
                    listOf(
                        Tournament(
                            id = 1L,
                            name = "Tournament 1",
                            url = URI("https://www.start.gg/tournament-1").toURL(),
                            imageUrl = URI("https://example.com/image1.png").toURL(),
                            countryCode = CountryCode.US,
                            isOnline = false,
                            numAttendees = 150,
                            state = TournamentState.ONGOING,
                            startAt = now,
                            endAt = now.plusSeconds(7200),
                            events =
                                listOf(
                                    Event(
                                        id = 1L,
                                        name = "Singles",
                                        numEntrants = 64,
                                        startAt = now.plusSeconds(3600),
                                    ),
                                ),
                        ),
                        Tournament(
                            id = 2L,
                            name = "Tournament 2",
                            url = URI("https://www.start.gg/tournament-2").toURL(),
                            imageUrl = null,
                            countryCode = CountryCode.JP,
                            isOnline = true,
                            numAttendees = 200,
                            state = TournamentState.UPCOMING,
                            startAt = now.plusSeconds(3600),
                            endAt = now.plusSeconds(10800),
                            events =
                                listOf(
                                    Event(
                                        id = 2L,
                                        name = "Doubles",
                                        numEntrants = 32,
                                        startAt = now.plusSeconds(5400),
                                    ),
                                ),
                        ),
                    )

                coEvery { tournamentCache.get(TournamentCacheKey.ACTIVE_TOURNAMENTS_CANDIDATES) } returns
                    CompletableFuture.completedFuture(expectedTournaments)

                // When
                val result = cachedRepository.getActiveTournamentCandidates()

                // Then
                assertThat(result).hasSize(2)
                assertThat(result).isEqualTo(expectedTournaments)
                assertThat(result[0].id).isEqualTo(1L)
                assertThat(result[0].name).isEqualTo("Tournament 1")
                assertThat(result[0].countryCode).isEqualTo(CountryCode.US)
                assertThat(result[0].isOnline).isFalse()
                assertThat(result[0].events).hasSize(1)
                assertThat(result[1].id).isEqualTo(2L)
                assertThat(result[1].name).isEqualTo("Tournament 2")
                assertThat(result[1].countryCode).isEqualTo(CountryCode.JP)
                assertThat(result[1].isOnline).isTrue()

                coVerify(exactly = 1) { tournamentCache.get(TournamentCacheKey.ACTIVE_TOURNAMENTS_CANDIDATES) }
            }

        @Test
        fun `should use correct cache key`() =
            runTest {
                // Given
                val tournaments = emptyList<Tournament>()
                coEvery { tournamentCache.get(TournamentCacheKey.ACTIVE_TOURNAMENTS_CANDIDATES) } returns
                    CompletableFuture.completedFuture(tournaments)

                // When
                cachedRepository.getActiveTournamentCandidates()

                // Then
                coVerify(exactly = 1) { tournamentCache.get(TournamentCacheKey.ACTIVE_TOURNAMENTS_CANDIDATES) }
            }

        @Test
        fun `should propagate exceptions from cache`() =
            runTest {
                // Given
                val exception = RuntimeException("Cache error")
                coEvery { tournamentCache.get(TournamentCacheKey.ACTIVE_TOURNAMENTS_CANDIDATES) } throws exception

                // Then
                assertThatThrownBy { runBlocking { cachedRepository.getActiveTournamentCandidates() } }
                    .isInstanceOf(RuntimeException::class.java)
                    .hasMessage("Cache error")

                coVerify(exactly = 1) { tournamentCache.get(TournamentCacheKey.ACTIVE_TOURNAMENTS_CANDIDATES) }
            }

        @Test
        fun `should handle failed CompletableFuture from cache`() =
            runTest {
                // Given
                val exception = RuntimeException("Cache load failed")
                val failedFuture = CompletableFuture<List<Tournament>>()
                failedFuture.completeExceptionally(exception)

                coEvery { tournamentCache.get(TournamentCacheKey.ACTIVE_TOURNAMENTS_CANDIDATES) } returns failedFuture

                // Then
                assertThatThrownBy { runBlocking { cachedRepository.getActiveTournamentCandidates() } }
                    .isInstanceOf(RuntimeException::class.java)
                    .hasMessage("Cache load failed")
            }
    }

    @Nested
    @DisplayName("Cache Integration")
    inner class CacheIntegration {
        @Test
        fun `should await CompletableFuture from cache`() =
            runTest {
                // Given
                val tournaments =
                    listOf(
                        Tournament(
                            id = 1L,
                            name = "Test",
                            url = URI("https://www.start.gg/test").toURL(),
                            imageUrl = null,
                            countryCode = null,
                            isOnline = false,
                            numAttendees = 100,
                            state = TournamentState.ONGOING,
                            startAt = Instant.now(),
                            endAt = Instant.now().plusSeconds(3600),
                            events = emptyList(),
                        ),
                    )

                val future =
                    CompletableFuture.supplyAsync {
                        Thread.sleep(10)
                        tournaments
                    }

                coEvery { tournamentCache.get(TournamentCacheKey.ACTIVE_TOURNAMENTS_CANDIDATES) } returns future

                // When
                val result = cachedRepository.getActiveTournamentCandidates()

                // Then
                assertThat(result).isEqualTo(tournaments)
            }
    }
}
