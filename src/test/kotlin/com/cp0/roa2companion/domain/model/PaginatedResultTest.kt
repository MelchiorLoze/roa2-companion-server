package com.cp0.roa2companion.domain.model

import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.api.DisplayName
import org.junit.jupiter.api.Nested
import org.junit.jupiter.api.Test

class PaginatedResultTest {
    @Nested
    @DisplayName("PaginatedResult properties")
    inner class PaginatedResultProperties {
        @Test
        fun `should calculate totalPages correctly`() {
            // Given & When
            val result =
                PaginatedResult(
                    content = listOf(1, 2, 3),
                    page = 1,
                    size = 10,
                    totalElements = 25,
                )

            // Then
            assertThat(result.totalPages).isEqualTo(3)
        }

        @Test
        fun `should calculate totalPages as 1 when totalElements is 0`() {
            // Given & When
            val result =
                PaginatedResult(
                    content = emptyList<Int>(),
                    page = 1,
                    size = 10,
                    totalElements = 0,
                )

            // Then
            assertThat(result.totalPages).isEqualTo(0)
        }

        @Test
        fun `should set hasNext to true when more pages exist`() {
            // Given & When
            val result =
                PaginatedResult(
                    content = listOf(1, 2, 3),
                    page = 1,
                    size = 3,
                    totalElements = 10,
                )

            // Then
            assertThat(result.hasNext).isTrue()
        }

        @Test
        fun `should set hasNext to false when on last page`() {
            // Given & When
            val result =
                PaginatedResult(
                    content = listOf(1),
                    page = 4,
                    size = 3,
                    totalElements = 10,
                )

            // Then
            assertThat(result.hasNext).isFalse()
        }

        @Test
        fun `should set hasPrevious to true when not on first page`() {
            // Given & When
            val result =
                PaginatedResult(
                    content = listOf(4, 5, 6),
                    page = 2,
                    size = 3,
                    totalElements = 10,
                )

            // Then
            assertThat(result.hasPrevious).isTrue()
        }

        @Test
        fun `should set hasPrevious to false when on first page`() {
            // Given & When
            val result =
                PaginatedResult(
                    content = listOf(1, 2, 3),
                    page = 1,
                    size = 3,
                    totalElements = 10,
                )

            // Then
            assertThat(result.hasPrevious).isFalse()
        }
    }

