package com.cp0.roa2companion.presentation.controller.v1

import com.cp0.roa2companion.infrastructure.config.BuildInfo
import org.springframework.http.ResponseEntity
import org.springframework.web.bind.annotation.CrossOrigin
import org.springframework.web.bind.annotation.GetMapping
import org.springframework.web.bind.annotation.RequestMapping
import org.springframework.web.bind.annotation.RestController
import java.time.Instant

class HealthResponse(
    val status: String,
    val timestamp: Instant,
    val service: String,
    val version: String,
    val commit: String,
)

/**
 * Health check controller for monitoring application status
 * Returns basic health information about the service
 */
@RestController
@RequestMapping("/api/v1/health")
@CrossOrigin(origins = ["*"])
class HealthController(private val buildInfo: BuildInfo) {
    @GetMapping
    fun health(): ResponseEntity<HealthResponse> {
        return ResponseEntity.ok(
            HealthResponse(
                status = "UP",
                timestamp = Instant.now(),
                service = buildInfo.getApplicationName(),
                version = buildInfo.getVersion(),
                commit = buildInfo.getCommitIdFull(),
            ),
        )
    }
}
