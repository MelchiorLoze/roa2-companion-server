package com.cp0.roa2companion.infrastructure.external.startgg.client

import com.cp0.roa2companion.infrastructure.config.properties.AppProperties
import com.cp0.roa2companion.infrastructure.external.startgg.dto.StartGgResponse
import org.slf4j.LoggerFactory
import org.springframework.stereotype.Component
import org.springframework.web.reactive.function.client.WebClient
import org.springframework.web.reactive.function.client.awaitBody
import java.time.Instant
import java.time.temporal.ChronoUnit

private const val START_GG_GAME_ID = 53945L // Rivals of Aether II
private const val MAX_PER_PAGE = 512 // start.gg limit

/**
 * Client for communicating with start.gg GraphQL API Uses configuration properties for flexible API
 * settings
 */
@Component
class StartGgClient(
    private val webClient: WebClient,
    private val appProperties: AppProperties,
) {
    private val logger = LoggerFactory.getLogger(StartGgClient::class.java)

    init {
        val token = appProperties.startgg.api.token
        require(token.isNotBlank()) {
            "StartGG API token is not set. Please set the APP_START_GG_API_TOKEN environment variable."
        }
    }

    suspend fun getActiveTournaments(
        perPage: Int,
        page: Int = 1,
    ): StartGgResponse {
        require(perPage in 1..MAX_PER_PAGE) { "perPage must be between 1 and $MAX_PER_PAGE" }
        require(page > 0) { "page must be positive" }

        val apiConfig = appProperties.startgg.api

        val todayMinusOneWeekInSeconds =
            Instant.now().minus(7, ChronoUnit.DAYS).truncatedTo(ChronoUnit.MINUTES)

        logger.info(
            "Fetching tournaments that start after: $todayMinusOneWeekInSeconds, page $page ($perPage per page)",
        )

        val query =
            """
            query ROA2ActiveTournaments {
                tournaments(
                    query: {
                        perPage: $perPage
                        page: $page
                        sortBy: "startAt asc"
                        filter: {
                            videogameIds: [$START_GG_GAME_ID]
                            publiclySearchable: true
                            afterDate: ${todayMinusOneWeekInSeconds.epochSecond}
                        }
                    }
                ) {
                    nodes {
                        id
                        name
                        slug
                        countryCode
                        hasOfflineEvents
                        numAttendees
                        state
                        startAt
                        endAt
                        images(type: "profile") {
                            url
                        }
                        events(filter: { videogameId: [$START_GG_GAME_ID] }) {
                            id
                            name
                            startAt
                            numEntrants
                        }
                    }
                }
            }
            """.trimIndent()

        return webClient
            .post()
            .uri(apiConfig.url)
            .header("Authorization", "Bearer ${apiConfig.token}")
            .bodyValue(mapOf("query" to query))
            .retrieve()
            .awaitBody<StartGgResponse>()
    }
}
