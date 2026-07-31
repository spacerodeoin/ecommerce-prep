package dev.prep.search

import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.FlowPreview
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow

/**
 * Turns three input flows (query text, filters, sort) into one [SearchState] flow.
 *
 * This is the one session that uses real coroutine `Flow`, because "search + filters with
 * Flow" *is* the exercise. The intended pipeline:
 *
 *   combine(query, filters, sort) → map to [SearchQuery]
 *     → debounce([debounceMs]) so a burst of keystrokes is one search
 *     → distinctUntilChanged() so re-emitting the same input doesn't re-search
 *     → flatMapLatest { run the search, cancelling any still-running previous one }
 *
 * Rules the tests encode (all on virtual time via `runTest`):
 *
 *  1. A blank input (no text, no filters) is [SearchState.Idle] — never a network call.
 *  2. A non-blank input emits `Loading` then `Success` / `Empty` / `Error`.
 *  3. A burst of keystrokes within [debounceMs] collapses to ONE search (the last).
 *  4. Setting a filter or sort re-runs the search, even with blank text.
 *  5. `flatMapLatest` guarantees the latest input wins — a superseded search is cancelled.
 *  6. Every emitted state carries the [SearchQuery] it is for.
 */
class SearchController(
    private val engine: SearchEngine,
    private val debounceMs: Long = 300,
) {
    private val query = MutableStateFlow("")
    private val filters = MutableStateFlow<Set<Filter>>(emptySet())
    private val sort = MutableStateFlow(Sort.RELEVANCE)

    fun setQuery(text: String) { query.value = text }
    fun setFilters(f: Set<Filter>) { filters.value = f }
    fun setSort(s: Sort) { sort.value = s }

    @OptIn(FlowPreview::class, ExperimentalCoroutinesApi::class)
    fun state(): Flow<SearchState> {
        TODO("Session 2: implement the Flow pipeline — read SearchControllerTest first, it is the spec")
    }
}
