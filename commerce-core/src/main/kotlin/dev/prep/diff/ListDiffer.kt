package dev.prep.diff

/**
 * Pure minimal-ish diff between two keyed lists, DiffUtil-style.
 *
 * Rules the tests encode:
 *
 *  1. An id in old but not new → `removed`. An id in new but not old → `inserted` (at its new
 *     index).
 *  2. A common id whose content differs → `changed` — NOT a remove + insert. (identity is the
 *     id; content is the payload.)
 *  3. A different id at the same slot is an identity change → remove + insert, not a change.
 *  4. Common ids whose relative order changed → `moved`. Use the longest common subsequence of
 *     the common ids: the items NOT on it are the ones that moved (from old index to new index).
 *  5. A removal that merely shifts later items down is not a move — only a real reorder is.
 *
 * Keep it pure and deterministic.
 */
object ListDiffer {

    fun computeDiff(old: List<DiffItem>, new: List<DiffItem>): DiffResult {
        TODO("Session 8: implement me — read ListDifferTest first, it is the spec")
    }
}
