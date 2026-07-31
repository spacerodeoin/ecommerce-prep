package dev.prep.offlinecart

/** Stock-keeping unit. */
@JvmInline
value class Sku(val value: String)

/**
 * A cart snapshot as a quantity per SKU. An absent SKU means quantity zero. Three of these
 * drive the merge: the [base] both sides last agreed on, the [local] device's version, and
 * the [server] version.
 */
typealias CartSnapshot = Map<Sku, Int>

/**
 * A per-SKU conflict: both the device and the server changed the same line away from the base
 * in different directions. It is recorded, not swallowed — the UI must be able to tell the
 * user "your cart changed on another device" instead of silently picking a winner.
 */
data class Conflict(
    val sku: Sku,
    val base: Int,
    val local: Int,
    val server: Int,
    val resolved: Int,
)

/** The merged cart plus every conflict that had to be resolved to produce it. */
data class MergeResult(
    val merged: CartSnapshot,
    val conflicts: List<Conflict>,
)
