package com.cp0.roa2companion.infrastructure.repository

import com.cp0.roa2companion.domain.entity.Tournament
import com.cp0.roa2companion.domain.repository.TournamentRepository
import com.cp0.roa2companion.infrastructure.config.TournamentCache
import kotlinx.coroutines.future.await
import org.springframework.context.annotation.Primary
import org.springframework.context.annotation.Profile
import org.springframework.stereotype.Repository

enum class TournamentCacheKey(val key: String) {
    ACTIVE_TOURNAMENTS_CANDIDATES("activeTournamentsCandidates"),
}

/**
 * Cached decorator for TournamentRepository.
 * This keeps caching as an infrastructure concern, transparent to the application layer.
 * The cache is managed in TournamentCacheConfig.
 */
@Primary
@Repository
@Profile("dev", "prod")
class CachedTournamentRepository(
    private val tournamentCache: TournamentCache,
) : TournamentRepository {
    /**
     * Returns cached tournament data.
     * If cache is being refreshed, returns stale data immediately (zero wait time).
     */
    override suspend fun getActiveTournamentCandidates(): List<Tournament> {
        return tournamentCache.get(TournamentCacheKey.ACTIVE_TOURNAMENTS_CANDIDATES).await()
    }
}