    @Nested
    @DisplayName("applyPagination")
    inner class ApplyPagination {
        @Test
        fun `should return first page with default size`() {
            // Given
            val items = (1..25).toList()

            // When
            val result = PaginatedResult.applyPagination(items, page = 1, size = 10)

            // Then
            assertThat(result.page).isEqualTo(1)
            assertThat(result.size).isEqualTo(10)
            assertThat(result.totalElements).isEqualTo(25)
            assertThat(result.content).hasSize(10)
            assertThat(result.content).containsExactly(1, 2, 3, 4, 5, 6, 7, 8, 9, 10)
            assertThat(result.totalPages).isEqualTo(3)
            assertThat(result.hasNext).isTrue()
            assertThat(result.hasPrevious).isFalse()
        }

        @Test
        fun `should return second page correctly`() {
            // Given
            val items = (1..5).toList()

            // When
            val result = PaginatedResult.applyPagination(items, page = 2, size = 3)

            // Then
            assertThat(result.page).isEqualTo(2)
            assertThat(result.size).isEqualTo(3)
            assertThat(result.totalElements).isEqualTo(5)
            assertThat(result.content).hasSize(2)
            assertThat(result.content).containsExactly(4, 5)
            assertThat(result.totalPages).isEqualTo(2)
            assertThat(result.hasNext).isFalse()
            assertThat(result.hasPrevious).isTrue()
        }

        @Test
        fun `should return empty content when page is beyond available data`() {
            // Given
            val items = (1..2).toList()

            // When
            val result = PaginatedResult.applyPagination(items, page = 10, size = 20)

            // Then
            assertThat(result.page).isEqualTo(10)
            assertThat(result.size).isEqualTo(20)
            assertThat(result.totalElements).isEqualTo(2)
            assertThat(result.content).isEmpty()
            assertThat(result.totalPages).isEqualTo(1)
            assertThat(result.hasNext).isFalse()
            assertThat(result.hasPrevious).isTrue()
        }

        @Test
        fun `should handle single item per page`() {
            // Given
            val items = (1..5).toList()

            // When
            val result = PaginatedResult.applyPagination(items, page = 3, size = 1)

            // Then
            assertThat(result.page).isEqualTo(3)
            assertThat(result.size).isEqualTo(1)
            assertThat(result.totalElements).isEqualTo(5)
            assertThat(result.content).hasSize(1)
            assertThat(result.content).containsExactly(3)
            assertThat(result.totalPages).isEqualTo(5)
            assertThat(result.hasNext).isTrue()
            assertThat(result.hasPrevious).isTrue()
        }

        @Test
        fun `should handle several items per page`() {
            // Given
            val items = (1..20).toList()

            // When
            val result = PaginatedResult.applyPagination(items, page = 3, size = 5)

            // Then
            assertThat(result.page).isEqualTo(3)
            assertThat(result.size).isEqualTo(5)
            assertThat(result.totalElements).isEqualTo(20)
            assertThat(result.content).hasSize(5)
            assertThat(result.content).containsExactly(11, 12, 13, 14, 15)
            assertThat(result.totalPages).isEqualTo(4)
            assertThat(result.hasNext).isTrue()
            assertThat(result.hasPrevious).isTrue()
        }

        @Test
        fun `should handle empty list`() {
            // Given
            val items = emptyList<Int>()

            // When
            val result = PaginatedResult.applyPagination(items, page = 1, size = 20)

            // Then
            assertThat(result.page).isEqualTo(1)
            assertThat(result.size).isEqualTo(20)
            assertThat(result.totalElements).isZero()
            assertThat(result.content).isEmpty()
            assertThat(result.totalPages).isZero()
            assertThat(result.hasNext).isFalse()
            assertThat(result.hasPrevious).isFalse()
        }

        @Test
        fun `should handle partial last page correctly`() {
            // Given
            val items = (1..7).toList()

            // When
            val result = PaginatedResult.applyPagination(items, page = 3, size = 3)

            // Then
            assertThat(result.page).isEqualTo(3)
            assertThat(result.size).isEqualTo(3)
            assertThat(result.totalElements).isEqualTo(7)
            assertThat(result.content).hasSize(1)
            assertThat(result.content).containsExactly(7)
            assertThat(result.totalPages).isEqualTo(3)
            assertThat(result.hasNext).isFalse()
            assertThat(result.hasPrevious).isTrue()
        }

        @Test
        fun `should handle exact page size match`() {
            // Given
            val items = (1..20).toList()

            // When
            val result = PaginatedResult.applyPagination(items, page = 2, size = 10)

            // Then
            assertThat(result.page).isEqualTo(2)
            assertThat(result.size).isEqualTo(10)
            assertThat(result.totalElements).isEqualTo(20)
            assertThat(result.content).hasSize(10)
            assertThat(result.content).containsExactly(11, 12, 13, 14, 15, 16, 17, 18, 19, 20)
            assertThat(result.totalPages).isEqualTo(2)
            assertThat(result.hasNext).isFalse()
            assertThat(result.hasPrevious).isTrue()
        }

        @Test
        fun `should handle when all items fit on one page`() {
            // Given
            val items = (1..2).toList()

            // When
            val result = PaginatedResult.applyPagination(items, page = 1, size = 20)

            // Then
            assertThat(result.page).isEqualTo(1)
            assertThat(result.size).isEqualTo(20)
            assertThat(result.totalElements).isEqualTo(2)
            assertThat(result.content).hasSize(2)
            assertThat(result.content).containsExactly(1, 2)
            assertThat(result.totalPages).isEqualTo(1)
            assertThat(result.hasNext).isFalse()
            assertThat(result.hasPrevious).isFalse()
        }
    }

