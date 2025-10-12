package com.cp0.roa2companion.presentation.controller.v1

import com.cp0.roa2companion.application.usecase.GetTournamentsUseCase
import com.cp0.roa2companion.domain.entity.Tournament
import com.cp0.roa2companion.domain.model.PaginatedResult
import kotlinx.coroutines.runBlocking
import org.springframework.http.ResponseEntity
import org.springframework.web.bind.annotation.CrossOrigin
import org.springframework.web.bind.annotation.GetMapping
import org.springframework.web.bind.annotation.RequestMapping
import org.springframework.web.bind.annotation.RequestParam
import org.springframework.web.bind.annotation.RestController

@RestController
@RequestMapping("/api/v1/tournaments")
@CrossOrigin(origins = ["*"])
class TournamentController(
    private val getTournamentsUseCase: GetTournamentsUseCase,
) {
    @GetMapping
    fun getTournaments(
        @RequestParam(defaultValue = "1") page: Int,
        @RequestParam(defaultValue = "20") size: Int,
    ): ResponseEntity<PaginatedResult<Tournament>> =
        runBlocking {
            val paginatedResult = getTournamentsUseCase.execute(page, size)
            ResponseEntity.ok(paginatedResult)
        }
}
