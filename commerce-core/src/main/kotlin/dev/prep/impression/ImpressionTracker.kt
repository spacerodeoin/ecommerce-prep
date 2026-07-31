package dev.prep.impression

/**
 * Pure impression logic. No timers — visibility frames arrive as events with timestamps.
 *
 * Rules the tests encode:
 *
 *  1. An item below [VIEWABILITY_THRESHOLD] is not dwelling and never logs.
 *  2. An item at/above the threshold must stay so for [DWELL_MS] before it logs — a frame that
 *     crosses the threshold starts the clock; one at least `DWELL_MS` later fires it.
 *  3. Dropping below the threshold resets the dwell clock.
 *  4. An item logs at most once per session (dedup via `logged`).
 *  5. `batch` chunks a list of impressions into upload batches of at most `size`.
 *
 * Keep it pure.
 */
object ImpressionTracker {

    const val VIEWABILITY_THRESHOLD: Double = 0.5
    const val DWELL_MS: Long = 1_000

    fun reduce(state: ImpressionState, event: ImpressionEvent): ImpressionResult {
        TODO("Session 11: implement me — read ImpressionTrackerTest first, it is the spec")
    }

    /** Chunk impressions into batches of at most [size] for upload. */
    fun batch(impressions: List<ItemId>, size: Int): List<List<ItemId>> {
        TODO("Session 11: implement me")
    }
}
