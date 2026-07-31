package dev.prep.wishlist

import org.junit.jupiter.api.Nested
import org.junit.jupiter.api.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

/**
 * This suite IS the spec. The theme: **an optimistic state is not a confirmed one** — it
 * renders instantly, but a failure must roll it back to the server's truth.
 */
class WishlistReducerTest {

    private fun sku(s: String) = Sku(s)
    private fun reduce(w: Wishlist, e: WishlistEvent) = WishlistReducer.reduce(w, e)
    private fun of(vararg pairs: Pair<String, WishStatus>) = Wishlist(pairs.associate { (s, st) -> sku(s) to st })

    // ------------------------------------------------------------- optimism

    @Nested
    inner class Optimism {

        @Test
        fun `add renders as wishlisted immediately, pending confirmation`() {
            val w = reduce(Wishlist.EMPTY, WishlistEvent.AddRequested(sku("a")))
            assertEquals(WishStatus.PENDING_ADD, w.items[sku("a")])
            assertTrue(w.isWishlisted(sku("a")))
        }

        @Test
        fun `remove renders as gone immediately, pending confirmation`() {
            val w = reduce(of("a" to WishStatus.CONFIRMED), WishlistEvent.RemoveRequested(sku("a")))
            assertEquals(WishStatus.PENDING_REMOVE, w.items[sku("a")])
            assertFalse(w.isWishlisted(sku("a")), "the heart is empty even though the server hasn't confirmed")
        }
    }

    // ------------------------------------------------------------- confirmation

    @Nested
    inner class Confirmation {

        @Test
        fun `a confirmed add becomes confirmed`() {
            val w = reduce(of("a" to WishStatus.PENDING_ADD), WishlistEvent.AddConfirmed(sku("a")))
            assertEquals(WishStatus.CONFIRMED, w.items[sku("a")])
        }

        @Test
        fun `a confirmed remove drops the item`() {
            val w = reduce(of("a" to WishStatus.PENDING_REMOVE), WishlistEvent.RemoveConfirmed(sku("a")))
            assertFalse(w.items.containsKey(sku("a")))
        }
    }

    // ------------------------------------------------------------- rollback

    @Nested
    inner class Rollback {

        @Test
        fun `a failed add rolls back to not present`() {
            val w = reduce(of("a" to WishStatus.PENDING_ADD), WishlistEvent.AddFailed(sku("a")))
            assertFalse(w.items.containsKey(sku("a")), "it never actually added")
        }

        @Test
        fun `a failed remove rolls back to still wishlisted`() {
            val w = reduce(of("a" to WishStatus.PENDING_REMOVE), WishlistEvent.RemoveFailed(sku("a")))
            assertEquals(WishStatus.CONFIRMED, w.items[sku("a")])
            assertTrue(w.isWishlisted(sku("a")))
        }
    }

    // ------------------------------------------------------------- cancel a pending op

    @Nested
    inner class Cancel {

        @Test
        fun `removing a pending-add cancels it entirely`() {
            val w = reduce(of("a" to WishStatus.PENDING_ADD), WishlistEvent.RemoveRequested(sku("a")))
            assertFalse(w.items.containsKey(sku("a")))
        }

        @Test
        fun `re-adding a pending-remove restores it to confirmed`() {
            val w = reduce(of("a" to WishStatus.PENDING_REMOVE), WishlistEvent.AddRequested(sku("a")))
            assertEquals(WishStatus.CONFIRMED, w.items[sku("a")])
        }
    }

    // ------------------------------------------------------------- reconcile

    @Nested
    inner class Reconcile {

        @Test
        fun `server sync adds a confirmed item we did not have`() {
            val w = reduce(Wishlist.EMPTY, WishlistEvent.ServerSync(setOf(sku("a"))))
            assertEquals(WishStatus.CONFIRMED, w.items[sku("a")])
        }

        @Test
        fun `server sync drops a confirmed item the server no longer has`() {
            val w = reduce(of("a" to WishStatus.CONFIRMED), WishlistEvent.ServerSync(emptySet()))
            assertFalse(w.items.containsKey(sku("a")))
        }

        @Test
        fun `server sync does not clobber a pending add`() {
            val w = reduce(of("b" to WishStatus.PENDING_ADD), WishlistEvent.ServerSync(emptySet()))
            assertEquals(WishStatus.PENDING_ADD, w.items[sku("b")], "an in-flight optimistic add outranks a stale sync")
        }

        @Test
        fun `server sync does not clobber a pending remove even if the server still has it`() {
            val w = reduce(of("c" to WishStatus.PENDING_REMOVE), WishlistEvent.ServerSync(setOf(sku("c"))))
            assertEquals(WishStatus.PENDING_REMOVE, w.items[sku("c")])
        }
    }
}
