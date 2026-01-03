package com.cp0.roa2companion.infrastructure.repository

import com.cp0.roa2companion.domain.entity.Tournament
import com.cp0.roa2companion.domain.repository.TournamentRepository
import com.cp0.roa2companion.infrastructure.external.startgg.client.StartGgClient
import com.cp0.roa2companion.infrastructure.external.startgg.mapper.TournamentMapper
import org.springframework.beans.factory.annotation.Qualifier
import org.springframework.stereotype.Repository
import java.time.Instant
import java.time.temporal.ChronoUnit

private const val FIRST_PAGE = 1
private const val MAX_PER_PAGE = 128
private const val MAX_CALLS = 5

/**
 * Implementation of TournamentRepository that fetches data from start.gg API.
 * This is the actual data source - caching is handled by CachedTournamentRepository decorator.
 */
@Repository("tournamentRepositoryImpl")
@Qualifier("tournamentRepositoryImpl")
class TournamentRepositoryImpl(
    private val startGgClient: StartGgClient,
    private val tournamentMapper: TournamentMapper,
) : TournamentRepository {
    /**
     * Fetches ongoing or upcoming tournaments from external API by making multiple paginated calls.
     * Only fetches tournaments starting after two weeks ago to include all ongoing tournaments.
     */
    override suspend fun getActiveTournamentCandidates(): List<Tournament> {
        val allTournaments = mutableListOf<Tournament>()
        var currentPage = FIRST_PAGE
        val afterDate =
            Instant.now().minus(14, ChronoUnit.DAYS).truncatedTo(ChronoUnit.MINUTES)

        while (currentPage <= MAX_CALLS) {
            val response =
                startGgClient.getTournamentsStartingAfter(
                    afterDate = afterDate,
                    perPage = MAX_PER_PAGE,
                    page = currentPage,
                )
            val tournaments = response.data.tournaments.nodes.map(tournamentMapper::toDomain)
            allTournaments.addAll(tournaments)

            // Stop if we received less than the max per page, indicating no more data
            if (tournaments.size < MAX_PER_PAGE) break

            currentPage++
        }

        return allTournaments
    }

    /**
     * Fetches past tournaments from external API by making multiple paginated calls.
     * Only fetches tournaments starting before today to include all past tournaments.
     */
    override suspend fun getPastTournamentCandidates(): List<Tournament> {
        val allTournaments = mutableListOf<Tournament>()
        var currentPage = FIRST_PAGE
        val beforeDate = Instant.now()

        while (currentPage <= MAX_CALLS) {
            val response =
                startGgClient.getTournamentsEndingBefore(
                    beforeDate = beforeDate,
                    perPage = MAX_PER_PAGE,
                    page = currentPage,
                )
            val tournaments = response.data.tournaments.nodes.map(tournamentMapper::toDomain)
            allTournaments.addAll(tournaments)

            // Stop if we received less than the max per page, indicating no more data
            if (tournaments.size < MAX_PER_PAGE) break

            currentPage++
        }

        return allTournaments
    }
}
