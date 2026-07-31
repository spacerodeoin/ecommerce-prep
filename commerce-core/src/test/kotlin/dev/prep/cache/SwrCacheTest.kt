package dev.prep.cache

import org.junit.jupiter.api.Nested
import org.junit.jupiter.api.Test
import kotlin.test.assertEquals

/**
 * This suite IS the spec. The theme: **stale is not wrong.** A slightly old value shown
 * instantly, refreshed underneath, beats a blank screen waiting on the network.
 */
class SwrCacheTest {

    private val t0 = 1_785_000_000_000L
    private val policy = CachePolicy(softTtlMs = 10_000, hardTtlMs = 60_000)

    private fun entry(value: String, storedAt: Long) = CacheEntry(value, storedAt)

    // --------------------------------------------------------------------- read

    @Nested
    inner class Read {

        @Test
        fun `no entry is a miss`() {
            assertEquals(CacheRead.Miss, SwrCache.read<String>(null, t0, policy))
        }

        @Test
        fun `a fresh entry is a hit that does not revalidate`() {
            val r = SwrCache.read(entry("v", t0), nowEpochMs = t0 + 5_000, policy = policy)
            assertEquals(CacheRead.Hit("v", stale = false), r)
        }

        @Test
        fun `a stale-but-usable entry is served AND marked for revalidation`() {
            val r = SwrCache.read(entry("v", t0), nowEpochMs = t0 + 30_000, policy = policy)
            assertEquals(CacheRead.Hit("v", stale = true), r)
        }

        @Test
        fun `an entry past the hard TTL is a miss`() {
            val r = SwrCache.read(entry("v", t0), nowEpochMs = t0 + 61_000, policy = policy)
            assertEquals(CacheRead.Miss, r)
        }

        @Test
        fun `exactly at the soft TTL the entry is stale`() {
            val r = SwrCache.read(entry("v", t0), nowEpochMs = t0 + 10_000, policy = policy)
            assertEquals(CacheRead.Hit("v", stale = true), r)
        }

        @Test
        fun `exactly at the hard TTL the entry is a miss`() {
            val r = SwrCache.read(entry("v", t0), nowEpochMs = t0 + 60_000, policy = policy)
            assertEquals(CacheRead.Miss, r)
        }
    }

    // ------------------------------------------------- revalidation failure

    @Nested
    inner class OnError {

        @Test
        fun `a failed revalidation keeps serving a still-usable value`() {
            val r = SwrCache.onRevalidationError(entry("v", t0), nowEpochMs = t0 + 30_000, policy = policy)
            assertEquals(ErrorRead.KeepServing("v"), r, "a failed refresh must not blank the screen")
        }

        @Test
        fun `a failed revalidation on an expired value fails`() {
            val r = SwrCache.onRevalidationError(entry("v", t0), nowEpochMs = t0 + 61_000, policy = policy)
            assertEquals(ErrorRead.Fail, r)
        }

        @Test
        fun `a failed revalidation with nothing cached fails`() {
            assertEquals(ErrorRead.Fail, SwrCache.onRevalidationError<String>(null, t0, policy))
        }
    }

    // -------------------------------------------------------------------- store

    @Nested
    inner class Store {

        @Test
        fun `a freshly stored value reads back as fresh`() {
            val stored = SwrCache.store("v", t0)
            assertEquals(CacheRead.Hit("v", stale = false), SwrCache.read(stored, t0 + 1_000, policy))
        }
    }
}
