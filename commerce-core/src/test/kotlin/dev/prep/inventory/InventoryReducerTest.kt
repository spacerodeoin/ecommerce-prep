package dev.prep.inventory

import org.junit.jupiter.api.Nested
import org.junit.jupiter.api.Test
import kotlin.test.assertEquals

/**
 * This suite IS the spec. Two themes: **an unknown stock is not a zero stock**, and **a
 * reserved unit is not a sold one**.
 */
class InventoryReducerTest {

    private val t0 = 1_785_000_000_000L
    private fun reduce(state: StockState, event: InventoryEvent) = InventoryReducer.reduce(state, event)

    // -------------------------------------------------- unknown is not out of stock

    @Nested
    inner class UnknownIsNotZero {

        @Test
        fun `a fetch failure from unknown stays unknown, never out of stock`() {
            assertEquals(StockState.Unknown, reduce(StockState.Unknown, InventoryEvent.FetchFailed))
        }

        @Test
        fun `a fetch failure with a known count keeps the last known count`() {
            assertEquals(StockState.Available(5), reduce(StockState.Available(5), InventoryEvent.FetchFailed))
        }

        @Test
        fun `a fetch of zero is out of stock`() {
            assertEquals(StockState.OutOfStock, reduce(StockState.Unknown, InventoryEvent.StockFetched(0)))
        }

        @Test
        fun `a fetch of a positive count is available`() {
            assertEquals(StockState.Available(7), reduce(StockState.Unknown, InventoryEvent.StockFetched(7)))
        }
    }

    // ------------------------------------------------------- reserve & oversell

    @Nested
    inner class ReserveAndOversell {

        @Test
        fun `reserving within the available count holds the units and decrements availability`() {
            val r = reduce(StockState.Available(5), InventoryEvent.Reserve(qty = 2, atEpochMs = t0, ttlMs = 60_000))
            assertEquals(StockState.Reserved(available = 3, mine = 2, expiresAtEpochMs = t0 + 60_000), r)
        }

        @Test
        fun `reserving more than is available is rejected and leaves the state unchanged`() {
            val before = StockState.Available(2)
            assertEquals(before, reduce(before, InventoryEvent.Reserve(qty = 5, atEpochMs = t0, ttlMs = 60_000)))
        }

        @Test
        fun `you cannot reserve from an unknown stock`() {
            assertEquals(StockState.Unknown, reduce(StockState.Unknown, InventoryEvent.Reserve(1, t0, 60_000)))
        }

        @Test
        fun `you cannot reserve from out of stock`() {
            assertEquals(StockState.OutOfStock, reduce(StockState.OutOfStock, InventoryEvent.Reserve(1, t0, 60_000)))
        }
    }

    // ------------------------------------------------------- reservation lifecycle

    @Nested
    inner class ReservationLifecycle {

        @Test
        fun `an expired reservation returns its units to availability`() {
            val reserved = StockState.Reserved(available = 3, mine = 2, expiresAtEpochMs = t0 + 60_000)
            val r = reduce(reserved, InventoryEvent.ReservationExpired(atEpochMs = t0 + 60_001))
            assertEquals(StockState.Available(5), r)
        }

        @Test
        fun `a reservation that has not expired yet is unchanged`() {
            val reserved = StockState.Reserved(available = 3, mine = 2, expiresAtEpochMs = t0 + 60_000)
            assertEquals(reserved, reduce(reserved, InventoryEvent.ReservationExpired(atEpochMs = t0 + 10_000)))
        }

        @Test
        fun `releasing a reservation returns its units`() {
            val reserved = StockState.Reserved(available = 3, mine = 2, expiresAtEpochMs = t0 + 60_000)
            assertEquals(StockState.Available(5), reduce(reserved, InventoryEvent.ReleaseReservation))
        }
    }

    // -------------------------------------------------- reserved is not sold

    @Nested
    inner class Purchase {

        @Test
        fun `purchasing part of a reservation leaves the rest reserved`() {
            val reserved = StockState.Reserved(available = 3, mine = 2, expiresAtEpochMs = t0 + 60_000)
            val r = reduce(reserved, InventoryEvent.Purchase(qty = 1))
            assertEquals(StockState.Reserved(available = 3, mine = 1, expiresAtEpochMs = t0 + 60_000), r)
        }

        @Test
        fun `purchasing the last reserved unit with nothing else available is out of stock`() {
            val reserved = StockState.Reserved(available = 0, mine = 1, expiresAtEpochMs = t0 + 60_000)
            assertEquals(StockState.OutOfStock, reduce(reserved, InventoryEvent.Purchase(qty = 1)))
        }

        @Test
        fun `purchasing the reservation with stock left returns to available`() {
            val reserved = StockState.Reserved(available = 4, mine = 2, expiresAtEpochMs = t0 + 60_000)
            assertEquals(StockState.Available(4), reduce(reserved, InventoryEvent.Purchase(qty = 2)))
        }
    }
}
