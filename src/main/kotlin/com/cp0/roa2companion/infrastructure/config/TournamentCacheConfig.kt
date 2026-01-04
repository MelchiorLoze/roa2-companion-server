package com.cp0.roa2companion.infrastructure.config

import com.cp0.roa2companion.domain.entity.Tournament
import com.cp0.roa2companion.domain.repository.TournamentRepository
import com.cp0.roa2companion.infrastructure.config.properties.AppProperties
import com.cp0.roa2companion.infrastructure.repository.TournamentCacheKey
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

typealias TournamentCache = AsyncLoadingCache<TournamentCacheKey, List<Tournament>>

/**
 * Configuration for tournament caching using Caffeine's refreshAfterWrite.
 * This ensures zero-downtime cache refreshes by serving stale data while loading fresh data in background.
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
    ): TournamentCache {
        val cacheConfig = appProperties.cache
        logger.info("Configuring tournament cache with refresh interval: {}", cacheConfig.ttl)

        return Caffeine.newBuilder()
            .refreshAfterWrite(cacheConfig.ttl)
            .maximumSize(cacheConfig.maxSize)
            .apply { if (cacheConfig.recordStats) recordStats() }
            .executor(executor)
            .buildAsync { key, _ ->
                logger.info("Loading/refreshing tournament cache for key: {}", key)

                // Use CoroutineScope to properly handle suspend functions in parallel
                CoroutineScope(Dispatchers.IO).future {
                    when (key) {
                        TournamentCacheKey.ACTIVE_TOURNAMENTS_CANDIDATES ->
                            tournamentRepository.getActiveTournamentCandidates()
                        TournamentCacheKey.PAST_TOURNAMENTS_CANDIDATES ->
                            tournamentRepository.getPastTournamentCandidates()
                    }
                }.whenComplete { result, error ->
                    if (error == null) {
                        logger.info("Successfully loaded {} tournaments into cache for key: {}", result.size, key)
                    } else {
                        logger.error("Failed to load tournaments into cache for key: {}", key)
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
        private val tournamentCache: TournamentCache,
    ) {
        private val logger = LoggerFactory.getLogger(CacheWarmer::class.java)

        @PostConstruct
        fun warmCache() {
            logger.info("Warming tournament cache on startup...")
            // Trigger initial load for each cache in parallel (non-blocking)
            TournamentCacheKey.values().forEach { key ->
                tournamentCache.get(key).whenComplete { _, error ->
                    if (error != null) {
                        logger.error("Initial cache warming failed for key: {}, inserting empty list placeholder", key)
                        tournamentCache.synchronous().put(key, emptyList<Tournament>())
                    }
                }
            }
        }
    }
}
