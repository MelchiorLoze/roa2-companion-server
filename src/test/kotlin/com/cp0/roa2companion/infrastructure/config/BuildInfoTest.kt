package com.cp0.roa2companion.infrastructure.config

import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.api.Test

class BuildInfoTest {
    @Test
    fun `should return application name from constructor parameter`() {
        // Given
        val applicationName = "test-application"
        val buildInfo = BuildInfo(applicationName)

        // When
        val result = buildInfo.getApplicationName()

        // Then
        assertThat(result).isEqualTo(applicationName)
    }

    @Test
    fun `should return version from git properties when available`() {
        // Given
        val buildInfo = BuildInfo("test-app")

        // When
        val result = buildInfo.getVersion()

        // Then
        assertThat(result).isNotEmpty()
    }

    @Test
    fun `should return commit id from git properties when available`() {
        // Given
        val buildInfo = BuildInfo("test-app")

        // When
        val result = buildInfo.getCommitIdFull()

        // Then
        assertThat(result).isNotEmpty()
    }

    @Test
    fun `should return consistent values on multiple calls`() {
        // Given
        val buildInfo = BuildInfo("test-app")

        // When
        val version1 = buildInfo.getVersion()
        val version2 = buildInfo.getVersion()
        val commit1 = buildInfo.getCommitIdFull()
        val commit2 = buildInfo.getCommitIdFull()

        // Then
        assertThat(version1).isEqualTo(version2)
        assertThat(commit1).isEqualTo(commit2)
    }

    @Test
    fun `should handle application name with special characters`() {
        // Given
        val specialName = "test-app-with-special-chars-123"
        val buildInfo = BuildInfo(specialName)

        // When
        val result = buildInfo.getApplicationName()

        // Then
        assertThat(result).isEqualTo(specialName)
    }
}
