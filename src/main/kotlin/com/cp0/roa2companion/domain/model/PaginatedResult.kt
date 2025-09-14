package com.cp0.roa2companion.domain.model

/**
 * Domain model for paginated results This belongs to the domain layer and doesn't depend on
 * presentation concerns
 */
data class PaginatedResult<T>(
    val content: List<T>,
    val page: Int,
    val size: Int,
    val totalElements: Long,
) {
    val totalPages: Int = if (size > 0) ((totalElements + size - 1) / size).toInt() else 1
    val hasNext: Boolean = page < totalPages - 1
    val hasPrevious: Boolean = page > 0
}
