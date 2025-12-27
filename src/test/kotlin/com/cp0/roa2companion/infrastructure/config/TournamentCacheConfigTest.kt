package com.cp0.roa2companion.infrastructure.config

import com.cp0.roa2companion.domain.entity.Event
import com.cp0.roa2companion.domain.entity.Tournament
import com.cp0.roa2companion.domain.entity.TournamentState
import com.cp0.roa2companion.domain.repository.TournamentRepository
import com.cp0.roa2companion.infrastructure.config.properties.AppProperties
import com.cp0.roa2companion.infrastructure.config.properties.CacheProperties
import com.cp0.roa2companion.infrastructure.config.properties.StartGgProperties
import com.cp0.roa2companion.infrastructure.repository.TournamentCacheKey
import com.neovisionaries.i18n.CountryCode
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.mockk
import kotlinx.coroutines.delay
import kotlinx.coroutines.runBlocking
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNotNull
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.DisplayName
import org.junit.jupiter.api.Nested
import org.junit.jupiter.api.Test
import java.time.Duration
import java.time.Instant

class TournamentCacheConfigTest {
    private lateinit var tournamentRepository: TournamentRepository
    private lateinit var appProperties: AppProperties
    private lateinit var config: TournamentCacheConfig

    private val mockTournaments =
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
                events =
                    listOf(
                        Event(
                            id = 1L,
                            name = "Test Event",
                            numEntrants = 50,
                            startAt = Instant.now(),
                        ),
                    ),
            ),
        )

    @BeforeEach
    fun setUp() {
        tournamentRepository = mockk()
        appProperties =
            AppProperties(
                startgg = mockk<StartGgProperties>(),
                cache =
                    CacheProperties(
                        // Short TTL for testing
                        ttl = Duration.ofSeconds(2),
                        maxSize = 10,
                        recordStats = true,
                    ),
            )
        config = TournamentCacheConfig(appProperties)
    }

    @Nested
    @DisplayName("Cache Creation")
    inner class CacheCreation {
        @Test
        fun `should create cache with configured properties`() {
            // When
            val cache = config.tournamentCache(tournamentRepository)

            // Then
            assertNotNull(cache)
        }

        @Test
        fun `should use TTL from app properties`() =
            runBlocking {
                // Given
                coEvery { tournamentRepository.getActiveTournamentCandidates() } returns mockTournaments

                val cache = config.tournamentCache(tournamentRepository)

                // When - Initial load
                cache.get(TournamentCacheKey.ACTIVE_TOURNAMENTS_CANDIDATES).get()

                // Then - Should call repository once
                coVerify(exactly = 1) { tournamentRepository.getActiveTournamentCandidates() }

                // When - Wait for TTL to expire
                delay(2500) // Wait longer than TTL (2s)
                cache.get(TournamentCacheKey.ACTIVE_TOURNAMENTS_CANDIDATES).get()

                // Give refresh time to complete
                delay(100)

                // Then - Should have triggered refresh (total 2 calls)
                coVerify(atLeast = 2) { tournamentRepository.getActiveTournamentCandidates() }
            }
    }

    @Nested
    @DisplayName("Cache Loading")
    inner class CacheLoading {
        @Test
        fun `should load data from repository on first access`() =
            runBlocking {
                // Given
                coEvery { tournamentRepository.getActiveTournamentCandidates() } returns mockTournaments

                val cache = config.tournamentCache(tournamentRepository)

                // When
                val result = cache.get(TournamentCacheKey.ACTIVE_TOURNAMENTS_CANDIDATES).get()

                // Then
                assertEquals(mockTournaments, result)
                coVerify(exactly = 1) { tournamentRepository.getActiveTournamentCandidates() }
            }

        @Test
        fun `should return cached data on subsequent accesses`() =
            runBlocking {
                // Given
                coEvery { tournamentRepository.getActiveTournamentCandidates() } returns mockTournaments

                val cache = config.tournamentCache(tournamentRepository)

                // When - Multiple accesses
                val result1 = cache.get(TournamentCacheKey.ACTIVE_TOURNAMENTS_CANDIDATES).get()
                val result2 = cache.get(TournamentCacheKey.ACTIVE_TOURNAMENTS_CANDIDATES).get()
                val result3 = cache.get(TournamentCacheKey.ACTIVE_TOURNAMENTS_CANDIDATES).get()

                // Then - Same data, only one repository call
                assertEquals(mockTournaments, result1)
                assertEquals(mockTournaments, result2)
                assertEquals(mockTournaments, result3)
                coVerify(exactly = 1) { tournamentRepository.getActiveTournamentCandidates() }
            }

        @Test
        fun `should handle empty list from repository`() =
            runBlocking {
                // Given
                coEvery { tournamentRepository.getActiveTournamentCandidates() } returns emptyList()

                val cache = config.tournamentCache(tournamentRepository)

                // When
                val result = cache.get(TournamentCacheKey.ACTIVE_TOURNAMENTS_CANDIDATES).get()

                // Then
                assertEquals(emptyList<Tournament>(), result)
                coVerify(exactly = 1) { tournamentRepository.getActiveTournamentCandidates() }
            }
    }

    @Nested
    @DisplayName("Cache Refresh")
    inner class CacheRefresh {
        @Test
        fun `should refresh cache after TTL expires`() =
            runBlocking {
                // Given
                val firstBatch = mockTournaments
                val secondBatch =
                    listOf(
                        mockTournaments[0].copy(
                            name = "Updated Tournament",
                            numAttendees = 200,
                        ),
                    )

                coEvery { tournamentRepository.getActiveTournamentCandidates() } returnsMany
                    listOf(
                        firstBatch,
                        secondBatch,
                    )

                val cache = config.tournamentCache(tournamentRepository)

                // When - Initial load
                val initialResult = cache.get(TournamentCacheKey.ACTIVE_TOURNAMENTS_CANDIDATES).get()
                assertEquals("Test Tournament", initialResult[0].name)
                assertEquals(100, initialResult[0].numAttendees)

                // Wait for TTL to expire and trigger refresh
                delay(2500)

                // Access again to trigger refresh check
                cache.get(TournamentCacheKey.ACTIVE_TOURNAMENTS_CANDIDATES).get()

                // Give the background refresh time to complete
                delay(100)

                // Then - Should get updated data
                val refreshedResult = cache.get(TournamentCacheKey.ACTIVE_TOURNAMENTS_CANDIDATES).get()
                assertEquals("Updated Tournament", refreshedResult[0].name)
                assertEquals(200, refreshedResult[0].numAttendees)
            }

        @Test
        fun `should serve stale data while refreshing`() =
            runBlocking {
                // Given
                coEvery { tournamentRepository.getActiveTournamentCandidates() } coAnswers {
                    // Simulate slow refresh
                    delay(500)
                    mockTournaments
                }

                val cache = config.tournamentCache(tournamentRepository)

                // When - Initial load
                cache.get(TournamentCacheKey.ACTIVE_TOURNAMENTS_CANDIDATES).get()

                // Wait for refresh to be needed
                delay(2100)

                // Then - Should return stale data immediately, not wait for refresh
                val startTime = System.currentTimeMillis()
                val result = cache.get(TournamentCacheKey.ACTIVE_TOURNAMENTS_CANDIDATES).get()
                val duration = System.currentTimeMillis() - startTime

                assertEquals(mockTournaments, result)
                // Should be fast (< 100ms), not wait for 500ms refresh
                assert(duration < 100) { "Expected fast response (stale data), but took ${duration}ms" }
            }
    }

    @Nested
    @DisplayName("Error Handling")
    inner class ErrorHandling {
        @Test
        fun `should propagate repository exceptions`() =
            runBlocking {
                // Given
                coEvery { tournamentRepository.getActiveTournamentCandidates() } throws
                    RuntimeException("API Error")

                val cache = config.tournamentCache(tournamentRepository)

                // When
                try {
                    cache.get(TournamentCacheKey.ACTIVE_TOURNAMENTS_CANDIDATES).get()
                    throw AssertionError("Expected exception to be thrown")
                } catch (e: Exception) {
                    // Then
                    assertEquals("API Error", e.cause?.message)
                }
            }
    }

    @Nested
    @DisplayName("Cache Statistics")
    inner class CacheStatistics {
        @Test
        fun `should record cache statistics when enabled`() =
            runBlocking {
                // Given
                coEvery { tournamentRepository.getActiveTournamentCandidates() } returns mockTournaments

                val cache = config.tournamentCache(tournamentRepository)

                // When
                cache.get(TournamentCacheKey.ACTIVE_TOURNAMENTS_CANDIDATES).get()
                cache.get(TournamentCacheKey.ACTIVE_TOURNAMENTS_CANDIDATES).get()

                // Then
                val stats = cache.synchronous().asMap()
                assertNotNull(stats)
                assertEquals(1, stats.size) // One cache entry
            }
    }

    @Nested
    @DisplayName("Cache Warmer")
    inner class CacheWarmerTests {
        @Test
        fun `should warm cache on startup`() =
            runBlocking {
                // Given
                coEvery { tournamentRepository.getActiveTournamentCandidates() } returns mockTournaments

                val cache = config.tournamentCache(tournamentRepository)
                val warmer = TournamentCacheConfig.CacheWarmer(cache)

                // When
                warmer.warmCache()

                // Give async load time to complete
                delay(100)

                // Then - Cache should be populated
                coVerify(atLeast = 1) { tournamentRepository.getActiveTournamentCandidates() }
            }
    }
}
