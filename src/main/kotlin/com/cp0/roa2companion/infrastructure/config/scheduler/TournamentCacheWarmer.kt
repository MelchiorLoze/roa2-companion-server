package com.cp0.roa2companion.infrastructure.config.scheduler

import com.cp0.roa2companion.domain.repository.TournamentRepository
import kotlinx.coroutines.runBlocking
import org.slf4j.LoggerFactory
import org.springframework.cache.CacheManager
import org.springframework.cache.get
import org.springframework.context.annotation.Profile
import org.springframework.scheduling.annotation.Scheduled
import org.springframework.stereotype.Component

private const val REFRESH_RATE = 3 * 60 * 60 * 1000L // 3 hours in milliseconds

/**
 * Scheduled cache warming service to keep tournament data fresh
 * This ensures data is pre-loaded and external API rate limits are respected
 */
@Profile("dev", "prod")
@Component
class TournamentCacheWarmer(
    private val tournamentRepository: TournamentRepository,
    private val cacheManager: CacheManager,
) {
    private val logger = LoggerFactory.getLogger(TournamentCacheWarmer::class.java)

    /**
     * Refresh tournament cache every 3 hours
     * This will trigger a fresh fetch from external API and populate the cache
     */
    @Scheduled(fixedRate = REFRESH_RATE)
    private fun warmTournamentCache() {
        try {
            logger.info("Starting tournament cache warming...")

            // Clear existing caches
            cacheManager.getCache("activeTournamentCandidates")?.clear()

            // Trigger fresh fetch (this will repopulate the cache)
            runBlocking {
                val tournaments = tournamentRepository.getActiveTournamentCandidates()
                logger.info("Cache warmed with {} tournaments", tournaments.size)
            }
        } catch (e: Exception) {
            logger.error("Failed to warm tournaments cache", e)
        }
    }
}
