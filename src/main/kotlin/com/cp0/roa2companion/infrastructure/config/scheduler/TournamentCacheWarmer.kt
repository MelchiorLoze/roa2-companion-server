package com.cp0.roa2companion.infrastructure.config.scheduler

import com.cp0.roa2companion.domain.repository.TournamentRepository
import kotlinx.coroutines.runBlocking
import org.slf4j.LoggerFactory
import org.springframework.cache.CacheManager
import org.springframework.scheduling.annotation.Scheduled
import org.springframework.stereotype.Component

/**
 * Scheduled cache warming service to keep tournament data fresh This ensures data is pre-loaded and
 * external API rate limits are respected
 */
@Component
class TournamentCacheWarmer(
    private val tournamentRepository: TournamentRepository,
    private val cacheManager: CacheManager,
) {
    private val logger = LoggerFactory.getLogger(TournamentCacheWarmer::class.java)

    /**
     * Refresh tournament cache every 15 minutes This will trigger a fresh fetch from external API
     * and populate individual caches
     */
    @Scheduled(fixedRate = 900000) // 15 minutes
    fun warmTournamentCache() {
        try {
            logger.info("Starting tournament cache warming...")

            // Clear existing caches
            cacheManager.getCache("tournaments")?.clear()

            // Trigger fresh fetch (this will populate both caches)
            runBlocking {
                val tournaments = tournamentRepository.getAllTournaments()
                logger.info("Cache warmed with {} tournaments", tournaments.size)
            }
        } catch (e: Exception) {
            logger.error("Failed to warm tournament cache", e)
        }
    }

    /** Initial cache warming on application startup (after 30 seconds delay) */
    @Scheduled(initialDelay = 30000, fixedDelay = Long.MAX_VALUE)
    fun initialCacheWarm() {
        logger.info("Performing initial cache warming...")
        warmTournamentCache()
    }
}
