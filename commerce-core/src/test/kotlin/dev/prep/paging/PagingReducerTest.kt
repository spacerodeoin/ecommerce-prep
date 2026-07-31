package dev.prep.paging

import org.junit.jupiter.api.Nested
import org.junit.jupiter.api.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertIs
import kotlin.test.assertTrue

/**
 * This suite IS the spec. The theme: **a page not yet loaded is not an empty page**, and a
 * direction that is loading, ended, or errored each requests differently.
 */
class PagingReducerTest {

    private fun item(i: Int) = Item("id$i", "v$i")
    private fun items(vararg ids: Int) = ids.map { item(it) }

    private fun state(
        items: List<Item>,
        nextKey: PageKey? = PageKey(1),
        prevKey: PageKey? = null,
        refresh: LoadState = LoadState.NotLoading(false),
        append: LoadState = LoadState.NotLoading(false),
        prepend: LoadState = LoadState.NotLoading(false),
    ) = PagingState(items, nextKey, prevKey, refresh, append, prepend)

    private fun reduce(state: PagingState, event: PagingEvent) = PagingReducer.reduce(state, event)

    // ------------------------------------------------------- empty vs unloaded

    @Nested
    inner class EmptyVsUnloaded {

        @Test
        fun `the initial state is unloaded, not empty`() {
            assertFalse(PagingState.INITIAL.isEmpty, "nothing has loaded yet — that is not 'no results'")
        }

        @Test
        fun `a refresh still in flight is not empty`() {
            val loading = reduce(PagingState.INITIAL, PagingEvent.Refresh).state
            assertFalse(loading.isEmpty)
        }

        @Test
        fun `a refresh that returns nothing with no next page is empty`() {
            val loading = reduce(PagingState.INITIAL, PagingEvent.Refresh).state
            val done = reduce(loading, PagingEvent.PageLoaded(LoadDirection.REFRESH, emptyList(), nextKey = null, prevKey = null)).state
            assertTrue(done.isEmpty, "now — and only now — is the list truly empty")
        }
    }

    // ------------------------------------------------------------------- refresh

    @Nested
    inner class Refresh {

        @Test
        fun `refresh requests the first page and marks refreshing`() {
            val r = reduce(PagingState.INITIAL, PagingEvent.Refresh)
            assertEquals(LoadState.Loading, r.state.refresh)
            assertTrue(r.effects.contains(PagingEffect.LoadPage(LoadDirection.REFRESH, PageKey(0))))
        }

        @Test
        fun `a second refresh while one is in flight is ignored`() {
            val loading = reduce(PagingState.INITIAL, PagingEvent.Refresh).state
            val r = reduce(loading, PagingEvent.Refresh)
            assertTrue(r.effects.isEmpty(), "no duplicate refresh request")
        }

        @Test
        fun `a refresh page populates items and keys`() {
            val loading = reduce(PagingState.INITIAL, PagingEvent.Refresh).state
            val r = reduce(loading, PagingEvent.PageLoaded(LoadDirection.REFRESH, items(1, 2), nextKey = PageKey(1), prevKey = null))
            assertEquals(items(1, 2), r.state.items)
            assertEquals(PageKey(1), r.state.nextKey)
            assertEquals(LoadState.NotLoading(false), r.state.refresh)
        }
    }

    // ------------------------------------------------------------------- append

