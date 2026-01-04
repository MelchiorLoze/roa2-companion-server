package com.cp0.roa2companion.infrastructure.config

import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.api.Test

class WebClientConfigTest {
    @Test
    fun `should create WebClient bean`() {
        // Given
        val config = WebClientConfig()

        // When
        val webClient = config.webClient()

        // Then
        assertThat(webClient).isNotNull
    }
}
