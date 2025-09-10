package com.cp0.roa2companion.presentation.controller

import com.cp0.roa2companion.application.usecase.GetTournamentsUseCase
import com.cp0.roa2companion.domain.entity.Tournament
import com.cp0.roa2companion.infrastructure.config.properties.AppProperties
import kotlinx.coroutines.runBlocking
import org.springframework.http.ResponseEntity
import org.springframework.web.bind.annotation.CrossOrigin
import org.springframework.web.bind.annotation.GetMapping
import org.springframework.web.bind.annotation.RequestMapping
import org.springframework.web.bind.annotation.RestController

@RestController
@RequestMapping("/api/tournaments")
@CrossOrigin(origins = ["*"])
class TournamentController(
    private val getTournamentsUseCase: GetTournamentsUseCase,
    private val appProperties: AppProperties,
) {
    @GetMapping
    fun getTournaments(): ResponseEntity<List<Tournament>> {
        val tournamentConfig = appProperties.startgg.tournament

        val tournaments = runBlocking { getTournamentsUseCase.execute(tournamentConfig.perPage) }

        return ResponseEntity.ok(tournaments)
    }
}
