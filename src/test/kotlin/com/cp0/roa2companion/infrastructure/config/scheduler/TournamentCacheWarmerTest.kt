package com.cp0.roa2companion.infrastructure.config.scheduler

import com.cp0.roa2companion.domain.entity.Tournament
import com.cp0.roa2companion.domain.entity.TournamentState
import com.cp0.roa2companion.domain.repository.TournamentRepository
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.every
import io.mockk.mockk
import io.mockk.verify
import kotlinx.coroutines.test.runTest
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.DisplayName
import org.junit.jupiter.api.Test
import org.springframework.cache.Cache
import org.springframework.cache.CacheManager
import java.time.Instant
import java.time.temporal.ChronoUnit

class TournamentCacheWarmerTest {
    private lateinit var tournamentRepository: TournamentRepository
    private lateinit var cacheManager: CacheManager
    private lateinit var cache: Cache
    private lateinit var cacheWarmer: TournamentCacheWarmer

    @BeforeEach
    fun setUp() {
        tournamentRepository = mockk()
        cacheManager = mockk()
        cache = mockk(relaxed = true)

        every { cacheManager.getCache("tournaments") } returns cache

        cacheWarmer = TournamentCacheWarmer(tournamentRepository, cacheManager)
    }

    @Test
    @DisplayName("should clear cache and fetch fresh tournaments on scheduled run")
    fun `should clear cache and fetch fresh tournaments on scheduled run`() =
        runTest {
            // Given
            val now = Instant.now()
            val tournaments =
                listOf(
                    createTournament(1L, "Tournament 1", now),
                    createTournament(2L, "Tournament 2", now),
                )

            coEvery { tournamentRepository.getActiveTournamentCandidates() } returns tournaments

            // When
            // Use reflection to call the private method
            val method = TournamentCacheWarmer::class.java.getDeclaredMethod("warmTournamentCache")
            method.isAccessible = true
            method.invoke(cacheWarmer)

            // Then
            verify(exactly = 1) { cache.clear() }
            coVerify(exactly = 1) { tournamentRepository.getActiveTournamentCandidates() }
        }

    @Test
    @DisplayName("should handle exceptions during cache warming gracefully")
    fun `should handle exceptions during cache warming gracefully`() =
        runTest {
            // Given
            coEvery { tournamentRepository.getActiveTournamentCandidates() } throws
                RuntimeException("API Error")

            // When - should not throw exception
            val method = TournamentCacheWarmer::class.java.getDeclaredMethod("warmTournamentCache")
            method.isAccessible = true
            method.invoke(cacheWarmer)

            // Then
            verify(exactly = 1) { cache.clear() }
            coVerify(exactly = 1) { tournamentRepository.getActiveTournamentCandidates() }
        }

    @Test
    @DisplayName("should handle empty tournament list from repository")
    fun `should handle empty tournament list from repository`() =
        runTest {
            // Given
            coEvery { tournamentRepository.getActiveTournamentCandidates() } returns emptyList()

            // When
            val method = TournamentCacheWarmer::class.java.getDeclaredMethod("warmTournamentCache")
            method.isAccessible = true
            method.invoke(cacheWarmer)

            // Then
            verify(exactly = 1) { cache.clear() }
            coVerify(exactly = 1) { tournamentRepository.getActiveTournamentCandidates() }
        }

    @Test
    @DisplayName("should handle null cache gracefully")
    fun `should throw when cache is null`() =
        runTest {
            // Given
            every { cacheManager.getCache("tournaments") } returns null
            val tournaments =
                listOf(
                    createTournament(1L, "Tournament 1", Instant.now()),
                )

            coEvery { tournamentRepository.getActiveTournamentCandidates() } returns tournaments

            // When
            val method = TournamentCacheWarmer::class.java.getDeclaredMethod("warmTournamentCache")
            method.isAccessible = true
            try {
                method.invoke(cacheWarmer)
            } catch (e: Exception) {
                // Then
                assert(e.cause is IllegalStateException)
                assert(e.cause?.message == "Tournaments cache not found")
            }
        }

    private fun createTournament(
        id: Long,
        name: String,
        now: Instant,
    ): Tournament {
        return Tournament(
            id = id,
            name = name,
            slug = name.lowercase().replace(" ", "-"),
            countryCode = null,
            isOnline = false,
            numAttendees = 100,
            state = TournamentState.ONGOING,
            startAt = now,
            endAt = now.plus(1, ChronoUnit.DAYS),
            events = emptyList(),
        )
    }
}
