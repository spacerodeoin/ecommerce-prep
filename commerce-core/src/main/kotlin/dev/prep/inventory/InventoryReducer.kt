package dev.prep.inventory

/**
 * Pure function: (current stock state, event) -> new stock state.
 *
 * Rules the tests encode:
 *
 *  1. `FetchFailed` NEVER produces `OutOfStock`. From `Unknown` it stays `Unknown`; from a
 *     known state it keeps the last known count (stale, not zero).
 *  2. `StockFetched(0)` is `OutOfStock`; `> 0` is `Available`.
 *  3. `Reserve` succeeds only when the available count covers it — otherwise the state is
 *     unchanged (oversell prevention). You cannot reserve from `Unknown` or `OutOfStock`.
 *  4. A reservation returns its units on `ReleaseReservation` or once
 *     `ReservationExpired.atEpochMs` passes the deadline (not before).
 *  5. `Purchase` consumes reserved units first; only a purchased unit truly leaves inventory.
 *
 * Keep it pure. Every timestamp arrives in the event.
 */
object InventoryReducer {

    fun reduce(state: StockState, event: InventoryEvent): StockState {
        TODO("Session 5: implement me — read InventoryReducerTest first, it is the spec")
    }
}
