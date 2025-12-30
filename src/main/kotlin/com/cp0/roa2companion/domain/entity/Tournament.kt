package com.cp0.roa2companion.domain.entity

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
    val imageUrl: URL? = null,
    val countryCode: CountryCode?,
    val isOnline: Boolean,
    val numAttendees: Int,
    val state: TournamentState,
    val startAt: Instant,
    val endAt: Instant,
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
    val numEntrants: Int,
    val startAt: Instant,
)
