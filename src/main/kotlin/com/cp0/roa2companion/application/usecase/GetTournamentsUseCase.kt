package com.cp0.roa2companion.application.usecase

import com.cp0.roa2companion.domain.entity.Tournament
import com.cp0.roa2companion.domain.entity.TournamentState
import com.cp0.roa2companion.domain.model.PaginatedResult
import com.cp0.roa2companion.domain.repository.TournamentRepository
import org.springframework.stereotype.Service
import java.time.Instant

private const val MIN_ENTRANTS = 20

/** Use case for getting tournaments with pagination and filtering */
@Service
class GetTournamentsUseCase(
    private val tournamentRepository: TournamentRepository,
) {
    /**
     * Execute tournament retrieval with pagination This method handles business logic filtering and
     * pagination
     */
    suspend fun execute(
        page: Int = 1,
        size: Int = 20,
    ): PaginatedResult<Tournament> {
        require(page > 0) { "page must be greater than 0" }
        require(size in 1..100) { "size must be between 1 and 100" }

        // Apply business logic filtering by fetching individual tournaments
        val filteredTournaments = tournamentRepository.getAllTournaments().filter { isActive(it) }

        // Apply pagination
        val totalElements = filteredTournaments.size.toLong()
        val startIndex = (page - 1) * size
        val endIndex = minOf(startIndex + size, filteredTournaments.size)

        val pageContent =
            if (startIndex < filteredTournaments.size) {
                filteredTournaments.subList(startIndex, endIndex)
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
            tournament.endAt.isAfter(Instant.now()) &&
            tournament.events.any { it.numEntrants >= MIN_ENTRANTS }
    }
}
