package com.cp0.roa2companion.infrastructure.external.startgg.client

import com.cp0.roa2companion.infrastructure.config.properties.AppProperties
import com.cp0.roa2companion.infrastructure.external.startgg.dto.StartGgResponse
import org.springframework.stereotype.Component
import org.springframework.web.reactive.function.client.WebClient
import org.springframework.web.reactive.function.client.awaitBody

private const val START_GG_GAME_ID = 53945L // Rivals of Aether II

/**
 * Client for communicating with start.gg GraphQL API Uses configuration properties for flexible API
 * settings
 */
@Component
class StartGgClient(
    private val webClient: WebClient,
    private val appProperties: AppProperties,
) {
    init {
        val token = appProperties.startgg.api.token
        require(token.isNotBlank()) {
            "StartGG API token is not set. Please set the STARTGG_API_TOKEN environment variable."
        }
    }

    suspend fun getTournaments(perPage: Int): StartGgResponse {
        val apiConfig = appProperties.startgg.api

        val query =
            """
            query TournamentsByGame(${"$"}perPage: Int!, ${"$"}gameId: ID!) {
                tournaments(
                    query: {
                        perPage: ${"$"}perPage
                        page: 1
                        sortBy: "startAt desc"
                        filter: {
                            videogameIds: [${"$"}gameId]
                            publiclySearchable: true
                        }
                    }
                ) {
                    nodes {
                        id
                        name
                        slug
                        numAttendees
                        state
                        startAt
                        endAt
                        events(filter: { videogameId: [${"$"}gameId] }) {
                            id
                            name
                            startAt
                            isOnline
                            numEntrants
                        }
                    }
                }
            }
            """.trimIndent()

        val requestBody =
            mapOf(
                "query" to query,
                "variables" to
                    mapOf(
                        "perPage" to perPage,
                        "gameId" to START_GG_GAME_ID,
                    ),
            )

        return webClient
            .post()
            .uri(apiConfig.url)
            .header("Authorization", "Bearer ${apiConfig.token}")
            .bodyValue(requestBody)
            .retrieve()
            .awaitBody<StartGgResponse>()
    }
}
