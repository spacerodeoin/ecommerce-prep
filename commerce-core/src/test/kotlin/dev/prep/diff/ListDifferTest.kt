package dev.prep.diff

import org.junit.jupiter.api.Nested
import org.junit.jupiter.api.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/**
 * This suite IS the spec. The theme: **a moved or changed row is not a deleted-and-reinserted
 * one** — identity is the id, content is the payload, and the diff must keep them apart.
 */
class ListDifferTest {

    private fun item(id: String, content: String = id) = DiffItem(id, content)
    private fun diff(old: List<DiffItem>, new: List<DiffItem>) = ListDiffer.computeDiff(old, new)

    // ------------------------------------------------------------- no-op & simple

    @Nested
    inner class Simple {

        @Test
        fun `identical lists produce an empty diff`() {
            val list = listOf(item("A"), item("B"))
            assertTrue(diff(list, list).isEmpty)
        }

        @Test
        fun `an appended item is a single insertion at the end`() {
            val r = diff(listOf(item("A"), item("B")), listOf(item("A"), item("B"), item("C")))
            assertEquals(listOf(Insertion(item("C"), 2)), r.inserted)
            assertTrue(r.removed.isEmpty() && r.changed.isEmpty() && r.moved.isEmpty())
        }

        @Test
        fun `an inserted item in the middle lands at its index`() {
            val r = diff(listOf(item("A"), item("C")), listOf(item("A"), item("B"), item("C")))
            assertEquals(listOf(Insertion(item("B"), 1)), r.inserted)
            assertTrue(r.moved.isEmpty(), "shifting C down by an insert is not a move")
        }

        @Test
        fun `a removed item shifts later items without moving them`() {
            val r = diff(listOf(item("A"), item("B"), item("C")), listOf(item("A"), item("C")))
            assertEquals(listOf("B"), r.removed)
            assertTrue(r.moved.isEmpty(), "C moving up because B left is not a reorder")
        }
    }

    // ----------------------------------------------- identity vs content

    @Nested
    inner class IdentityVsContent {

        @Test
        fun `a same-id item with new content is a change, not a remove and insert`() {
            val r = diff(listOf(item("A", "old")), listOf(item("A", "new")))
            assertEquals(listOf(Change("A", "new")), r.changed)
            assertTrue(r.removed.isEmpty() && r.inserted.isEmpty(), "the row kept its identity")
        }

        @Test
        fun `a different id in the same slot is an identity change — remove and insert`() {
            val r = diff(listOf(item("A")), listOf(item("B")))
            assertEquals(listOf("A"), r.removed)
            assertEquals(listOf(Insertion(item("B"), 0)), r.inserted)
            assertTrue(r.changed.isEmpty(), "A and B are different products, not a content change")
        }
    }

    // -------------------------------------------------------------------- moves

    @Nested
    inner class Moves {

        @Test
        fun `a rotation moves the single out-of-order item`() {
            // A,B,C,D -> B,C,D,A : B,C,D stay in order; only A moved to the end.
            val r = diff(
                listOf(item("A"), item("B"), item("C"), item("D")),
                listOf(item("B"), item("C"), item("D"), item("A")),
            )
            assertEquals(listOf(Move("A", fromIndex = 0, toIndex = 3)), r.moved)
            assertTrue(r.removed.isEmpty() && r.inserted.isEmpty() && r.changed.isEmpty())
        }

        @Test
        fun `a move keeps the item's identity rather than deleting and reinserting it`() {
            val r = diff(
                listOf(item("A"), item("B"), item("C"), item("D")),
                listOf(item("B"), item("C"), item("D"), item("A")),
            )
            assertTrue("A" !in r.removed, "a move must not surface as a removal")
            assertTrue(r.inserted.none { it.item.id == "A" }, "a move must not surface as an insertion")
        }
    }
}
