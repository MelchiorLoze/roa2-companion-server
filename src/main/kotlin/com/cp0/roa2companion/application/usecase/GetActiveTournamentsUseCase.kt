package com.cp0.roa2companion.application.usecase

import com.cp0.roa2companion.domain.entity.Tournament
import com.cp0.roa2companion.domain.entity.TournamentState
import com.cp0.roa2companion.domain.model.PaginatedResult
import com.cp0.roa2companion.domain.repository.TournamentRepository
import org.springframework.stereotype.Service

private const val MIN_ENTRANTS = 16

/**
 * Use case for getting tournaments with pagination and filtering
 */
@Service
class GetActiveTournamentsUseCase(
    private val tournamentRepository: TournamentRepository,
) {
    /**
     * Execute tournament retrieval with pagination
     * This method handles business logic filtering and pagination
     */
    suspend fun execute(
        page: Int = 1,
        size: Int = 20,
    ): PaginatedResult<Tournament> {
        require(page > 0) { "page must be greater than 0" }
        require(size in 1..100) { "size must be between 1 and 100" }

        // Apply business logic filtering by fetching individual tournaments
        val activeTournaments =
            tournamentRepository.getActiveTournamentCandidates().filter(::isActive)

        // Apply pagination
        val totalElements = activeTournaments.size.toLong()
        val startIndex = (page - 1) * size
        val endIndex = minOf(startIndex + size, activeTournaments.size)

        val pageContent =
            if (startIndex < activeTournaments.size) {
                activeTournaments.subList(startIndex, endIndex)
            } else {
                emptyList()
            }

        return PaginatedResult(pageContent, page, size, totalElements)
    }

    private fun isActive(tournament: Tournament): Boolean {
        return (
            tournament.state == TournamentState.ONGOING ||
                tournament.state == TournamentState.UPCOMING
        ) &&
            tournament.events.any { it.numEntrants >= MIN_ENTRANTS }
    }
}
