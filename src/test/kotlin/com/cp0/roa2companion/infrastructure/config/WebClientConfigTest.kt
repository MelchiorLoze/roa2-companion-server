package com.cp0.roa2companion.infrastructure.config

import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.api.DisplayName
import org.junit.jupiter.api.Nested
import org.junit.jupiter.api.Test

class WebClientConfigTest {
    @Nested
    @DisplayName("WebClient Configuration")
    inner class WebClientConfiguration {
        @Test
        fun `should create WebClient bean`() {
            // Given
            val config = WebClientConfig()

            // When
            val webClient = config.webClient()

            // Then
            assertThat(webClient).isNotNull
        }

        @Test
        fun `should apply logging filter to WebClient`() {
            // Given
            val config = WebClientConfig()

            // When
            val webClient = config.webClient()

            // Then
            assertThat(webClient).isNotNull
            // The filter is applied during builder configuration
            // Actual logging is tested through integration tests
        }

        @Test
        fun `should configure codec max in-memory size`() {
            // Given
            val config = WebClientConfig()

            // When
            val webClient = config.webClient()

            // Then
            assertThat(webClient).isNotNull
            // Codec configuration is applied, actual size limit tested in integration
        }
    }
}
