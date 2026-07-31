package dev.prep.feed

/**
 * A feed candidate. [id] is the product identity (for dedup), [seller] drives diversity, and
 * [score] drives the ranking. Higher score ranks first.
 */
data class Candidate(
    val id: String,
    val seller: String,
    val score: Double,
)
