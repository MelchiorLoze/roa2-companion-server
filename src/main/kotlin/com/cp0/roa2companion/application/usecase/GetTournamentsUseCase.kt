package com.cp0.roa2companion.application.usecase

import com.cp0.roa2companion.domain.entity.Tournament
import com.cp0.roa2companion.domain.entity.TournamentState
import com.cp0.roa2companion.domain.repository.TournamentRepository
import org.springframework.stereotype.Service
import java.time.Instant

private const val DEFAULT_PER_PAGE = 20
private const val MAX_PER_PAGE = 512

/** Use case for getting tournaments */
@Service
class GetTournamentsUseCase(
    private val tournamentRepository: TournamentRepository,
) {
    suspend fun execute(perPage: Int = DEFAULT_PER_PAGE): List<Tournament> {
        require(perPage in 1..MAX_PER_PAGE) {
            "Invalid perPage value: $perPage. It must be between 1 and $MAX_PER_PAGE."
        }

        val allTournaments = tournamentRepository.getTournaments(perPage)

        return allTournaments.filter { tournament ->
            tournament.state != TournamentState.COMPLETED &&
                tournament.endAt.isAfter(Instant.now()) &&
                tournament.numAttendees > 100
        }
    }
}
