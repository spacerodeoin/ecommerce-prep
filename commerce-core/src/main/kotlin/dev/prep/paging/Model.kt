package dev.prep.paging

/** One row of the list. Identity is [id]; two items with the same id are the same product. */
data class Item(val id: String, val value: String)

/** The page cursor. `null` for a key means "no page in that direction" — the edge of the data. */
@JvmInline
value class PageKey(val value: Int)

/** Which end of the list a load concerns. Paging 3's three independent load directions. */
enum class LoadDirection { REFRESH, APPEND, PREPEND }

/**
 * The load state of one direction. The distinction that matters: [NotLoading] with
 * [endOfPaginationReached] false is "idle, more may exist", while true is "idle, that's all".
 * Neither is [Loading], and none of the three is an error.
 */
sealed interface LoadState {
    data class NotLoading(val endOfPaginationReached: Boolean) : LoadState
    data object Loading : LoadState
    data class Error(val reason: String) : LoadState
}

/**
 * The paged list snapshot.
 *
 * Note [isEmpty]: an empty list is only *empty* once refresh has finished and reported no
 * more pages. Before that it is *unloaded* — the single most common paging bug is rendering
 * "No results found" over a list that simply hasn't loaded yet.
 */
data class PagingState(
    val items: List<Item>,
    val nextKey: PageKey?,
    val prevKey: PageKey?,
    val refresh: LoadState,
    val append: LoadState,
    val prepend: LoadState,
) {
    val isEmpty: Boolean
        get() = items.isEmpty() && (refresh as? LoadState.NotLoading)?.endOfPaginationReached == true

    companion object {
        /** Fresh, nothing loaded, not yet refreshed. Deliberately NOT empty. */
        val INITIAL = PagingState(
            items = emptyList(),
            nextKey = PageKey(0),
            prevKey = null,
            refresh = LoadState.NotLoading(endOfPaginationReached = false),
            append = LoadState.NotLoading(endOfPaginationReached = false),
            prepend = LoadState.NotLoading(endOfPaginationReached = false),
        )
    }
}

sealed interface PagingEvent {
    /** Pull to refresh: reload from the top. */
    data object Refresh : PagingEvent

    /** Reached the bottom: load the next page. */
    data object LoadMore : PagingEvent

    /** Reached the top of a windowed list: load the previous page. */
    data object LoadBefore : PagingEvent

    /** A page came back. [nextKey]/[prevKey] are null at the respective edge. */
    data class PageLoaded(
        val direction: LoadDirection,
        val items: List<Item>,
        val nextKey: PageKey?,
        val prevKey: PageKey?,
    ) : PagingEvent

    data class LoadFailed(val direction: LoadDirection, val reason: String) : PagingEvent

    /** Retry a direction that is in [LoadState.Error]. */
    data class Retry(val direction: LoadDirection) : PagingEvent
}

/** The reducer requests page loads; an impure PagingSource performs them. */
sealed interface PagingEffect {
    data class LoadPage(val direction: LoadDirection, val key: PageKey?) : PagingEffect
}

data class PagingResult(val state: PagingState, val effects: List<PagingEffect> = emptyList())
