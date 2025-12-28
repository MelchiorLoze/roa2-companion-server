package com.cp0.roa2companion.domain.model

/**
 * Domain model for paginated results
 * This belongs to the domain layer and doesn't depend on presentation concerns
 */
data class PaginatedResult<T>(
    val content: List<T>,
    val page: Int,
    val size: Int,
    val totalElements: Long,
) {
    val totalPages: Int = if (size > 0) ((totalElements + size - 1) / size).toInt() else 1
    val hasNext: Boolean = page < totalPages
    val hasPrevious: Boolean = page > 1

    init {
        require(page > 0) { "page must be greater than 0" }
        require(size > 0) { "size must be greater than 0" }
        require(totalElements >= 0) { "totalElements must be greater than or equal to 0" }
    }

    companion object {
        fun <t> applyPagination(
            fullList: List<t>,
            page: Int,
            size: Int,
        ): PaginatedResult<t> {
            require(page > 0) { "page must be greater than 0" }
            require(size > 0) { "size must be greater than 0" }

            val totalElements = fullList.size.toLong()
            val startIndex = (page - 1) * size
            val endIndex = minOf(startIndex + size, fullList.size)

            val pageContent =
                if (startIndex < fullList.size) {
                    fullList.subList(startIndex, endIndex)
                } else {
                    emptyList()
                }

            return PaginatedResult(
                content = pageContent,
                page = page,
                size = size,
                totalElements = totalElements,
            )
        }
    }
}
