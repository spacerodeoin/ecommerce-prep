package dev.prep.feed

import org.junit.jupiter.api.Nested
import org.junit.jupiter.api.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/**
 * This suite IS the spec. The theme: **a ranked feed is a view that must not repeat or clump**
 * — dedup by product, cap any one seller's run, and stay stable so an unchanged input doesn't
 * reshuffle under the user.
 */
class FeedRankerTest {

    private fun c(id: String, seller: String, score: Double) = Candidate(id, seller, score)

    private fun maxStreak(list: List<Candidate>): Int {
        var best = 0
        var run = 0
        var prev: String? = null
        list.forEach {
            run = if (it.seller == prev) run + 1 else 1
            prev = it.seller
            if (run > best) best = run
        }
        return best
    }

    // ---------------------------------------------------------------- ranking

    @Nested
    inner class Ranking {

        @Test
        fun `candidates sort by score descending`() {
            val r = FeedRanker.rank(listOf(c("a", "s1", 5.0), c("b", "s2", 10.0), c("c", "s3", 7.0)))
            assertEquals(listOf("b", "c", "a"), r.map { it.id })
        }

        @Test
        fun `equal scores keep input order for a stable feed`() {
            val r = FeedRanker.rank(listOf(c("a", "s1", 5.0), c("b", "s2", 5.0)))
            assertEquals(listOf("a", "b"), r.map { it.id })
        }

        @Test
        fun `the same input always produces the same output`() {
            val input = listOf(c("a", "s1", 9.0), c("b", "s1", 9.0), c("c", "s2", 8.0), c("d", "s1", 7.0))
            assertEquals(FeedRanker.rank(input), FeedRanker.rank(input))
        }
    }

    // ------------------------------------------------------------------ dedup

    @Nested
    inner class Dedup {

        @Test
        fun `a duplicate product id is kept once, at its higher score`() {
            val r = FeedRanker.rank(listOf(c("p1", "s1", 4.0), c("p1", "s1", 9.0), c("p2", "s2", 6.0)))
            assertEquals(listOf("p1", "p2"), r.map { it.id })
            assertEquals(9.0, r.first { it.id == "p1" }.score)
        }
    }

    // ------------------------------------------------------------- diversity

    @Nested
    inner class Diversity {

        @Test
        fun `no seller appears more than the allowed number of times in a row`() {
            // Three from s1 top the score order; one from s2 must be pulled up to break the run.
            val r = FeedRanker.rank(
                listOf(
                    c("x1", "s1", 10.0),
                    c("x2", "s1", 9.0),
                    c("x3", "s1", 8.0),
                    c("y1", "s2", 7.0),
                ),
                maxStreak = 2,
            )
            assertEquals(listOf("x1", "x2", "y1", "x3"), r.map { it.id })
            assertTrue(maxStreak(r) <= 2)
        }

        @Test
        fun `an unavoidable streak is emitted rather than dropped or looped`() {
            val input = listOf(c("x1", "s1", 3.0), c("x2", "s1", 2.0), c("x3", "s1", 1.0))
            val r = FeedRanker.rank(input, maxStreak = 2)
            assertEquals(3, r.size, "everything is still there; we just couldn't diversify")
            assertEquals(setOf("x1", "x2", "x3"), r.map { it.id }.toSet())
        }
    }
}
