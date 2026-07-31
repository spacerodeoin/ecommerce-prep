package dev.prep.feed

/**
 * Pure feed ranker: score → dedup → diversify. Deterministic.
 *
 * Rules the tests encode:
 *
 *  1. Sort by [Candidate.score] descending; ties keep input order (stable), so identical
 *     inputs produce identical outputs.
 *  2. Dedup by [Candidate.id], keeping the highest-scored occurrence.
 *  3. Diversity: never more than [maxStreak] candidates from the same [Candidate.seller] in a
 *     row — greedily pull the next eligible different-seller candidate forward to break a run.
 *  4. If a streak is unavoidable (nothing else left), emit anyway — never loop, never drop.
 *
 * Keep it pure and total.
 */
object FeedRanker {

    fun rank(candidates: List<Candidate>, maxStreak: Int = 2): List<Candidate> {
        TODO("Session 12: implement me — read FeedRankerTest first, it is the spec")
    }
}
