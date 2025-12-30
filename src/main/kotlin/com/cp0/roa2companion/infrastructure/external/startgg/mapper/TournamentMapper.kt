package com.cp0.roa2companion.infrastructure.external.startgg.mapper

import com.cp0.roa2companion.domain.entity.Event
import com.cp0.roa2companion.domain.entity.Tournament
import com.cp0.roa2companion.domain.entity.TournamentState
import com.cp0.roa2companion.infrastructure.external.startgg.dto.TournamentDto
import com.neovisionaries.i18n.CountryCode
import org.springframework.stereotype.Component
import java.net.URI
import java.net.URL
import java.time.Instant

private const val START_GG_BASE_URL = "https://www.start.gg"

/**
 * Mapper to convert external DTOs to domain entities
 */
@Component
class TournamentMapper {
    fun toDomain(dto: TournamentDto): Tournament {
        return Tournament(
            id = dto.id,
            name = dto.name,
            url = urlFromSlug(dto.slug),
            imageUrl = dto.images.firstOrNull()?.url?.let { URI(it).toURL() },
            isOnline = !dto.hasOfflineEvents,
            countryCode = dto.countryCode?.let { CountryCode.getByCode(it) ?: null },
            numAttendees = dto.numAttendees ?: 0,
            state = stateFromBoundaries(dto.startAt, dto.endAt),
            startAt = Instant.ofEpochSecond(dto.startAt),
            endAt = Instant.ofEpochSecond(dto.endAt),
            events =
                dto.events.map { eventDto ->
                    Event(
                        id = eventDto.id,
                        name = eventDto.name,
                        numEntrants = eventDto.numEntrants ?: 0,
                        startAt = Instant.ofEpochSecond(eventDto.startAt),
                    )
                },
        )
    }

    private fun urlFromSlug(slug: String): URL = URI("$START_GG_BASE_URL/$slug/events").toURL()

    private fun stateFromBoundaries(
        startDate: Long,
        endDate: Long,
    ): TournamentState {
        val now = Instant.now().epochSecond
        return when {
            endDate < now -> TournamentState.COMPLETED
            startDate > now -> TournamentState.UPCOMING
            else -> TournamentState.ONGOING
        }
    }
}
