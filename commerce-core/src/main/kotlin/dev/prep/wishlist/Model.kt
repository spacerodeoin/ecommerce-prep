package dev.prep.wishlist

@JvmInline
value class Sku(val value: String)

/**
 * The sync status of a wishlist entry. The two `PENDING_*` states are the whole session: an
 * optimistic mutation that has rendered but the server has not confirmed. Treat it as
 * confirmed and a failed write leaves a lie on screen; hide it entirely and the UI flickers.
 */
enum class WishStatus {
    /** The server agrees this item is wishlisted. */
    CONFIRMED,

    /** Optimistically added; the add request is in flight. Rendered as wishlisted. */
    PENDING_ADD,

    /** Optimistically removed; the remove request is in flight. Rendered as NOT wishlisted. */
    PENDING_REMOVE,
}

/**
 * The wishlist. [isWishlisted] is what the UI paints: an item counts as wishlisted while its
 * add is pending, and as gone while its remove is pending — that is the optimism.
 */
data class Wishlist(val items: Map<Sku, WishStatus> = emptyMap()) {
    fun isWishlisted(sku: Sku): Boolean =
        items[sku] == WishStatus.CONFIRMED || items[sku] == WishStatus.PENDING_ADD

    companion object { val EMPTY = Wishlist() }
}

sealed interface WishlistEvent {
    /** User tapped the heart to add. */
    data class AddRequested(val sku: Sku) : WishlistEvent

    /** User tapped the heart to remove. */
    data class RemoveRequested(val sku: Sku) : WishlistEvent

    data class AddConfirmed(val sku: Sku) : WishlistEvent
    data class AddFailed(val sku: Sku) : WishlistEvent
    data class RemoveConfirmed(val sku: Sku) : WishlistEvent
    data class RemoveFailed(val sku: Sku) : WishlistEvent

    /** The server's authoritative set of wishlisted SKUs, for reconciliation. */
    data class ServerSync(val confirmed: Set<Sku>) : WishlistEvent
}
