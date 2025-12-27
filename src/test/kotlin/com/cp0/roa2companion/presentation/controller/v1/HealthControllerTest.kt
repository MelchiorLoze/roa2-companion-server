package com.cp0.roa2companion.presentation.controller.v1

import com.cp0.roa2companion.infrastructure.config.BuildInfo
import com.ninjasquad.springmockk.MockkBean
import io.mockk.every
import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.api.Test
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest
import org.springframework.http.MediaType
import org.springframework.test.web.servlet.MockMvc
import org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get
import org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post
import org.springframework.test.web.servlet.result.MockMvcResultMatchers.content
import org.springframework.test.web.servlet.result.MockMvcResultMatchers.header
import org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath
import org.springframework.test.web.servlet.result.MockMvcResultMatchers.status

@WebMvcTest(HealthController::class)
class HealthControllerTest {
    @Autowired private lateinit var mockMvc: MockMvc

    @MockkBean private lateinit var buildInfo: BuildInfo

    @Test
    fun `should return health status with build information`() {
        // Given
        every { buildInfo.getApplicationName() } returns "Test Application"
        every { buildInfo.getVersion() } returns "1.2.3"
        every { buildInfo.getCommitIdFull() } returns "abcd1234567890abcd1234567890abcd12345678"

        // When & Then
        mockMvc.perform(get("/api/v1/health"))
            .andExpect(status().isOk)
            .andExpect(content().contentType(MediaType.APPLICATION_JSON))
            .andExpect(jsonPath("$.status").value("UP"))
            .andExpect(jsonPath("$.service").value("Test Application"))
            .andExpect(jsonPath("$.version").value("1.2.3"))
            .andExpect(jsonPath("$.commit").value("abcd1234567890abcd1234567890abcd12345678"))
            .andExpect(jsonPath("$.timestamp").exists())
            .andExpect(jsonPath("$.timestamp").isString())
    }

    @Test
    fun `should handle unknown build information gracefully`() {
        // Given
        every { buildInfo.getApplicationName() } returns "Unknown App"
        every { buildInfo.getVersion() } returns "unknown"
        every { buildInfo.getCommitIdFull() } returns "unknown"

        // When & Then
        mockMvc.perform(get("/api/v1/health"))
            .andExpect(status().isOk)
            .andExpect(jsonPath("$.status").value("UP"))
            .andExpect(jsonPath("$.service").value("Unknown App"))
            .andExpect(jsonPath("$.version").value("unknown"))
            .andExpect(jsonPath("$.commit").value("unknown"))
    }

    @Test
    fun `should have CORS headers for cross-origin requests`() {
        // Given
        every { buildInfo.getApplicationName() } returns "Test App"
        every { buildInfo.getVersion() } returns "1.0.0"
        every { buildInfo.getCommitIdFull() } returns "abc123"

        // When & Then
        mockMvc.perform(get("/api/v1/health").header("Origin", "http://localhost:3000"))
            .andExpect(status().isOk)
            .andExpect(header().string("Access-Control-Allow-Origin", "*"))
    }

    @Test
    fun `should return health status multiple times with different timestamps`() {
        // Given
        every { buildInfo.getApplicationName() } returns "Test App"
        every { buildInfo.getVersion() } returns "1.0.0"
        every { buildInfo.getCommitIdFull() } returns "abc123"

        // When
        val result1 = mockMvc.perform(get("/api/v1/health")).andExpect(status().isOk).andReturn()

        Thread.sleep(10) // Small delay to ensure different timestamps

        val result2 = mockMvc.perform(get("/api/v1/health")).andExpect(status().isOk).andReturn()

        // Then
        val content1 = result1.response.contentAsString
        val content2 = result2.response.contentAsString

        // Both should have status UP but different timestamps
        assertThat(content1).contains("\"status\":\"UP\"")
        assertThat(content2).contains("\"status\":\"UP\"")
        assertThat(content1).isNotEqualTo(content2)
    }

    @Test
    fun `should return 405 Method Not Allowed for POST request`() {
        // When & Then
        mockMvc.perform(post("/api/v1/health")).andExpect(status().isMethodNotAllowed)
    }

    @Test
    fun `should return consistent service information structure`() {
        // Given
        every { buildInfo.getApplicationName() } returns "roa2-companion"
        every { buildInfo.getVersion() } returns "0.0.1-SNAPSHOT"
        every { buildInfo.getCommitIdFull() } returns "0033cc56168872b8f25b88501c3bd21688cebd6d"

        // When & Then
        mockMvc.perform(get("/api/v1/health"))
            .andExpect(status().isOk)
            .andExpect(jsonPath("$.service").value("roa2-companion"))
            .andExpect(jsonPath("$.version").value("0.0.1-SNAPSHOT"))
            .andExpect(jsonPath("$.commit").value("0033cc56168872b8f25b88501c3bd21688cebd6d"))
            .andExpect(jsonPath("$.status").value("UP"))
            .andExpect(jsonPath("$").value(org.hamcrest.Matchers.hasKey("timestamp")))
    }
}
