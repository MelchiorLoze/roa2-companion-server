package com.cp0.roa2companion.domain.specification

import com.cp0.roa2companion.domain.entity.Tournament
import com.neovisionaries.i18n.CountryCode

/**
 * Specification for filtering tournaments based on various criteria
 *
 * @param minEntrants Minimum number of entrants required in at least one event
 * @param excludeOnline Whether to exclude online tournaments
 * @param countryCode Optional country code to filter tournaments by location
 */
data class TournamentSpecification(
    private val minEntrants: Int = 0,
    private val excludeOnline: Boolean = false,
    private val countryCode: CountryCode? = null,
) : Specification<Tournament> {
    override fun isSatisfiedBy(candidate: Tournament): Boolean {
        return hasMinimumEntrants(candidate) &&
            matchesOnlinePreference(candidate) &&
            matchesCountryCode(candidate)
    }

    private fun hasMinimumEntrants(tournament: Tournament): Boolean {
        return tournament.events.any { it.numEntrants >= minEntrants }
    }

    private fun matchesOnlinePreference(tournament: Tournament): Boolean {
        if (!excludeOnline) return true
        return !tournament.isOnline
    }

    private fun matchesCountryCode(tournament: Tournament): Boolean {
        if (countryCode == null) return true
        return tournament.countryCode == countryCode
    }
}