    @Nested
    @DisplayName("edge cases")
    inner class EdgeCases {
        @Test
        fun `should handle size of 1 with many items`() {
            // Given
            val items = (1..100).toList()

            // When
            val result = PaginatedResult.applyPagination(items, page = 50, size = 1)

            // Then
            assertThat(result.page).isEqualTo(50)
            assertThat(result.size).isEqualTo(1)
            assertThat(result.totalElements).isEqualTo(100)
            assertThat(result.content).hasSize(1)
            assertThat(result.content).containsExactly(50)
            assertThat(result.totalPages).isEqualTo(100)
            assertThat(result.hasNext).isTrue()
            assertThat(result.hasPrevious).isTrue()
        }

        @Test
        fun `should handle large page size with few items`() {
            // Given
            val items = (1..3).toList()

            // When
            val result = PaginatedResult.applyPagination(items, page = 1, size = 100)

            // Then
            assertThat(result.page).isEqualTo(1)
            assertThat(result.size).isEqualTo(100)
            assertThat(result.totalElements).isEqualTo(3)
            assertThat(result.content).hasSize(3)
            assertThat(result.content).containsExactly(1, 2, 3)
            assertThat(result.totalPages).isEqualTo(1)
            assertThat(result.hasNext).isFalse()
            assertThat(result.hasPrevious).isFalse()
        }

        @Test
        fun `should calculate totalPages correctly with remainder`() {
            // Given
            val items = (1..11).toList()

            // When
            val result = PaginatedResult.applyPagination(items, page = 1, size = 5)

            // Then
            assertThat(result.totalPages).isEqualTo(3)
        }

        @Test
        fun `should calculate totalPages correctly without remainder`() {
            // Given
            val items = (1..10).toList()

            // When
            val result = PaginatedResult.applyPagination(items, page = 1, size = 5)

            // Then
            assertThat(result.totalPages).isEqualTo(2)
        }
    }

    @Nested
    @DisplayName("parameter validation")
    inner class ParameterValidation {
        @Test
        fun `should throw exception when page is negative`() {
            // Given
            val items = (1..10).toList()

            // When & Then
            assertThat(
                org.junit.jupiter.api.assertThrows<IllegalArgumentException> {
                    PaginatedResult.applyPagination(items, page = -1, size = 10)
                },
            ).hasMessage("page must be greater than 0")
        }

        @Test
        fun `should throw exception when page is zero`() {
            // Given
            val items = (1..10).toList()

            // When & Then
            assertThat(
                org.junit.jupiter.api.assertThrows<IllegalArgumentException> {
                    PaginatedResult.applyPagination(items, page = 0, size = 10)
                },
            ).hasMessage("page must be greater than 0")
        }

        @Test
        fun `should throw exception when size is zero`() {
            // Given
            val items = (1..10).toList()

            // When & Then
            assertThat(
                org.junit.jupiter.api.assertThrows<IllegalArgumentException> {
                    PaginatedResult.applyPagination(items, page = 1, size = 0)
                },
            ).hasMessage("size must be greater than 0")
        }

        @Test
        fun `should throw exception when size is negative`() {
            // Given
            val items = (1..10).toList()

            // When & Then
            assertThat(
                org.junit.jupiter.api.assertThrows<IllegalArgumentException> {
                    PaginatedResult.applyPagination(items, page = 1, size = -5)
                },
            ).hasMessage("size must be greater than 0")
        }

        @Test
        fun `should throw exception when totalElements is negative via constructor`() {
            // When & Then
            assertThat(
                org.junit.jupiter.api.assertThrows<IllegalArgumentException> {
                    PaginatedResult(
                        content = emptyList<Int>(),
                        page = 1,
                        size = 10,
                        totalElements = -1,
                    )
                },
            ).hasMessage("totalElements must be greater than or equal to 0")
        }

        @Test
        fun `should accept large size values in applyPagination`() {
            // Given
            val items = (1..10).toList()

            // When & Then - should not throw (no upper limit in domain model)
            val result = PaginatedResult.applyPagination(items, page = 1, size = 1000)
            assertThat(result.size).isEqualTo(1000)
            assertThat(result.content).hasSize(10)
        }

        @Test
        fun `should accept boundary values for page and size`() {
            // Given
            val items = (1..100).toList()

            // When & Then - should not throw
            PaginatedResult.applyPagination(items, page = 1, size = 1)
            PaginatedResult.applyPagination(items, page = 100, size = 1)
        }
    }
}
