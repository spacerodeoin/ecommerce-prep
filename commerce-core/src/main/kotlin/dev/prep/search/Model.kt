package dev.prep.search

/** A search result row. */
data class Item(val id: String, val title: String)

/** A selected facet, e.g. `Filter("brand:nike")` or `Filter("price:1000-2000")`. */
@JvmInline
value class Filter(val value: String)

enum class Sort { RELEVANCE, PRICE_ASC, PRICE_DESC }

/**
 * The combined search input. It is a *browse* the moment any facet is set, even with no text —
 * "show me all Nike, price low→high" is a valid search with a blank query.
 */
data class SearchQuery(
    val text: String,
    val filters: Set<Filter>,
    val sort: Sort,
) {
    /** True only when there is nothing to search for at all. */
    val isBlank: Boolean get() = text.isBlank() && filters.isEmpty()
}

/**
 * What the UI renders. Each non-idle state carries the [SearchQuery] it is *for* — that is how
 * you can tell a result belongs to the current input and not a query the user already changed.
 */
sealed interface SearchState {
    /** Nothing to search: empty text, no filters. */
    data object Idle : SearchState
    data class Loading(val query: SearchQuery) : SearchState
    data class Success(val query: SearchQuery, val items: List<Item>) : SearchState
    data class Empty(val query: SearchQuery) : SearchState
    data class Error(val query: SearchQuery, val reason: String) : SearchState
}

/** The backend search. Suspends; throws on failure. A fake stands in for it in tests. */
interface SearchEngine {
    suspend fun search(query: SearchQuery): List<Item>
}
