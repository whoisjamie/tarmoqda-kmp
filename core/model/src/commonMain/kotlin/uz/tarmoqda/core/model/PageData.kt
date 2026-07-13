package uz.tarmoqda.core.model

data class PageData<T>(
    val items: List<T>,
    val page: Int,
    val limit: Int,
    val total: Int,
    val pages: Int,
    val hasMore: Boolean,
)

