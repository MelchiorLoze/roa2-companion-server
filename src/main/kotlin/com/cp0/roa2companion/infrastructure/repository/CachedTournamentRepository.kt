package com.cp0.roa2companion.infrastructure.repository

import com.cp0.roa2companion.domain.entity.Tournament
import com.cp0.roa2companion.domain.repository.TournamentRepository
import com.github.benmanes.caffeine.cache.AsyncLoadingCache
import kotlinx.coroutines.future.await
import org.springframework.context.annotation.Primary
import org.springframework.context.annotation.Profile
import org.springframework.stereotype.Repository

const val ACTIVE_TOURNAMENTS_CANDIDATES_CACHE_KEY = "activeTournamentsCandidates"

/**
 * Cached decorator for TournamentRepository.
 * This keeps caching as an infrastructure concern, transparent to the application layer.
 *
 * The cache uses refreshAfterWrite strategy:
 * - Serves stale data immediately while refreshing in background
 * - Zero delay for consumers during cache refresh
 * - Automatic refresh every 3 hours
 * - No expiry, data is always available
 */
@Primary
@Repository
@Profile("dev", "prod")
class CachedTournamentRepository(
    private val tournamentCache: AsyncLoadingCache<String, List<Tournament>>,
) : TournamentRepository {
    /**
     * Returns cached tournament data.
     * If cache is being refreshed, returns stale data immediately (zero wait time).
     */
    override suspend fun getActiveTournamentCandidates(): List<Tournament> {
        return tournamentCache.get(ACTIVE_TOURNAMENTS_CANDIDATES_CACHE_KEY).await()
    }
}
