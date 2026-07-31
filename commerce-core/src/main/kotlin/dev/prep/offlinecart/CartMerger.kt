package dev.prep.offlinecart

/**
 * Pure three-way merge of a cart: (base, local, server) -> merged + conflicts.
 *
 * The device went offline, the user edited their cart, and meanwhile the server cart changed
 * too (another device, a promotion, a stock removal). On reconnect you cannot just overwrite
 * one with the other — both are real edits. This is a git-style three-way merge.
 *
 * Per SKU, with b = base qty, l = local qty, s = server qty (absent = 0):
 *
 *  - `l == s`           → agree; take it. No conflict.
 *  - `l == b`           → only the server changed; fast-forward to `s`. No conflict.
 *  - `s == b`           → only the device changed; fast-forward to `l`. No conflict.
 *  - otherwise          → both changed differently. CONFLICT: resolve to `max(l, s)` (never
 *                         silently drop a user's add) and record it so the UI can surface it.
 *
 * A resolved quantity of 0 means the line is gone — omit it from [MergeResult.merged].
 *
 * Keep it pure and deterministic.
 */
object CartMerger {

    fun merge(base: CartSnapshot, local: CartSnapshot, server: CartSnapshot): MergeResult {
        TODO("Session 4: implement me — read CartMergerTest first, it is the spec")
    }
}
