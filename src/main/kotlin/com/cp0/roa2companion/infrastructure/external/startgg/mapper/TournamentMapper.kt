package com.cp0.roa2companion.infrastructure.external.startgg.mapper

import com.cp0.roa2companion.domain.entity.Event
import com.cp0.roa2companion.domain.entity.Tournament
import com.cp0.roa2companion.domain.entity.TournamentState
import com.cp0.roa2companion.infrastructure.external.startgg.dto.TournamentDto
import com.cp0.roa2companion.infrastructure.external.startgg.dto.TournamentDtoState
import com.neovisionaries.i18n.CountryCode
import org.springframework.stereotype.Component
import java.net.URI
import java.time.Instant

/** Mapper to convert external DTOs to domain entities */
@Component
class TournamentMapper {
    fun toDomain(dto: TournamentDto): Tournament {
        return Tournament(
            id = dto.id,
            name = dto.name,
            slug = dto.slug,
            imageUrl = dto.images.firstOrNull()?.url?.let { URI(it).toURL() },
            isOnline = !dto.hasOfflineEvents,
            countryCode = dto.countryCode?.let { CountryCode.getByCode(it) ?: null },
            numAttendees = dto.numAttendees,
            state = mapState(dto.state),
            startAt = Instant.ofEpochSecond(dto.startAt),
            endAt = Instant.ofEpochSecond(dto.endAt),
            events =
                dto.events.map { eventDto ->
                    Event(
                        id = eventDto.id,
                        name = eventDto.name,
                        numEntrants = eventDto.numEntrants,
                        startAt = Instant.ofEpochSecond(eventDto.startAt),
                    )
                },
        )
    }

    private fun mapState(state: TournamentDtoState): TournamentState {
        return when (state) {
            TournamentDtoState.CREATED -> TournamentState.UPCOMING
            TournamentDtoState.ACTIVE -> TournamentState.ONGOING
            TournamentDtoState.COMPLETED -> TournamentState.COMPLETED
        }
    }
}
