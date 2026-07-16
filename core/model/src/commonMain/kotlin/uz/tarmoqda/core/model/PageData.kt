package uz.tarmoqda.core.model

/**
 * Generic pagination envelope shared by all paginated list endpoints.
 *
 * Remote DTOs are mapped into this model at the repository boundary so that
 * presentation never depends on backend pagination details.
 *
 * @param T the domain item type carried in this page.
 * @property items the slice of results for the current page.
 * @property page 1-based index of the current page.
 * @property limit maximum items per page (requested page size).
 * @property total total number of items across all pages.
 * @property pages total number of pages available server-side.
 * @property hasMore `true` when at least one more page exists beyond [page].
 */
data class PageData<T>(
    val items: List<T>,
    val page: Int,
    val limit: Int,
    val total: Int,
    val pages: Int,
    val hasMore: Boolean,
)
