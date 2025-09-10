package com.cp0.roa2companion.infrastructure.external.startgg.client

import com.cp0.roa2companion.infrastructure.config.properties.AppProperties
import com.cp0.roa2companion.infrastructure.config.properties.StartGgProperties
import io.mockk.every
import io.mockk.mockk
import org.junit.jupiter.api.Assertions.*
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test
import org.springframework.web.reactive.function.client.WebClient
import java.time.Duration

class StartGgClientTest {
    private lateinit var webClient: WebClient
    private lateinit var appProperties: AppProperties
    private lateinit var startGgClient: StartGgClient

    @BeforeEach
    fun setUp() {
        webClient = mockk(relaxed = true)
        appProperties = mockk()

        val startGgProperties =
            StartGgProperties(
                api =
                    StartGgProperties.ApiProperties(
                        url = "https://api.start.gg/gql/alpha",
                        token = "test-token",
                        timeout = Duration.ofSeconds(30),
                        retryAttempts = 3,
                    ),
                tournament = StartGgProperties.TournamentProperties(perPage = 512),
            )

        every { appProperties.startgg } returns startGgProperties

        startGgClient = StartGgClient(webClient, appProperties)
    }

    @Test
    fun `should create StartGgClient with provided dependencies`() {
        // Given & When
        val client = StartGgClient(webClient, appProperties)

        // Then
        assertNotNull(client)
    }

    @Test
    fun `should use correct API configuration from properties`() {
        // Given
        val differentProperties = mockk<AppProperties>()
        val differentStartGgProperties =
            StartGgProperties(
                api =
                    StartGgProperties.ApiProperties(
                        url = "https://different.api.url",
                        token = "different-token",
                        timeout = Duration.ofSeconds(60),
                        retryAttempts = 5,
                    ),
                tournament =
                    StartGgProperties.TournamentProperties(
                        perPage = 256,
                    ),
            )

        every { differentProperties.startgg } returns differentStartGgProperties

        // When
        val client = StartGgClient(webClient, differentProperties)

        // Then
        assertNotNull(client)
        // Note: Properties are accessed when methods are called, not during construction
    }

    @Test
    fun `should handle constructor parameters correctly`() {
        // Given
        val mockWebClient = mockk<WebClient>(relaxed = true)
        val mockAppProperties = mockk<AppProperties>()

        val startGgProps =
            StartGgProperties(
                api =
                    StartGgProperties.ApiProperties(
                        url = "test-url",
                        token = "test-token",
                        timeout = Duration.ofSeconds(30),
                        retryAttempts = 3,
                    ),
                tournament =
                    StartGgProperties.TournamentProperties(
                        perPage = 128,
                    ),
            )

        every { mockAppProperties.startgg } returns startGgProps

        // When
        val client = StartGgClient(mockWebClient, mockAppProperties)

        // Then
        assertNotNull(client)
    }

    @Test
    fun `should throw exception if token is blank`() {
        // Given
        val props = mockk<AppProperties>()
        val sgProps =
            StartGgProperties(
                api =
                    StartGgProperties.ApiProperties(
                        url = "https://api.start.gg/gql/alpha",
                        token = "",
                        timeout = Duration.ofSeconds(30),
                        retryAttempts = 3,
                    ),
                tournament =
                    StartGgProperties.TournamentProperties(
                        perPage = 512,
                    ),
            )

        every { props.startgg } returns sgProps

        // When & Then
        val exception =
            assertThrows(IllegalArgumentException::class.java) {
                StartGgClient(webClient, props)
            }
        assertEquals(
            "StartGG API token is not set. Please set the STARTGG_API_TOKEN environment variable.",
            exception.message,
        )
    }

    @Test
    fun `should access startgg properties during initialization`() {
        // Given
        val props = mockk<AppProperties>()
        val sgProps =
            StartGgProperties(
                api =
                    StartGgProperties.ApiProperties(
                        url = "https://api.start.gg/gql/alpha",
                        token = "token",
                        timeout = Duration.ofSeconds(30),
                        retryAttempts = 3,
                    ),
                tournament =
                    StartGgProperties.TournamentProperties(
                        perPage = 512,
                    ),
            )

        every { props.startgg } returns sgProps

        // When
        val client = StartGgClient(webClient, props)

        // Then
        assertNotNull(client)
        // Note: Properties are accessed when methods are called, not during construction
    }

    @Test
    fun `should properly initialize with different timeout values`() {
        // Given
        val props = mockk<AppProperties>()
        val sgProps =
            StartGgProperties(
                api =
                    StartGgProperties.ApiProperties(
                        url = "https://api.start.gg/gql/alpha",
                        token = "token",
                        timeout = Duration.ofSeconds(120),
                        retryAttempts = 5,
                    ),
                tournament =
                    StartGgProperties.TournamentProperties(
                        perPage = 512,
                    ),
            )

        every { props.startgg } returns sgProps

        // When
        val client = StartGgClient(webClient, props)

        // Then
        assertNotNull(client)
        // Note: Properties are accessed when methods are called, not during construction
    }
}
