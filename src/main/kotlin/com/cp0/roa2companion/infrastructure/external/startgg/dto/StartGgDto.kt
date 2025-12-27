package com.cp0.roa2companion.infrastructure.external.startgg.dto

import com.fasterxml.jackson.annotation.JsonProperty

/**
 * Data Transfer Objects for start.gg GraphQL API responses
 */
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
    @JsonProperty("startAt") val startAt: Long,
    @JsonProperty("endAt") val endAt: Long,
    val images: List<ImageDto>,
    val events: List<EventDto>,
)

data class EventDto(
    val id: Long,
    val name: String,
    @JsonProperty("numEntrants") val numEntrants: Int,
    @JsonProperty("startAt") val startAt: Long,
)

data class ImageDto(
    val url: String,
)
