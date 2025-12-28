package com.cp0.roa2companion.application.usecase

import com.cp0.roa2companion.domain.entity.Tournament
import com.cp0.roa2companion.domain.entity.TournamentState
import com.cp0.roa2companion.domain.model.PaginatedResult
import com.cp0.roa2companion.domain.repository.TournamentRepository
import com.neovisionaries.i18n.CountryCode
import org.springframework.stereotype.Service

/**
 * Use case for getting tournaments with pagination and filtering
 */
@Service
class GetActiveTournamentsUseCase(
    private val tournamentRepository: TournamentRepository,
) {
    private data class TournamentFilters(
        val minEntrants: Int,
        val excludeOnline: Boolean,
        val countryCode: CountryCode?,
    )

    /**
     * Execute tournament retrieval with pagination and optional filters
     * This method handles business logic filtering and pagination
     *
     * @param minEntrants Minimum number of entrants for tournament events (must be >= 0 ; default: 0)
     * @param excludeOnline Whether to exclude online tournaments (default: false)
     * @param countryCode Optional country code to filter tournaments (default: null)
     *
     * @param page Page number (must be > 0 ; default: 1)
     * @param size Page size (must be between 1 and 100 ; default: 20)
     */
    suspend fun execute(
        minEntrants: Int = 0,
        excludeOnline: Boolean = false,
        countryCode: CountryCode? = null,
        page: Int = 1,
        size: Int = 20,
    ): PaginatedResult<Tournament> {
        require(minEntrants >= 0) { "minEntrants must be greater than or equal to 0" }

        val activeTournaments =
            tournamentRepository.getActiveTournamentCandidates()
                .filter(::isActive)
                .filter { applyFilters(it, TournamentFilters(minEntrants, excludeOnline, countryCode)) }

        return PaginatedResult.applyPagination(activeTournaments, page, size)
    }

    private fun isActive(tournament: Tournament): Boolean {
        return tournament.state == TournamentState.ONGOING ||
            tournament.state == TournamentState.UPCOMING
    }

    private fun applyFilters(
        tournament: Tournament,
        filters: TournamentFilters,
    ): Boolean {
        return applyMinEntrantsFilter(tournament, filters.minEntrants) &&
            applyOnlineFilter(tournament, filters.excludeOnline) &&
            applyCountryCodeFilter(tournament, filters.countryCode)
    }

    private fun applyMinEntrantsFilter(
        tournament: Tournament,
        minEntrants: Int,
    ): Boolean {
        return tournament.events.any { it.numEntrants >= minEntrants }
    }

    private fun applyOnlineFilter(
        tournament: Tournament,
        excludeOnline: Boolean,
    ): Boolean {
        if (!excludeOnline) return true
        return !tournament.isOnline
    }

    private fun applyCountryCodeFilter(
        tournament: Tournament,
        countryCode: CountryCode?,
    ): Boolean {
        if (countryCode == null) return true
        return tournament.countryCode == countryCode
    }
}
