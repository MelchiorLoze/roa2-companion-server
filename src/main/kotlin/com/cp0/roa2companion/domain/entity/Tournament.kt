package com.cp0.roa2companion.domain.entity

import java.net.URL
import java.time.Instant

/** Tournament domain entity representing a tournament for roa2 companion app */
data class Tournament(
    val id: Long,
    val name: String,
    val slug: String,
    val numAttendees: Int,
    val state: TournamentState,
    val startAt: Instant,
    val endAt: Instant,
    val events: List<Event>,
    val imageUrl: URL? = null,
)

enum class TournamentState {
    UPCOMING,
    ONGOING,
    COMPLETED,
}

data class Event(
    val id: Long,
    val name: String,
    val isOnline: Boolean,
    val numEntrants: Int,
    val startAt: Instant,
)
