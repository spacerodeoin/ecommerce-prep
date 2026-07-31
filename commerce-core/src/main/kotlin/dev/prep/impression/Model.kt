package dev.prep.impression

@JvmInline
value class ItemId(val value: String)

/**
 * The accumulated impression state.
 *  - [dwelling]: items currently ≥ the viewability threshold, mapped to when they crossed it.
 *  - [logged]: items already counted this session — the dedup set, so one product scrolled
 *    past twice is one impression, not two.
 */
data class ImpressionState(
    val dwelling: Map<ItemId, Long> = emptyMap(),
    val logged: Set<ItemId> = emptySet(),
)

sealed interface ImpressionEvent {
    /** An item's visible fraction changed (a scroll frame). [fraction] is 0.0..1.0. */
    data class VisibilityChanged(val itemId: ItemId, val fraction: Double, val atEpochMs: Long) : ImpressionEvent
}

sealed interface ImpressionEffect {
    /** Fire exactly one impression for [itemId]. */
    data class LogImpression(val itemId: ItemId) : ImpressionEffect
}

data class ImpressionResult(val state: ImpressionState, val effects: List<ImpressionEffect> = emptyList())
