package com.cp0.roa2companion.infrastructure.repository

import com.cp0.roa2companion.domain.entity.Tournament
import com.cp0.roa2companion.domain.repository.TournamentRepository
import com.cp0.roa2companion.infrastructure.external.startgg.client.StartGgClient
import com.cp0.roa2companion.infrastructure.external.startgg.mapper.TournamentMapper
import org.springframework.cache.annotation.Cacheable
import org.springframework.stereotype.Repository

/**
 * Implementation of TournamentRepository that fetches data from start.gg API Caching is applied
 * here as an infrastructure concern
 */
@Repository
class TournamentRepositoryImpl(
    private val startGgClient: StartGgClient,
    private val tournamentMapper: TournamentMapper,
) : TournamentRepository {
    @Cacheable(value = ["tournaments"])
    override suspend fun getTournaments(perPage: Int): List<Tournament> {
        val response = startGgClient.getTournaments(perPage)
        return response.data.tournaments.nodes.map { tournamentMapper.toDomain(it) }
    }
}
