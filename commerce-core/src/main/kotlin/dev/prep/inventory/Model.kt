package dev.prep.inventory

/**
 * The availability of one SKU.
 *
 * The two distinctions that matter:
 *  - [Unknown] is not [OutOfStock]. A stock count you failed to fetch is not a stock of zero;
 *    render "out of stock" over an unknown count and you kill a sale that was there.
 *  - [Reserved] is not sold. Units you hold in a reservation are subtracted from what others
 *    can buy, but they are not gone until [InventoryEvent.Purchase] consumes them.
 */
sealed interface StockState {
    /** Never fetched, or the last fetch failed. We simply do not know. */
    data object Unknown : StockState

    /** [count] units are buyable right now. Always `> 0`. */
    data class Available(val count: Int) : StockState

    /** Confirmed zero units. */
    data object OutOfStock : StockState

    /**
     * We hold [mine] units in a reservation until [expiresAtEpochMs]; [available] is what is
     * left for everyone else.
     */
    data class Reserved(
        val available: Int,
        val mine: Int,
        val expiresAtEpochMs: Long,
    ) : StockState
}

sealed interface InventoryEvent {
    /** A fresh count came back from the backend. */
    data class StockFetched(val count: Int) : InventoryEvent

    /** The fetch failed. Must NOT be read as zero stock. */
    data object FetchFailed : InventoryEvent

    /** Hold [qty] units for [ttlMs] from [atEpochMs]. Rejected if we can't cover it. */
    data class Reserve(val qty: Int, val atEpochMs: Long, val ttlMs: Long) : InventoryEvent

    /** Give the held units back. */
    data object ReleaseReservation : InventoryEvent

    /** A timer fired; expire the reservation if [atEpochMs] is past its deadline. */
    data class ReservationExpired(val atEpochMs: Long) : InventoryEvent

    /** Consume [qty] units (from a reservation if held, else directly). */
    data class Purchase(val qty: Int) : InventoryEvent
}
