package com.cp0.roa2companion.infrastructure.config

import org.springframework.beans.factory.annotation.Value
import org.springframework.stereotype.Component
import java.util.Properties

/**
 * Build information service that provides access to version and Git commit details
 */
@Component
class BuildInfo(
    @param:Value("\${spring.application.name:roa2-companion}") private val applicationName: String,
) {
    private val gitProperties: Properties by lazy { loadGitProperties() }

    fun getVersion(): String {
        return gitProperties.getProperty("git.build.version") ?: "unknown"
    }

    fun getCommitIdFull(): String {
        return gitProperties.getProperty("git.commit.id.full") ?: "unknown"
    }

    fun getApplicationName(): String {
        return applicationName
    }

    private fun loadGitProperties(): Properties {
        val properties = Properties()
        try {
            val inputStream = this::class.java.classLoader.getResourceAsStream("git.properties")
            inputStream?.use { stream -> properties.load(stream) }
        } catch (e: Exception) {
            // Git properties file not found or couldn't be loaded
        }
        return properties
    }
}
