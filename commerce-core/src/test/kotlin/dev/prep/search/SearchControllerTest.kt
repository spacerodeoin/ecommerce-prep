package dev.prep.search

import app.cash.turbine.test
import kotlinx.coroutines.test.runTest
import org.junit.jupiter.api.Nested
import org.junit.jupiter.api.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertTrue

/**
 * This suite IS the spec. It runs on virtual time (`runTest`) with Turbine, so debounce and
 * cancellation are deterministic. The theme: **a result from a query the user already changed
 * is not the current result** — the pipeline coalesces bursts and lets the latest input win.
 */
class SearchControllerTest {

    private fun item(i: Int) = Item("id$i", "title$i")

    private class FakeSearchEngine(
        var result: List<Item> = emptyList(),
        var error: Throwable? = null,
    ) : SearchEngine {
        val searched = mutableListOf<SearchQuery>()
        override suspend fun search(query: SearchQuery): List<Item> {
            searched += query
            error?.let { throw it }
            return result
        }
    }

    // ---------------------------------------------------------------- idle

    @Nested
    inner class Idle {

        @Test
        fun `a blank input is idle and never hits the network`() = runTest {
            val engine = FakeSearchEngine(result = listOf(item(1)))
            SearchController(engine).state().test {
                assertEquals(SearchState.Idle, awaitItem())
                cancelAndIgnoreRemainingEvents()
            }
            assertTrue(engine.searched.isEmpty(), "a blank query must not search")
        }
    }

    // --------------------------------------------------------------- results

    @Nested
    inner class Results {

        @Test
        fun `a query emits loading then success carrying its query`() = runTest {
            val engine = FakeSearchEngine(result = listOf(item(1), item(2)))
            val c = SearchController(engine)
            c.state().test {
                assertEquals(SearchState.Idle, awaitItem())
                c.setQuery("shoes")
                assertIs<SearchState.Loading>(awaitItem())
                val success = assertIs<SearchState.Success>(awaitItem())
                assertEquals(listOf(item(1), item(2)), success.items)
                assertEquals("shoes", success.query.text)
                cancelAndIgnoreRemainingEvents()
            }
        }

        @Test
        fun `no results emits empty, not success`() = runTest {
            val c = SearchController(FakeSearchEngine(result = emptyList()))
            c.state().test {
                assertEquals(SearchState.Idle, awaitItem())
                c.setQuery("zzzz")
                assertIs<SearchState.Loading>(awaitItem())
                assertIs<SearchState.Empty>(awaitItem())
                cancelAndIgnoreRemainingEvents()
            }
        }

        @Test
        fun `a search failure emits error`() = runTest {
            val c = SearchController(FakeSearchEngine(error = RuntimeException("boom")))
            c.state().test {
                assertEquals(SearchState.Idle, awaitItem())
                c.setQuery("shoes")
                assertIs<SearchState.Loading>(awaitItem())
                val error = assertIs<SearchState.Error>(awaitItem())
                assertTrue(error.reason.contains("boom"), "got ${error.reason}")
                cancelAndIgnoreRemainingEvents()
            }
        }
    }

    // ------------------------------------------------------- debounce & latest-wins

    @Nested
    inner class DebounceAndLatestWins {

        @Test
        fun `a burst of keystrokes collapses into a single search for the last one`() = runTest {
            val engine = FakeSearchEngine(result = listOf(item(1)))
            val c = SearchController(engine)
            c.state().test {
                assertEquals(SearchState.Idle, awaitItem())
                c.setQuery("s")
                c.setQuery("sh")
                c.setQuery("sho")
                c.setQuery("shoes")
                assertIs<SearchState.Loading>(awaitItem())
                assertIs<SearchState.Success>(awaitItem())
                cancelAndIgnoreRemainingEvents()
            }
            assertEquals(1, engine.searched.size, "debounce must coalesce the burst; searched=${engine.searched}")
            assertEquals("shoes", engine.searched.single().text)
        }

        @Test
        fun `changing sort re-runs the search`() = runTest {
            val engine = FakeSearchEngine(result = listOf(item(1)))
            val c = SearchController(engine)
            c.state().test {
                assertEquals(SearchState.Idle, awaitItem())
                c.setQuery("shoes")
                assertIs<SearchState.Loading>(awaitItem())
                assertIs<SearchState.Success>(awaitItem())
                c.setSort(Sort.PRICE_ASC)
                assertIs<SearchState.Loading>(awaitItem())
                assertIs<SearchState.Success>(awaitItem())
                cancelAndIgnoreRemainingEvents()
            }
            assertEquals(2, engine.searched.size)
            assertEquals(Sort.PRICE_ASC, engine.searched.last().sort)
        }
    }

    // ------------------------------------------------- filters are a search too

    @Nested
    inner class FiltersAreASearch {

        @Test
        fun `setting a filter searches even with blank text`() = runTest {
            val engine = FakeSearchEngine(result = listOf(item(1)))
            val c = SearchController(engine)
            c.state().test {
                assertEquals(SearchState.Idle, awaitItem())
                c.setFilters(setOf(Filter("brand:nike")))
                assertIs<SearchState.Loading>(awaitItem())
                assertIs<SearchState.Success>(awaitItem())
                cancelAndIgnoreRemainingEvents()
            }
            assertEquals(setOf(Filter("brand:nike")), engine.searched.last().filters)
        }
    }
}
