package com.cp0.roa2companion.infrastructure.config.properties

import org.springframework.boot.context.properties.ConfigurationProperties
import org.springframework.boot.context.properties.bind.ConstructorBinding
import java.time.Duration

/**
 * Configuration properties for the application This provides type-safe configuration binding with
 * validation
 */
@ConfigurationProperties(prefix = "app")
data class AppProperties
    @ConstructorBinding
    constructor(
        val startgg: StartGgProperties,
        val cache: CacheProperties,
    )

data class StartGgProperties(
    val api: ApiProperties,
    val tournament: TournamentProperties,
) {
    data class ApiProperties(
        val url: String,
        val token: String,
        val timeout: Duration,
        val retryAttempts: Int,
    )

    data class TournamentProperties(
        val perPage: Int,
    )
}

data class CacheProperties(
    val ttl: Duration,
    val maxSize: Long,
    val recordStats: Boolean,
)
