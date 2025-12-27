package com.cp0.roa2companion.infrastructure.config

import com.cp0.roa2companion.infrastructure.config.properties.AppProperties
import com.github.benmanes.caffeine.cache.Caffeine
import org.springframework.cache.CacheManager
import org.springframework.cache.annotation.EnableCaching
import org.springframework.cache.caffeine.CaffeineCacheManager
import org.springframework.context.annotation.Bean
import org.springframework.context.annotation.Configuration

/**
 * Cache configuration for the application
 * Uses configuration properties for flexible cache settings
 */
@Configuration
@EnableCaching
class CacheConfig(
    private val appProperties: AppProperties,
) {
    @Bean
    fun cacheManager(): CacheManager {
        val cacheManager = CaffeineCacheManager("tournaments")
        cacheManager.setCaffeine(caffeineCacheBuilder())
        cacheManager.setAsyncCacheMode(true)
        return cacheManager
    }

    private fun caffeineCacheBuilder(): Caffeine<Any, Any> {
        val cacheConfig = appProperties.cache

        return Caffeine.newBuilder()
            .maximumSize(cacheConfig.maxSize)
            .expireAfterWrite(cacheConfig.ttl)
            .apply {
                if (cacheConfig.recordStats) {
                    recordStats()
                }
            }
    }
}
