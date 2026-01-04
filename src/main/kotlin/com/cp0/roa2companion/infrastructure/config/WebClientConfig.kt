package com.cp0.roa2companion.infrastructure.config

import org.slf4j.LoggerFactory
import org.springframework.context.annotation.Bean
import org.springframework.context.annotation.Configuration
import org.springframework.web.reactive.function.client.ClientResponse
import org.springframework.web.reactive.function.client.ExchangeFilterFunction
import org.springframework.web.reactive.function.client.WebClient
import org.springframework.web.reactive.function.client.bodyToMono
import reactor.core.publisher.Mono

/**
 * Configuration for WebClient used for external API calls
 */
@Configuration
class WebClientConfig {
    private val logger = LoggerFactory.getLogger(WebClientConfig::class.java)

    @Bean
    fun webClient(): WebClient {
        return WebClient.builder()
            .codecs { configurer ->
                configurer.defaultCodecs().maxInMemorySize(1024 * 1024) // 1MB
            }
            .filter(loggingFilter())
            .build()
    }

    /**
     * Filter that logs all HTTP requests and responses, including error response bodies
     */
    private fun loggingFilter(): ExchangeFilterFunction {
        return ExchangeFilterFunction.ofRequestProcessor { request ->
            logger.info("HTTP {} {}", request.method(), request.url())
            Mono.just(request)
        }.andThen(
            ExchangeFilterFunction.ofResponseProcessor { response ->
                logResponse(response)
            },
        )
    }

    private fun logResponse(response: ClientResponse): Mono<ClientResponse> {
        val statusCode = response.statusCode()
        val url = response.request().uri

        return when {
            statusCode.is2xxSuccessful -> {
                logger.info("HTTP {} from {}", statusCode.value(), url)
                Mono.just(response)
            }
            statusCode.is4xxClientError || statusCode.is5xxServerError -> {
                // Read body for error logging, then recreate the response with cached body
                response.bodyToMono<String>().defaultIfEmpty("").flatMap { body ->
                    val errorType = if (statusCode.is4xxClientError) "Client Error" else "Server Error"
                    logger.error(
                        "HTTP {} ({}) from {}: {}",
                        statusCode.value(),
                        errorType,
                        url,
                        // Limit body length to avoid excessive logging
                        body.take(500),
                    )
                    // Recreate response with the body we just read
                    Mono.just(
                        response.mutate()
                            .body(body)
                            .build(),
                    )
                }
            }
            else -> {
                logger.warn("HTTP {} from {}", statusCode.value(), url)
                Mono.just(response)
            }
        }
    }
}
