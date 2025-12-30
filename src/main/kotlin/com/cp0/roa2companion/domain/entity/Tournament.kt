package com.cp0.roa2companion.domain.entity

import com.fasterxml.jackson.annotation.JsonProperty
import com.fasterxml.jackson.annotation.JsonValue
import com.neovisionaries.i18n.CountryCode
import java.net.URL
import java.time.Instant

/**
 * Tournament domain entity representing a tournament for the roa2 companion app
 */
data class Tournament(
    val id: Long,
    val name: String,
    val url: URL,
    @field:JsonProperty("imageUrl") val imageUrl: URL? = null,
    @field:JsonProperty("countryCode") val countryCode: CountryCode?,
    @field:JsonProperty("isOnline") val isOnline: Boolean,
    @field:JsonProperty("numAttendees") val numAttendees: Int,
    val state: TournamentState,
    @field:JsonProperty("startAt") val startAt: Instant,
    @field:JsonProperty("endAt") val endAt: Instant,
    val events: List<Event>,
)

enum class TournamentState(
    @JsonValue val state: String,
) {
    UPCOMING("upcoming"),
    ONGOING("ongoing"),
    COMPLETED("completed"),
}

data class Event(
    val id: Long,
    val name: String,
    @field:JsonProperty("numEntrants") val numEntrants: Int,
    @field:JsonProperty("startAt") val startAt: Instant,
)
