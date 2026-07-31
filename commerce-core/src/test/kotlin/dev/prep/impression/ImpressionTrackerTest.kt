package dev.prep.impression

import org.junit.jupiter.api.Nested
import org.junit.jupiter.api.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/**
 * This suite IS the spec. The theme: **a view you didn't confirm visible is not an
 * impression** — half the pixels for a full second, counted once.
 */
class ImpressionTrackerTest {

    private val t0 = 1_785_000_000_000L
    private fun id(s: String) = ItemId(s)

    /** Run a sequence of visibility frames, collecting every effect emitted. */
    private fun run(vararg frames: Triple<String, Double, Long>): List<ImpressionEffect> {
        var state = ImpressionState()
        val effects = mutableListOf<ImpressionEffect>()
        frames.forEach { (item, fraction, at) ->
            val r = ImpressionTracker.reduce(state, ImpressionEvent.VisibilityChanged(id(item), fraction, at))
            state = r.state
            effects += r.effects
        }
        return effects
    }

    // ------------------------------------------------------------- viewability

    @Nested
    inner class Viewability {

        @Test
        fun `an item under the threshold never logs`() {
            val effects = run(Triple("a", 0.4, t0), Triple("a", 0.45, t0 + 2_000))
            assertTrue(effects.isEmpty())
        }

        @Test
        fun `an item visible for less than the dwell does not log yet`() {
            val effects = run(Triple("a", 0.6, t0), Triple("a", 0.6, t0 + 500))
            assertTrue(effects.isEmpty(), "half a second is not a full second")
        }

        @Test
        fun `an item visible for at least the dwell logs one impression`() {
            val effects = run(Triple("a", 0.6, t0), Triple("a", 0.6, t0 + ImpressionTracker.DWELL_MS))
            assertEquals(listOf(ImpressionEffect.LogImpression(id("a"))), effects)
        }

        @Test
        fun `dropping below the threshold resets the dwell clock`() {
            val effects = run(
                Triple("a", 0.6, t0),            // start dwell
                Triple("a", 0.3, t0 + 500),      // scrolled away — reset
                Triple("a", 0.6, t0 + 1_000),    // start again
                Triple("a", 0.6, t0 + 1_400),    // only 400 ms since restart
            )
            assertTrue(effects.isEmpty(), "the dwell restarts when it leaves the viewport")
        }
    }

    // ------------------------------------------------------------------ dedup

    @Nested
    inner class Dedup {

        @Test
        fun `an item logs at most once per session`() {
            val effects = run(
                Triple("a", 0.6, t0),
                Triple("a", 0.6, t0 + 1_000),        // logs here
                Triple("a", 0.6, t0 + 5_000),        // scrolled back later — must NOT re-log
            )
            assertEquals(listOf(ImpressionEffect.LogImpression(id("a"))), effects)
        }
    }

    // ------------------------------------------------------------------ batch

    @Nested
    inner class Batch {

        @Test
        fun `impressions chunk into batches of at most the given size`() {
            val batches = ImpressionTracker.batch(listOf(id("a"), id("b"), id("c"), id("d"), id("e")), size = 2)
            assertEquals(listOf(listOf(id("a"), id("b")), listOf(id("c"), id("d")), listOf(id("e"))), batches)
        }

        @Test
        fun `batching nothing yields no batches`() {
            assertEquals(emptyList(), ImpressionTracker.batch(emptyList(), size = 10))
        }
    }
}
