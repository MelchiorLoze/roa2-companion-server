package com.cp0.roa2companion.infrastructure.repository

import com.cp0.roa2companion.domain.entity.Tournament
import com.cp0.roa2companion.domain.repository.TournamentRepository
import com.cp0.roa2companion.infrastructure.external.startgg.client.StartGgClient
import com.cp0.roa2companion.infrastructure.external.startgg.mapper.TournamentMapper
import org.springframework.cache.CacheManager
import org.springframework.cache.annotation.CacheConfig
import org.springframework.cache.annotation.Cacheable
import org.springframework.stereotype.Repository
import java.time.Instant
import java.time.temporal.ChronoUnit

private const val FIRST_PAGE = 1
private const val MAX_PER_PAGE = 128

/**
 * Implementation of TournamentRepository that fetches data from start.gg API
 * Caching is applied here as an infrastructure concern
 */
@Repository
@CacheConfig("tournaments")
class TournamentRepositoryImpl(
    private val startGgClient: StartGgClient,
    private val tournamentMapper: TournamentMapper,
    private val cacheManager: CacheManager,
) : TournamentRepository {
    /**
     * Fetches tournaments from external API by making multiple paginated calls
     * Only fetches tournaments starting after two weeks ago to include all ongoing tournaments
     * Applies caching to reduce load and avoid rate limiting on start.gg API
     * Uses sync = true to prevent concurrent execution during cache warming
     */
    @Cacheable(key = "'activeCandidates'", sync = true)
    override suspend fun getActiveTournamentCandidates(): List<Tournament> {
        val allTournaments = mutableListOf<Tournament>()
        var currentPage = FIRST_PAGE
        val afterDate =
            Instant.now().minus(14, ChronoUnit.DAYS).truncatedTo(ChronoUnit.MINUTES)

        do {
            val response =
                startGgClient.getTournamentsStartingAfter(
                    afterDate,
                    MAX_PER_PAGE,
                    currentPage,
                )
            val tournaments = response.data.tournaments.nodes.map(tournamentMapper::toDomain)
            allTournaments.addAll(tournaments)

            currentPage++
        } while (tournaments.size == MAX_PER_PAGE)

        return allTournaments
    }
}
