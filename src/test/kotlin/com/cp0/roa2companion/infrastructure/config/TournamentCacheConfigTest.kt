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
import kotlinx.coroutines.test.runTest
import org.assertj.core.api.Assertions.assertThat
import org.assertj.core.api.Assertions.assertThatThrownBy
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.DisplayName
import org.junit.jupiter.api.Nested
import org.junit.jupiter.api.Test
import java.net.URI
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
                url = URI("https://www.start.gg/test-tournament").toURL(),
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
            assertThat(cache).isNotNull
        }

        @Test
        fun `should use TTL from app properties`() =
            runBlocking {
                // Given
                coEvery { tournamentRepository.getActiveTournamentCandidates() } returns mockTournaments

                val cache = config.tournamentCache(tournamentRepository)

                // When
                cache.get(TournamentCacheKey.ACTIVE_TOURNAMENTS_CANDIDATES).get()

                // Then
                coVerify(exactly = 1) { tournamentRepository.getActiveTournamentCandidates() }

                // When
                delay(2500)
                cache.get(TournamentCacheKey.ACTIVE_TOURNAMENTS_CANDIDATES).get()
                delay(100)

                // Then
                coVerify(atLeast = 2) { tournamentRepository.getActiveTournamentCandidates() }
            }
    }

    @Nested
    @DisplayName("Cache Loading")
    inner class CacheLoading {
        @Test
        fun `should load active tournament data from repository on first access`() =
            runTest {
                // Given
                coEvery { tournamentRepository.getActiveTournamentCandidates() } returns mockTournaments

                val cache = config.tournamentCache(tournamentRepository)

                // When
                val result = cache.get(TournamentCacheKey.ACTIVE_TOURNAMENTS_CANDIDATES).get()

                // Then
                assertThat(result).isEqualTo(mockTournaments)
                coVerify(exactly = 1) { tournamentRepository.getActiveTournamentCandidates() }
            }

        @Test
        fun `should load past tournament data from repository on first access`() =
            runTest {
                // Given
                coEvery { tournamentRepository.getPastTournamentCandidates() } returns mockTournaments

                val cache = config.tournamentCache(tournamentRepository)

                // When
                val result = cache.get(TournamentCacheKey.PAST_TOURNAMENTS_CANDIDATES).get()

                // Then
                assertThat(result).isEqualTo(mockTournaments)
                coVerify(exactly = 1) { tournamentRepository.getPastTournamentCandidates() }
            }

        @Test
        fun `should return cached active tournament data on subsequent accesses`() =
            runTest {
                // Given
                coEvery { tournamentRepository.getActiveTournamentCandidates() } returns mockTournaments

                val cache = config.tournamentCache(tournamentRepository)

                // When
                val result1 = cache.get(TournamentCacheKey.ACTIVE_TOURNAMENTS_CANDIDATES).get()
                val result2 = cache.get(TournamentCacheKey.ACTIVE_TOURNAMENTS_CANDIDATES).get()
                val result3 = cache.get(TournamentCacheKey.ACTIVE_TOURNAMENTS_CANDIDATES).get()

                // Then
                assertThat(result1).isEqualTo(mockTournaments)
                assertThat(result2).isEqualTo(mockTournaments)
                assertThat(result3).isEqualTo(mockTournaments)
                coVerify(exactly = 1) { tournamentRepository.getActiveTournamentCandidates() }
            }

        @Test
        fun `should return cached past tournament data on subsequent accesses`() =
            runTest {
                // Given
                coEvery { tournamentRepository.getPastTournamentCandidates() } returns mockTournaments

                val cache = config.tournamentCache(tournamentRepository)

                // When
                val result1 = cache.get(TournamentCacheKey.PAST_TOURNAMENTS_CANDIDATES).get()
                val result2 = cache.get(TournamentCacheKey.PAST_TOURNAMENTS_CANDIDATES).get()
                val result3 = cache.get(TournamentCacheKey.PAST_TOURNAMENTS_CANDIDATES).get()

                // Then
                assertThat(result1).isEqualTo(mockTournaments)
                assertThat(result2).isEqualTo(mockTournaments)
                assertThat(result3).isEqualTo(mockTournaments)
                coVerify(exactly = 1) { tournamentRepository.getPastTournamentCandidates() }
            }

        @Test
        fun `should handle empty list from repository for active tournaments`() =
            runTest {
                // Given
                coEvery { tournamentRepository.getActiveTournamentCandidates() } returns emptyList()

                val cache = config.tournamentCache(tournamentRepository)

                // When
                val result = cache.get(TournamentCacheKey.ACTIVE_TOURNAMENTS_CANDIDATES).get()

                // Then
                assertThat(result).isEmpty()
                coVerify(exactly = 1) { tournamentRepository.getActiveTournamentCandidates() }
            }

        @Test
        fun `should handle empty list from repository for past tournaments`() =
            runTest {
                // Given
                coEvery { tournamentRepository.getPastTournamentCandidates() } returns emptyList()

                val cache = config.tournamentCache(tournamentRepository)

                // When
                val result = cache.get(TournamentCacheKey.PAST_TOURNAMENTS_CANDIDATES).get()

                // Then
                assertThat(result).isEmpty()
                coVerify(exactly = 1) { tournamentRepository.getPastTournamentCandidates() }
            }

        @Test
        fun `should cache active and past tournaments independently`() =
            runTest {
                // Given
                val activeTournaments = mockTournaments
                val pastTournaments = mockTournaments.map { it.copy(id = it.id + 100) }

                coEvery { tournamentRepository.getActiveTournamentCandidates() } returns activeTournaments
                coEvery { tournamentRepository.getPastTournamentCandidates() } returns pastTournaments

                val cache = config.tournamentCache(tournamentRepository)

                // When
                val activeResult = cache.get(TournamentCacheKey.ACTIVE_TOURNAMENTS_CANDIDATES).get()
                val pastResult = cache.get(TournamentCacheKey.PAST_TOURNAMENTS_CANDIDATES).get()

                // Then
                assertThat(activeResult).isEqualTo(activeTournaments)
                assertThat(pastResult).isEqualTo(pastTournaments)
                assertThat(activeResult).isNotEqualTo(pastResult)
                coVerify(exactly = 1) { tournamentRepository.getActiveTournamentCandidates() }
                coVerify(exactly = 1) { tournamentRepository.getPastTournamentCandidates() }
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
                    listOf(firstBatch, secondBatch)

                val cache = config.tournamentCache(tournamentRepository)

                // When
                val initialResult = cache.get(TournamentCacheKey.ACTIVE_TOURNAMENTS_CANDIDATES).get()
                assertThat(initialResult[0].name).isEqualTo("Test Tournament")
                assertThat(initialResult[0].numAttendees).isEqualTo(100)

                delay(2500)
                cache.get(TournamentCacheKey.ACTIVE_TOURNAMENTS_CANDIDATES).get()
                delay(100)

                // Then
                val refreshedResult = cache.get(TournamentCacheKey.ACTIVE_TOURNAMENTS_CANDIDATES).get()
                assertThat(refreshedResult[0].name).isEqualTo("Updated Tournament")
                assertThat(refreshedResult[0].numAttendees).isEqualTo(200)
            }

        @Test
        fun `should serve stale data while refreshing`() =
            runTest {
                // Given
                coEvery { tournamentRepository.getActiveTournamentCandidates() } coAnswers {
                    delay(500)
                    mockTournaments
                }

                val cache = config.tournamentCache(tournamentRepository)

                // When
                cache.get(TournamentCacheKey.ACTIVE_TOURNAMENTS_CANDIDATES).get()
                delay(2100)

                // Then
                val startTime = System.currentTimeMillis()
                val result = cache.get(TournamentCacheKey.ACTIVE_TOURNAMENTS_CANDIDATES).get()
                val duration = System.currentTimeMillis() - startTime

                assertThat(result).isEqualTo(mockTournaments)
                assertThat(duration).isLessThan(100)
            }
    }

    @Nested
    @DisplayName("Error Handling")
    inner class ErrorHandling {
        @Test
        fun `should propagate repository exceptions on initial load`() =
            runTest {
                // Given
                coEvery { tournamentRepository.getActiveTournamentCandidates() } throws
                    RuntimeException("API Error")

                val cache = config.tournamentCache(tournamentRepository)

                // Then
                assertThatThrownBy {
                    cache.get(TournamentCacheKey.ACTIVE_TOURNAMENTS_CANDIDATES).get()
                }.hasCauseInstanceOf(RuntimeException::class.java)
                    .hasStackTraceContaining("API Error")
            }

        @Test
        fun `should serve stale data when refresh fails`() =
            runBlocking {
                // Given
                val initialData = mockTournaments
                coEvery { tournamentRepository.getActiveTournamentCandidates() } returns initialData

                val cache = config.tournamentCache(tournamentRepository)

                // When - Initial load succeeds
                val initialResult = cache.get(TournamentCacheKey.ACTIVE_TOURNAMENTS_CANDIDATES).get()
                assertThat(initialResult).isEqualTo(initialData)

                // Given - Subsequent refresh fails
                coEvery { tournamentRepository.getActiveTournamentCandidates() } throws
                    RuntimeException("Refresh API Error")

                // Wait for refresh to be triggered
                delay(2500)
                cache.get(TournamentCacheKey.ACTIVE_TOURNAMENTS_CANDIDATES).get()
                delay(100)

                // Then - Should still serve stale data
                val staleResult = cache.get(TournamentCacheKey.ACTIVE_TOURNAMENTS_CANDIDATES).get()
                assertThat(staleResult).isEqualTo(initialData)
            }

        @Test
        fun `should eventually refresh with new data after failed refresh`() =
            runBlocking {
                // Given
                val initialData = mockTournaments
                val updatedData = mockTournaments.map { it.copy(name = "Updated Tournament") }

                coEvery { tournamentRepository.getActiveTournamentCandidates() } returns initialData

                val cache = config.tournamentCache(tournamentRepository)

                // When - Initial load succeeds
                cache.get(TournamentCacheKey.ACTIVE_TOURNAMENTS_CANDIDATES).get()

                // Given - First refresh fails
                coEvery { tournamentRepository.getActiveTournamentCandidates() } throws
                    RuntimeException("Temporary API Error")

                delay(2500)
                cache.get(TournamentCacheKey.ACTIVE_TOURNAMENTS_CANDIDATES).get()
                delay(100)

                // Given - Second refresh succeeds
                coEvery { tournamentRepository.getActiveTournamentCandidates() } returns updatedData

                delay(2500)
                cache.get(TournamentCacheKey.ACTIVE_TOURNAMENTS_CANDIDATES).get()
                delay(100)

                // Then - Should serve updated data
                val finalResult = cache.get(TournamentCacheKey.ACTIVE_TOURNAMENTS_CANDIDATES).get()
                assertThat(finalResult).isEqualTo(updatedData)
                assertThat(finalResult[0].name).isEqualTo("Updated Tournament")
            }
    }

    @Nested
    @DisplayName("Cache Statistics")
    inner class CacheStatistics {
        @Test
        fun `should record cache statistics when enabled`() =
            runTest {
                // Given
                coEvery { tournamentRepository.getActiveTournamentCandidates() } returns mockTournaments

                val cache = config.tournamentCache(tournamentRepository)

                // When
                cache.get(TournamentCacheKey.ACTIVE_TOURNAMENTS_CANDIDATES).get()
                cache.get(TournamentCacheKey.ACTIVE_TOURNAMENTS_CANDIDATES).get()

                // Then
                val stats = cache.synchronous().asMap()
                assertThat(stats).isNotNull
                assertThat(stats).hasSize(1)
            }
    }

    @Nested
    @DisplayName("Cache Warmer")
    inner class CacheWarmerTests {
        @Test
        fun `should warm both active and past tournament caches on startup`() =
            runTest {
                // Given
                coEvery { tournamentRepository.getActiveTournamentCandidates() } returns mockTournaments
                coEvery { tournamentRepository.getPastTournamentCandidates() } returns mockTournaments

                val cache = config.tournamentCache(tournamentRepository)
                val warmer = TournamentCacheConfig.CacheWarmer(cache)

                // When
                warmer.warmCache()
                delay(100)

                // Then
                coVerify(atLeast = 1) { tournamentRepository.getActiveTournamentCandidates() }
                coVerify(atLeast = 1) { tournamentRepository.getPastTournamentCandidates() }
            }

        @Test
        fun `should trigger cache loading for all cache keys`() =
            runTest {
                // Given
                coEvery { tournamentRepository.getActiveTournamentCandidates() } returns mockTournaments
                coEvery { tournamentRepository.getPastTournamentCandidates() } returns mockTournaments

                val cache = config.tournamentCache(tournamentRepository)
                val warmer = TournamentCacheConfig.CacheWarmer(cache)

                // When
                warmer.warmCache()
                // Wait for both futures to complete
                cache.get(TournamentCacheKey.ACTIVE_TOURNAMENTS_CANDIDATES).get()
                cache.get(TournamentCacheKey.PAST_TOURNAMENTS_CANDIDATES).get()

                // Then - Both cache keys should be initialized
                val activeResult = cache.synchronous().getIfPresent(TournamentCacheKey.ACTIVE_TOURNAMENTS_CANDIDATES)
                val pastResult = cache.synchronous().getIfPresent(TournamentCacheKey.PAST_TOURNAMENTS_CANDIDATES)

                assertThat(activeResult).isNotNull
                assertThat(pastResult).isNotNull
            }

        @Test
        fun `should insert empty list placeholder when initial warming fails for active tournaments`() =
            runBlocking {
                // Given
                coEvery { tournamentRepository.getActiveTournamentCandidates() } throws
                    RuntimeException("API Error")
                coEvery { tournamentRepository.getPastTournamentCandidates() } returns mockTournaments

                val cache = config.tournamentCache(tournamentRepository)
                val warmer = TournamentCacheConfig.CacheWarmer(cache)

                // When
                warmer.warmCache()
                // Wait for both futures to complete (including exception handling)
                runCatching { cache.get(TournamentCacheKey.ACTIVE_TOURNAMENTS_CANDIDATES).get() }
                cache.get(TournamentCacheKey.PAST_TOURNAMENTS_CANDIDATES).get()
                // Give time for whenComplete callback to execute and insert empty list
                delay(100)

                // Then
                val activeResult = cache.synchronous().getIfPresent(TournamentCacheKey.ACTIVE_TOURNAMENTS_CANDIDATES)
                val pastResult = cache.synchronous().getIfPresent(TournamentCacheKey.PAST_TOURNAMENTS_CANDIDATES)

                assertThat(activeResult).isNotNull
                assertThat(activeResult).isEmpty()
                assertThat(pastResult).isEqualTo(mockTournaments)
            }

        @Test
        fun `should insert empty list placeholder when initial warming fails for past tournaments`() =
            runBlocking {
                // Given
                coEvery { tournamentRepository.getActiveTournamentCandidates() } returns mockTournaments
                coEvery { tournamentRepository.getPastTournamentCandidates() } throws
                    RuntimeException("API Error")

                val cache = config.tournamentCache(tournamentRepository)
                val warmer = TournamentCacheConfig.CacheWarmer(cache)

                // When
                warmer.warmCache()
                // Wait for both futures to complete (including exception handling)
                cache.get(TournamentCacheKey.ACTIVE_TOURNAMENTS_CANDIDATES).get()
                runCatching { cache.get(TournamentCacheKey.PAST_TOURNAMENTS_CANDIDATES).get() }
                // Give time for whenComplete callback to execute and insert empty list
                delay(100)

                // Then
                val activeResult = cache.synchronous().getIfPresent(TournamentCacheKey.ACTIVE_TOURNAMENTS_CANDIDATES)
                val pastResult = cache.synchronous().getIfPresent(TournamentCacheKey.PAST_TOURNAMENTS_CANDIDATES)

                assertThat(activeResult).isEqualTo(mockTournaments)
                assertThat(pastResult).isNotNull
                assertThat(pastResult).isEmpty()
            }

        @Test
        fun `should insert empty list placeholders when all initial warming operations fail`() =
            runBlocking {
                // Given
                coEvery { tournamentRepository.getActiveTournamentCandidates() } throws
                    RuntimeException("API Error")
                coEvery { tournamentRepository.getPastTournamentCandidates() } throws
                    RuntimeException("API Error")

                val cache = config.tournamentCache(tournamentRepository)
                val warmer = TournamentCacheConfig.CacheWarmer(cache)

                // When
                warmer.warmCache()
                // Wait for both futures to complete (including exception handling)
                runCatching { cache.get(TournamentCacheKey.ACTIVE_TOURNAMENTS_CANDIDATES).get() }
                runCatching { cache.get(TournamentCacheKey.PAST_TOURNAMENTS_CANDIDATES).get() }
                // Give time for whenComplete callbacks to execute and insert empty lists
                delay(100)

                // Then
                val activeResult = cache.synchronous().getIfPresent(TournamentCacheKey.ACTIVE_TOURNAMENTS_CANDIDATES)
                val pastResult = cache.synchronous().getIfPresent(TournamentCacheKey.PAST_TOURNAMENTS_CANDIDATES)

                assertThat(activeResult).isNotNull
                assertThat(activeResult).isEmpty()
                assertThat(pastResult).isNotNull
                assertThat(pastResult).isEmpty()
            }
    }
}
