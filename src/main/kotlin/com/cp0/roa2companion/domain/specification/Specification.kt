package com.cp0.roa2companion.domain.specification

/**
 * Specification pattern interface for encapsulating business rules
 * and domain logic that can be applied to entities.
 *
 * @param T the type of entity this specification applies to
 */
interface Specification<T> {
    /**
     * Checks if the given candidate satisfies this specification
     *
     * @param candidate the entity to check
     * @return true if the candidate satisfies this specification, false otherwise
     */
    fun isSatisfiedBy(candidate: T): Boolean
}
