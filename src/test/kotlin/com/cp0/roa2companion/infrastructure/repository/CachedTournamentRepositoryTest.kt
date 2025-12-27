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
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertThrows
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.DisplayName
import org.junit.jupiter.api.Nested
import org.junit.jupiter.api.Test
import java.net.URL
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
            runBlocking {
                // Given
                val expectedTournaments =
                    listOf(
                        Tournament(
                            id = 1L,
                            name = "Test Tournament",
                            slug = "test-tournament",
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
                assertEquals(expectedTournaments, result)
                coVerify(exactly = 1) { tournamentCache.get(TournamentCacheKey.ACTIVE_TOURNAMENTS_CANDIDATES) }
            }

        @Test
        fun `should return empty list when cache returns empty`() =
            runBlocking {
                // Given
                coEvery { tournamentCache.get(TournamentCacheKey.ACTIVE_TOURNAMENTS_CANDIDATES) } returns
                    CompletableFuture.completedFuture(emptyList())

                // When
                val result = cachedRepository.getActiveTournamentCandidates()

                // Then
                assertEquals(emptyList<Tournament>(), result)
                coVerify(exactly = 1) { tournamentCache.get(TournamentCacheKey.ACTIVE_TOURNAMENTS_CANDIDATES) }
            }

        @Test
        fun `should return multiple tournaments with complete data`() =
            runBlocking {
                // Given
                val now = Instant.now()
                val expectedTournaments =
                    listOf(
                        Tournament(
                            id = 1L,
                            name = "Tournament 1",
                            slug = "tournament-1",
                            imageUrl = URL("https://example.com/image1.png"),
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
                            slug = "tournament-2",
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
                assertEquals(2, result.size)
                assertEquals(expectedTournaments, result)

                // Verify first tournament
                assertEquals(1L, result[0].id)
                assertEquals("Tournament 1", result[0].name)
                assertEquals(CountryCode.US, result[0].countryCode)
                assertEquals(false, result[0].isOnline)
                assertEquals(1, result[0].events.size)

                // Verify second tournament
                assertEquals(2L, result[1].id)
                assertEquals("Tournament 2", result[1].name)
                assertEquals(CountryCode.JP, result[1].countryCode)
                assertEquals(true, result[1].isOnline)

                coVerify(exactly = 1) { tournamentCache.get(TournamentCacheKey.ACTIVE_TOURNAMENTS_CANDIDATES) }
            }

        @Test
        fun `should use correct cache key`() =
            runBlocking {
                // Given
                val tournaments = emptyList<Tournament>()
                coEvery { tournamentCache.get(TournamentCacheKey.ACTIVE_TOURNAMENTS_CANDIDATES) } returns
                    CompletableFuture.completedFuture(tournaments)

                // When
                cachedRepository.getActiveTournamentCandidates()

                // Then - Verify the exact cache key was used
                coVerify(exactly = 1) { tournamentCache.get(TournamentCacheKey.ACTIVE_TOURNAMENTS_CANDIDATES) }
            }

        @Test
        fun `should propagate exceptions from cache`() =
            runBlocking {
                // Given
                val exception = RuntimeException("Cache error")
                coEvery { tournamentCache.get(TournamentCacheKey.ACTIVE_TOURNAMENTS_CANDIDATES) } throws exception

                // When/Then
                val thrown =
                    assertThrows(RuntimeException::class.java) {
                        runBlocking { cachedRepository.getActiveTournamentCandidates() }
                    }

                assertEquals("Cache error", thrown.message)
                coVerify(exactly = 1) { tournamentCache.get(TournamentCacheKey.ACTIVE_TOURNAMENTS_CANDIDATES) }
            }

        @Test
        fun `should handle failed CompletableFuture from cache`() =
            runBlocking {
                // Given
                val exception = RuntimeException("Cache load failed")
                val failedFuture = CompletableFuture<List<Tournament>>()
                failedFuture.completeExceptionally(exception)

                coEvery { tournamentCache.get(TournamentCacheKey.ACTIVE_TOURNAMENTS_CANDIDATES) } returns failedFuture

                // When/Then
                val thrown =
                    assertThrows(RuntimeException::class.java) {
                        runBlocking { cachedRepository.getActiveTournamentCandidates() }
                    }

                assertEquals("Cache load failed", thrown.message)
            }
    }

    @Nested
    @DisplayName("Cache Integration")
    inner class CacheIntegration {
        @Test
        fun `should await CompletableFuture from cache`() =
            runBlocking {
                // Given
                val tournaments =
                    listOf(
                        Tournament(
                            id = 1L,
                            name = "Test",
                            slug = "test",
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

                // Create a future that completes after a delay (simulating async cache load)
                val future =
                    CompletableFuture.supplyAsync {
                        Thread.sleep(10) // Small delay
                        tournaments
                    }

                coEvery { tournamentCache.get(TournamentCacheKey.ACTIVE_TOURNAMENTS_CANDIDATES) } returns future

                // When
                val result = cachedRepository.getActiveTournamentCandidates()

                // Then - Should have waited for the future and returned the result
                assertEquals(tournaments, result)
            }
    }
}
