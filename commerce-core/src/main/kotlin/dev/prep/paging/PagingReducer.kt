package dev.prep.paging

/**
 * Pure function: (current paging state, event) -> (new state, page-load effects).
 *
 * Rules the tests encode:
 *
 *  1. `LoadMore` / `LoadBefore` request a page only when that direction is idle, has more,
 *     and no refresh is in flight. Otherwise it's a no-op (no duplicate request).
 *  2. A direction at end-of-pagination never requests again.
 *  3. `PageLoaded(APPEND/PREPEND)` merges and de-dups against existing ids across the page
 *     boundary — overlapping pages must not double-render an item.
 *  4. `PageLoaded(REFRESH)` replaces the list and resets append/prepend load states.
 *  5. A failed direction goes to `Error`; only `Retry` (not another `LoadMore`) re-requests
 *     it. A refresh error must NOT clear the already-loaded items.
 *  6. `endOfPaginationReached` for a direction is exactly "its key came back null".
 *
 * Keep it pure. The impure PagingSource turns [PagingEffect.LoadPage] back into events.
 */
object PagingReducer {

    fun reduce(state: PagingState, event: PagingEvent): PagingResult {
        TODO("Session 1: implement me — read PagingReducerTest first, it is the spec")
    }
}