    @Nested
    inner class Append {

        @Test
        fun `load more requests the next page and marks appending`() {
            val r = reduce(state(items(1, 2), nextKey = PageKey(1)), PagingEvent.LoadMore)
            assertEquals(LoadState.Loading, r.state.append)
            assertTrue(r.effects.contains(PagingEffect.LoadPage(LoadDirection.APPEND, PageKey(1))))
        }

        @Test
        fun `an appended page is merged after the existing items`() {
            val loading = state(items(1, 2), nextKey = PageKey(1), append = LoadState.Loading)
            val r = reduce(loading, PagingEvent.PageLoaded(LoadDirection.APPEND, items(3, 4), nextKey = PageKey(2), prevKey = null))
            assertEquals(items(1, 2, 3, 4), r.state.items)
        }

        @Test
        fun `overlapping ids across a page boundary are de-duped`() {
            val loading = state(items(1, 2, 3), nextKey = PageKey(1), append = LoadState.Loading)
            val r = reduce(loading, PagingEvent.PageLoaded(LoadDirection.APPEND, items(3, 4), nextKey = PageKey(2), prevKey = null))
            assertEquals(items(1, 2, 3, 4), r.state.items, "item 3 must not double-render")
        }

        @Test
        fun `an appended page with a null next key reaches end of pagination`() {
            val loading = state(items(1, 2), nextKey = PageKey(1), append = LoadState.Loading)
            val r = reduce(loading, PagingEvent.PageLoaded(LoadDirection.APPEND, items(3), nextKey = null, prevKey = null))
            assertEquals(LoadState.NotLoading(endOfPaginationReached = true), r.state.append)
        }

        @Test
        fun `load more at end of pagination is a no-op`() {
            val ended = state(items(1, 2), nextKey = null, append = LoadState.NotLoading(true))
            val r = reduce(ended, PagingEvent.LoadMore)
            assertTrue(r.effects.isEmpty())
            assertEquals(ended, r.state)
        }

        @Test
        fun `load more while already appending is a no-op`() {
            val r = reduce(state(items(1, 2), append = LoadState.Loading), PagingEvent.LoadMore)
            assertTrue(r.effects.isEmpty())
        }

        @Test
        fun `load more during a refresh is a no-op`() {
            val r = reduce(state(items(1, 2), refresh = LoadState.Loading), PagingEvent.LoadMore)
            assertTrue(r.effects.isEmpty())
        }
    }

    // ------------------------------------------------------------------ prepend

    @Nested
    inner class Prepend {

        @Test
        fun `load before requests the previous page`() {
            val r = reduce(state(items(3, 4), prevKey = PageKey(0)), PagingEvent.LoadBefore)
            assertEquals(LoadState.Loading, r.state.prepend)
            assertTrue(r.effects.contains(PagingEffect.LoadPage(LoadDirection.PREPEND, PageKey(0))))
        }

        @Test
        fun `a prepended page is merged before the existing items`() {
            val loading = state(items(3, 4), prevKey = PageKey(0), prepend = LoadState.Loading)
            val r = reduce(loading, PagingEvent.PageLoaded(LoadDirection.PREPEND, items(1, 2), nextKey = null, prevKey = null))
            assertEquals(items(1, 2, 3, 4), r.state.items)
        }
    }

    // ------------------------------------------------------------- error & retry

    @Nested
    inner class ErrorAndRetry {

        @Test
        fun `an append failure moves append to error and keeps the loaded items`() {
            val loading = state(items(1, 2), append = LoadState.Loading)
            val r = reduce(loading, PagingEvent.LoadFailed(LoadDirection.APPEND, "io"))
            assertEquals(LoadState.Error("io"), r.state.append)
            assertEquals(items(1, 2), r.state.items, "an append error must not blank the list")
        }

        @Test
        fun `load more while append is in error is a no-op — you must retry`() {
            val r = reduce(state(items(1, 2), append = LoadState.Error("io")), PagingEvent.LoadMore)
            assertTrue(r.effects.isEmpty())
        }

        @Test
        fun `retry re-requests the failed direction`() {
            val errored = state(items(1, 2), nextKey = PageKey(1), append = LoadState.Error("io"))
            val r = reduce(errored, PagingEvent.Retry(LoadDirection.APPEND))
            assertEquals(LoadState.Loading, r.state.append)
            assertTrue(r.effects.contains(PagingEffect.LoadPage(LoadDirection.APPEND, PageKey(1))))
        }

        @Test
        fun `a refresh error does not clear the already-loaded items`() {
            val loading = state(items(1, 2), refresh = LoadState.Loading)
            val r = reduce(loading, PagingEvent.LoadFailed(LoadDirection.REFRESH, "io"))
            assertIs<LoadState.Error>(r.state.refresh)
            assertEquals(items(1, 2), r.state.items)
        }
    }
}
