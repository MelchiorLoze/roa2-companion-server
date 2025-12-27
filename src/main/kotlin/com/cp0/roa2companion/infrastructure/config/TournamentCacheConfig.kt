package com.cp0.roa2companion.infrastructure.config

import com.cp0.roa2companion.domain.entity.Tournament
import com.cp0.roa2companion.domain.repository.TournamentRepository
import com.cp0.roa2companion.infrastructure.config.properties.AppProperties
import com.cp0.roa2companion.infrastructure.repository.ACTIVE_TOURNAMENTS_CANDIDATES_CACHE_KEY
import com.github.benmanes.caffeine.cache.AsyncLoadingCache
import com.github.benmanes.caffeine.cache.Caffeine
import jakarta.annotation.PostConstruct
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.future.future
import org.slf4j.LoggerFactory
import org.springframework.beans.factory.annotation.Qualifier
import org.springframework.context.annotation.Bean
import org.springframework.context.annotation.Configuration
import org.springframework.context.annotation.Profile
import java.util.concurrent.Executor
import java.util.concurrent.Executors

/**
 * Configuration for tournament caching using Caffeine's refreshAfterWrite.
 * This ensures zero-downtime cache refreshes by serving stale data while loading fresh data in background.
 *
 * Key features:
 * - No expiry: cache never invalidates, only refreshes
 * - Automatic refresh based on configured TTL
 * - Serves stale data during refresh (zero consumer delay)
 * - Concurrent refresh prevention built-in
 */
@Configuration
@Profile("dev", "prod")
class TournamentCacheConfig(
    private val appProperties: AppProperties,
) {
    private val logger = LoggerFactory.getLogger(TournamentCacheConfig::class.java)

    private val executor: Executor =
        Executors.newFixedThreadPool(2) { runnable ->
            Thread(runnable, "tournament-cache-refresh").apply { isDaemon = true }
        }

    @Bean
    fun tournamentCache(
        @Qualifier("tournamentRepositoryImpl") tournamentRepository: TournamentRepository,
    ): AsyncLoadingCache<String, List<Tournament>> {
        val cacheConfig = appProperties.cache
        logger.info("Configuring tournament cache with refresh interval: {}", cacheConfig.ttl)

        return Caffeine.newBuilder()
            .refreshAfterWrite(cacheConfig.ttl)
            .maximumSize(cacheConfig.maxSize)
            .apply {
                if (cacheConfig.recordStats) recordStats()
            }
            .executor(executor)
            .buildAsync { key, _ ->
                logger.info("Loading/refreshing tournament cache for key: {}", key)

                // Use CoroutineScope to properly handle suspend functions
                CoroutineScope(Dispatchers.IO).future {
                    try {
                        val tournaments = tournamentRepository.getActiveTournamentCandidates()
                        logger.info("Successfully loaded {} tournaments into cache", tournaments.size)
                        tournaments
                    } catch (e: Exception) {
                        logger.error("Failed to load tournaments into cache", e)
                        throw e
                    }
                }
            }
    }

    /**
     * Initial cache warming component.
     * Triggers the first cache load on application startup to ensure data is available immediately.
     */
    @Configuration
    @Profile("dev", "prod")
    class CacheWarmer(
        private val tournamentCache: AsyncLoadingCache<String, List<Tournament>>,
    ) {
        private val logger = LoggerFactory.getLogger(CacheWarmer::class.java)

        @PostConstruct
        fun warmCache() {
            logger.info("Warming tournament cache on startup...")
            // Trigger initial load (non-blocking)
            tournamentCache.get(ACTIVE_TOURNAMENTS_CANDIDATES_CACHE_KEY)
            logger.info("Tournament cache warming initiated")
        }
    }
}
