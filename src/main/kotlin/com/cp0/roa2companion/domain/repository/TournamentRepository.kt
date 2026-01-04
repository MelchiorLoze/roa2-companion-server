package com.cp0.roa2companion.domain.repository

import com.cp0.roa2companion.domain.entity.Tournament

/**
 * Repository interface for tournament data access
 * Following clean architecture principles, this is defined in the domain layer
 * but implemented in the infrastructure layer
 */
interface TournamentRepository {
    suspend fun getActiveTournamentCandidates(): List<Tournament>

    suspend fun getPastTournamentCandidates(): List<Tournament>
}
