package dev.prep.offlinecart

import org.junit.jupiter.api.Nested
import org.junit.jupiter.api.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/**
 * This suite IS the spec. The theme: **the on-device cart and the server cart are two truths
 * to reconcile, not one to overwrite** — and a genuine conflict is surfaced, never swallowed.
 */
class CartMergerTest {

    private fun sku(s: String) = Sku(s)
    private fun cart(vararg pairs: Pair<String, Int>) = pairs.associate { (s, q) -> sku(s) to q }

    private fun merge(base: CartSnapshot, local: CartSnapshot, server: CartSnapshot) =
        CartMerger.merge(base, local, server)

    // ----------------------------------------------------------- no-conflict merges

    @Nested
    inner class FastForwards {

        @Test
        fun `two sides that agree merge with no conflict`() {
            val r = merge(cart("a" to 1), cart("a" to 1), cart("a" to 1))
            assertEquals(cart("a" to 1), r.merged)
            assertTrue(r.conflicts.isEmpty())
        }

        @Test
        fun `a local-only change fast-forwards to local`() {
            // base 1, device bumped to 3, server untouched.
            val r = merge(cart("a" to 1), cart("a" to 3), cart("a" to 1))
            assertEquals(cart("a" to 3), r.merged)
            assertTrue(r.conflicts.isEmpty())
        }

        @Test
        fun `a server-only change fast-forwards to server`() {
            val r = merge(cart("a" to 1), cart("a" to 1), cart("a" to 4))
            assertEquals(cart("a" to 4), r.merged)
            assertTrue(r.conflicts.isEmpty())
        }

        @Test
        fun `an item added only on the server appears with no conflict`() {
            val r = merge(cart(), cart(), cart("b" to 2))
            assertEquals(cart("b" to 2), r.merged)
            assertTrue(r.conflicts.isEmpty())
        }

        @Test
        fun `an item added only on the device appears with no conflict`() {
            val r = merge(cart(), cart("c" to 5), cart())
            assertEquals(cart("c" to 5), r.merged)
            assertTrue(r.conflicts.isEmpty())
        }

        @Test
        fun `a local-only removal fast-forwards to removed`() {
            val r = merge(cart("a" to 2), cart(), cart("a" to 2))
            assertEquals(cart(), r.merged, "the device removed it and the server didn't touch it")
            assertTrue(r.conflicts.isEmpty())
        }

        @Test
        fun `both sides removing the item leaves it gone with no conflict`() {
            val r = merge(cart("a" to 2), cart(), cart())
            assertEquals(cart(), r.merged)
            assertTrue(r.conflicts.isEmpty())
        }
    }

    // ------------------------------------------------------- conflicts are surfaced

    @Nested
    inner class Conflicts {

        @Test
        fun `both sides changing the same line differently is a conflict resolved to the max`() {
            val r = merge(cart("a" to 1), cart("a" to 2), cart("a" to 3))
            assertEquals(cart("a" to 3), r.merged, "never silently drop the larger intent")
            assertEquals(
                listOf(Conflict(sku("a"), base = 1, local = 2, server = 3, resolved = 3)),
                r.conflicts,
            )
        }

        @Test
        fun `a device removal that races a server increase is a surfaced conflict, not a silent drop`() {
            // The user removed it; another device bumped it. Keep it (max), but tell them.
            val r = merge(cart("a" to 2), cart("a" to 0), cart("a" to 3))
            assertEquals(cart("a" to 3), r.merged)
            assertEquals(
                listOf(Conflict(sku("a"), base = 2, local = 0, server = 3, resolved = 3)),
                r.conflicts,
            )
        }

        @Test
        fun `a conflict carries every side so the UI can explain it`() {
            val r = merge(cart("a" to 5), cart("a" to 1), cart("a" to 9))
            val c = r.conflicts.single()
            assertEquals(5, c.base)
            assertEquals(1, c.local)
            assertEquals(9, c.server)
            assertEquals(9, c.resolved)
        }
    }
}
