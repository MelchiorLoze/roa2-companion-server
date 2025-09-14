package com.cp0.roa2companion.infrastructure.repository

import com.cp0.roa2companion.domain.entity.Tournament
import com.cp0.roa2companion.domain.repository.TournamentRepository
import com.cp0.roa2companion.infrastructure.external.startgg.client.StartGgClient
import com.cp0.roa2companion.infrastructure.external.startgg.mapper.TournamentMapper
import org.springframework.cache.CacheManager
import org.springframework.cache.annotation.Cacheable
import org.springframework.stereotype.Repository

private const val FIRST_PAGE = 1
private const val MAX_PER_PAGE = 128

/**
 * Implementation of TournamentRepository that fetches data from start.gg API Caching is applied
 * here as an infrastructure concern
 */
@Repository
class TournamentRepositoryImpl(
    private val startGgClient: StartGgClient,
    private val tournamentMapper: TournamentMapper,
    private val cacheManager: CacheManager,
) : TournamentRepository {
    /**
     * Fetches all tournaments from external API by making multiple paginated calls This method is
     * not cached itself but feeds the individual caches
     */
    @Cacheable(value = ["tournaments"])
    override suspend fun getAllTournaments(): List<Tournament> {
        val allTournaments = mutableListOf<Tournament>()
        var currentPage = FIRST_PAGE

        do {
            val response = startGgClient.getActiveTournaments(MAX_PER_PAGE, currentPage)
            val tournaments = response.data.tournaments.nodes.map { tournamentMapper.toDomain(it) }
            allTournaments.addAll(tournaments)

            currentPage++
        } while (tournaments.size == MAX_PER_PAGE)

        return allTournaments
    }
}
