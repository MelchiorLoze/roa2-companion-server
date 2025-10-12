package com.cp0.roa2companion.infrastructure.external.startgg.dto

import com.fasterxml.jackson.annotation.JsonProperty
import com.fasterxml.jackson.annotation.JsonValue

/** Data Transfer Objects for start.gg GraphQL API responses */
data class StartGgResponse(
    val data: TournamentsData,
)

data class TournamentsData(
    val tournaments: TournamentsContainer,
)

data class TournamentsContainer(
    val nodes: List<TournamentDto>,
)

data class TournamentDto(
    val id: Long,
    val name: String,
    val slug: String,
    @JsonProperty("countryCode") val countryCode: String?,
    @JsonProperty("hasOfflineEvents") val hasOfflineEvents: Boolean,
    @JsonProperty("numAttendees") val numAttendees: Int,
    val state: TournamentDtoState,
    @JsonProperty("startAt") val startAt: Long,
    @JsonProperty("endAt") val endAt: Long,
    val images: List<ImageDto>,
    val events: List<EventDto>,
)

enum class TournamentDtoState(val value: Int) {
    CREATED(1),
    ACTIVE(2),
    COMPLETED(3),
    ;

    @JsonValue private fun toValue(): Int = value
}

data class EventDto(
    val id: Long,
    val name: String,
    @JsonProperty("numEntrants") val numEntrants: Int,
    @JsonProperty("startAt") val startAt: Long,
)

data class ImageDto(
    val url: String,
)
