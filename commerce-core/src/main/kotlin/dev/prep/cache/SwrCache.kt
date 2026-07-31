package dev.prep.cache

/**
 * Pure stale-while-revalidate decision logic. No I/O — the caller performs the fetch and the
 * storage; this decides what to show and when to refresh.
 *
 * Rules the tests encode:
 *
 *  1. No entry → `Miss`.
 *  2. age `< softTtlMs` → `Hit(value, stale = false)` — serve, no fetch.
 *  3. `softTtlMs <= age < hardTtlMs` → `Hit(value, stale = true)` — serve AND revalidate.
 *  4. age `>= hardTtlMs` → `Miss` — too old to show.
 *  5. On a revalidation failure: within the hard TTL → `KeepServing(value)`; otherwise `Fail`.
 *
 * Boundaries: exactly `softTtlMs` is stale; exactly `hardTtlMs` is a miss.
 *
 * Keep it pure.
 */
object SwrCache {

    fun <T> read(entry: CacheEntry<T>?, nowEpochMs: Long, policy: CachePolicy): CacheRead<T> {
        TODO("Session 9: implement me — read SwrCacheTest first, it is the spec")
    }

    fun <T> onRevalidationError(entry: CacheEntry<T>?, nowEpochMs: Long, policy: CachePolicy): ErrorRead<T> {
        TODO("Session 9: implement me")
    }

    /** Store a freshly fetched value. Provided — the trivial part. */
    fun <T> store(value: T, nowEpochMs: Long): CacheEntry<T> = CacheEntry(value, nowEpochMs)
}
