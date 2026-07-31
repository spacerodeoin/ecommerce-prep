package dev.prep.cache

/** A cached value with the wall-clock time it was stored. */
data class CacheEntry<T>(val value: T, val storedAtEpochMs: Long)

/**
 * Two TTLs, which is the whole idea.
 *  - [softTtlMs]: within this, the value is *fresh* — serve it, do nothing else.
 *  - [hardTtlMs]: between soft and hard, the value is *stale but usable* — serve it AND kick off
 *    a background revalidation. Past hard, it is too old to show.
 */
data class CachePolicy(val softTtlMs: Long, val hardTtlMs: Long) {
    init { require(softTtlMs <= hardTtlMs) { "soft TTL must not exceed hard TTL" } }
}

/**
 * What to render for a read, and whether to refresh underneath.
 *
 * `Hit(value, stale = true)` is the point of the whole session: the screen paints instantly
 * from the stale value while a fetch runs in the background. **Stale is not wrong** — blocking
 * the product page on a network round-trip you didn't need is the worse failure.
 */
sealed interface CacheRead<out T> {
    /** Nothing usable cached. Fetch (and block the UI on it, if you must).*/
    data object Miss : CacheRead<Nothing>
    data class Hit<T>(val value: T, val stale: Boolean) : CacheRead<T>
}

/** What to do when a revalidation *fails*. */
sealed interface ErrorRead<out T> {
    /** Keep showing the last good value — a failed refresh must not blank the screen. */
    data class KeepServing<T>(val value: T) : ErrorRead<T>

    /** Nothing usable is left; surface the error. */
    data object Fail : ErrorRead<Nothing>
}
