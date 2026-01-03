package com.cp0.roa2companion.presentation.controller.v1

import com.cp0.roa2companion.application.usecase.GetActiveTournamentsUseCase
import com.cp0.roa2companion.application.usecase.GetPastTournamentsUseCase
import com.cp0.roa2companion.domain.entity.Tournament
import com.cp0.roa2companion.domain.model.PaginatedResult
import com.neovisionaries.i18n.CountryCode
import jakarta.validation.constraints.Max
import jakarta.validation.constraints.Min
import kotlinx.coroutines.runBlocking
import org.springframework.http.ResponseEntity
import org.springframework.web.bind.annotation.CrossOrigin
import org.springframework.web.bind.annotation.GetMapping
import org.springframework.web.bind.annotation.RequestMapping
import org.springframework.web.bind.annotation.RequestParam
import org.springframework.web.bind.annotation.RestController

@RestController
@RequestMapping("/v1/tournaments")
@CrossOrigin(origins = ["*"])
class TournamentController(
    private val getActiveTournamentsUseCase: GetActiveTournamentsUseCase,
    private val getPastTournamentsUseCase: GetPastTournamentsUseCase,
) {
    @GetMapping("/active")
    fun getActiveTournaments(
        @RequestParam(defaultValue = "0") @Min(0) minEntrants: Int,
        @RequestParam(defaultValue = "false") excludeOnline: Boolean,
        @RequestParam countryCode: CountryCode? = null,
        @RequestParam(defaultValue = "1") @Min(1) page: Int,
        @RequestParam(defaultValue = "20") @Min(1) @Max(100) size: Int,
    ): ResponseEntity<PaginatedResult<Tournament>> =
        runBlocking {
            val paginatedResult =
                getActiveTournamentsUseCase.execute(
                    minEntrants = minEntrants,
                    excludeOnline = excludeOnline,
                    countryCode = countryCode,
                    page = page,
                    size = size,
                )
            ResponseEntity.ok(paginatedResult)
        }

    @GetMapping("/past")
    fun getPastTournaments(
        @RequestParam(defaultValue = "0") @Min(0) minEntrants: Int,
        @RequestParam(defaultValue = "false") excludeOnline: Boolean,
        @RequestParam countryCode: CountryCode? = null,
        @RequestParam(defaultValue = "1") @Min(1) page: Int,
        @RequestParam(defaultValue = "20") @Min(1) @Max(100) size: Int,
    ): ResponseEntity<PaginatedResult<Tournament>> =
        runBlocking {
            val paginatedResult =
                getPastTournamentsUseCase.execute(
                    minEntrants = minEntrants,
                    excludeOnline = excludeOnline,
                    countryCode = countryCode,
                    page = page,
                    size = size,
                )
            ResponseEntity.ok(paginatedResult)
        }
}
