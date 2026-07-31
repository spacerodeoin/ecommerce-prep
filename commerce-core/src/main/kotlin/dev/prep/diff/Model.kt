package dev.prep.diff

/**
 * A list row. [id] is *identity* (which product this is); [content] is what's rendered
 * (price, badge, title). The whole session turns on keeping these apart: a row with the same
 * [id] and new [content] has *changed*, it was not removed-and-reinserted.
 */
data class DiffItem(val id: String, val content: String)

/** An item that appeared, at its index in the new list. */
data class Insertion(val item: DiffItem, val index: Int)

/** An item whose content changed, identified by its stable id. */
data class Change(val id: String, val newContent: String)

/** An item that stayed but moved, from its old index to its new index. */
data class Move(val id: String, val fromIndex: Int, val toIndex: Int)

/**
 * The diff between two lists. Four buckets, because they animate differently: a remove fades
 * out, an insert fades in, a change rebinds in place, a move slides. Collapse a move or a
 * change into remove+insert and the row loses its identity — its scroll position, its
 * expand/collapse state, its running animation all reset.
 */
data class DiffResult(
    val removed: List<String> = emptyList(),
    val inserted: List<Insertion> = emptyList(),
    val changed: List<Change> = emptyList(),
    val moved: List<Move> = emptyList(),
) {
    val isEmpty: Boolean get() = removed.isEmpty() && inserted.isEmpty() && changed.isEmpty() && moved.isEmpty()
}
