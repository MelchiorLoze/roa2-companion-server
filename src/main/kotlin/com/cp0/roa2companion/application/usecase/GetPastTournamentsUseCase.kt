package com.cp0.roa2companion.application.usecase

import com.cp0.roa2companion.domain.entity.Tournament
import com.cp0.roa2companion.domain.entity.TournamentState
import com.cp0.roa2companion.domain.model.PaginatedResult
import com.cp0.roa2companion.domain.repository.TournamentRepository
import com.cp0.roa2companion.domain.specification.TournamentSpecification
import com.neovisionaries.i18n.CountryCode
import org.springframework.stereotype.Service

/**
 * Use case for getting past tournaments with pagination and filtering
 */
@Service
class GetPastTournamentsUseCase(
    private val tournamentRepository: TournamentRepository,
) {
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

        val specification = TournamentSpecification(minEntrants, excludeOnline, countryCode)

        val pastTournaments =
            tournamentRepository.getPastTournamentCandidates()
                .filter(::isPast)
                .filter(specification::isSatisfiedBy)
                .sortedByDescending { it.startAt }

        return PaginatedResult.applyPagination(pastTournaments, page, size)
    }

    private fun isPast(tournament: Tournament): Boolean {
        return tournament.state == TournamentState.COMPLETED
    }
}
