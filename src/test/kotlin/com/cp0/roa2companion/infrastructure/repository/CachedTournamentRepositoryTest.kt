package com.cp0.roa2companion.infrastructure.repository

import com.cp0.roa2companion.domain.entity.Tournament
import com.cp0.roa2companion.domain.entity.TournamentState
import com.github.benmanes.caffeine.cache.AsyncLoadingCache
import com.neovisionaries.i18n.CountryCode
import io.mockk.coEvery
import io.mockk.mockk
import kotlinx.coroutines.runBlocking
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test
import java.time.Instant
import java.util.concurrent.CompletableFuture

class CachedTournamentRepositoryTest {
    private lateinit var tournamentCache: AsyncLoadingCache<String, List<Tournament>>
    private lateinit var cachedRepository: CachedTournamentRepository

    @BeforeEach
    fun setup() {
        tournamentCache = mockk()
        cachedRepository = CachedTournamentRepository(tournamentCache)
    }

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

            coEvery { tournamentCache.get(ACTIVE_TOURNAMENTS_CANDIDATES_CACHE_KEY) } returns
                CompletableFuture.completedFuture(expectedTournaments)

            // When
            val result = cachedRepository.getActiveTournamentCandidates()

            // Then
            assertEquals(expectedTournaments, result)
        }

    @Test
    fun `should return empty list when cache returns empty`() =
        runBlocking {
            // Given
            coEvery { tournamentCache.get(ACTIVE_TOURNAMENTS_CANDIDATES_CACHE_KEY) } returns
                CompletableFuture.completedFuture(emptyList())

            // When
            val result = cachedRepository.getActiveTournamentCandidates()

            // Then
            assertEquals(emptyList<Tournament>(), result)
        }
}
