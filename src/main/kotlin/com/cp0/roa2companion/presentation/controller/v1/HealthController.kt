package com.cp0.roa2companion.presentation.controller.v1

import com.cp0.roa2companion.infrastructure.config.BuildInfo
import org.springframework.web.bind.annotation.CrossOrigin
import org.springframework.web.bind.annotation.GetMapping
import org.springframework.web.bind.annotation.RequestMapping
import org.springframework.web.bind.annotation.RestController
import java.time.Instant

/**
 * Health check controller for monitoring application status Returns basic health information about
 * the service
 */
@RestController
@RequestMapping("/api/v1/health")
@CrossOrigin(origins = ["*"])
class HealthController(private val buildInfo: BuildInfo) {
    @GetMapping
    fun health(): Map<String, Any> {
        return mapOf(
            "status" to "UP",
            "timestamp" to Instant.now(),
            "service" to buildInfo.getApplicationName(),
            "version" to buildInfo.getVersion(),
            "commit" to buildInfo.getCommitIdFull(),
        )
    }
}
