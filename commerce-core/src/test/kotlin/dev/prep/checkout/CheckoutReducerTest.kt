package dev.prep.checkout

import org.junit.jupiter.api.Nested
import org.junit.jupiter.api.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertTrue

/**
 * This suite IS the spec. The theme: **an order whose ack you never got is not a failed
 * order** — and a placed order is not necessarily a paid one.
 */
class CheckoutReducerTest {

    private val key = IdempotencyKey("idem-1")
    private val orderId = OrderId("ord-1")
    private val now = 1_785_000_000_000L

    private fun reduce(state: OrderState, event: CheckoutEvent) = CheckoutReducer.reduce(state, event)

    // ---------------------------------------------------------------- happy path

    @Nested
    inner class HappyPath {

        @Test
        fun `placing from draft submits once and moves to placing`() {
            val r = reduce(OrderState.Draft, CheckoutEvent.PlaceOrder(key, now))
            assertEquals(OrderState.Placing(key, now), r.state)
            assertTrue(r.effects.contains(CheckoutEffect.SubmitOrder(key)))
        }

        @Test
        fun `acceptance moves to placed and notifies exactly once`() {
            val r = reduce(OrderState.Placing(key, now), CheckoutEvent.OrderAccepted(orderId, PaymentStatus.CONFIRMED))
            assertEquals(OrderState.Placed(orderId, PaymentStatus.CONFIRMED), r.state)
            assertEquals(1, r.effects.count { it is CheckoutEffect.NotifyPlaced })
        }

        @Test
        fun `a placed order carries its payment status`() {
            val r = reduce(OrderState.Placing(key, now), CheckoutEvent.OrderAccepted(orderId, PaymentStatus.PENDING))
            val placed = assertIs<OrderState.Placed>(r.state)
            assertEquals(PaymentStatus.PENDING, placed.payment, "placed is not paid — payment can be pending")
        }
    }

    // ------------------------------------------------------------ no double place

    @Nested
    inner class NoDoublePlace {

        @Test
        fun `a second place while already placing does not submit again`() {
            val placing = OrderState.Placing(key, now)
            val r = reduce(placing, CheckoutEvent.PlaceOrder(IdempotencyKey("idem-2"), now + 1))
            assertEquals(placing, r.state)
            assertTrue(r.effects.isEmpty(), "the order is already in flight; no second submit")
        }

        @Test
        fun `placing again once placed is a no-op`() {
            val placed = OrderState.Placed(orderId, PaymentStatus.CONFIRMED)
            val r = reduce(placed, CheckoutEvent.PlaceOrder(key, now))
            assertEquals(placed, r.state)
            assertTrue(r.effects.isEmpty())
        }

        @Test
        fun `a retry from failed re-submits under the same idempotency key`() {
            val failed = OrderState.Failed(key, "io")
            val r = reduce(failed, CheckoutEvent.Retry(now))
            assertEquals(OrderState.Placing(key, now), r.state)
            assertTrue(r.effects.contains(CheckoutEffect.SubmitOrder(key)), "the server dedupes on the key; it must not change")
        }
    }

    // ----------------------------------------------- a timeout is not a failure

    @Nested
    inner class TimeoutIsNotFailure {

        @Test
        fun `a submit timeout moves to needs-reconcile, not failed, and asks to reconcile`() {
            val r = reduce(OrderState.Placing(key, now), CheckoutEvent.SubmitTimedOut(now + 5_000))
            assertEquals(OrderState.NeedsReconcile(key, now + 5_000), r.state)
            assertTrue(r.effects.contains(CheckoutEffect.ReconcileOrder(key)))
        }

        @Test
        fun `reconciliation finding the order moves to placed`() {
            val r = reduce(
                OrderState.NeedsReconcile(key, now),
                CheckoutEvent.ReconcileFound(orderId, PaymentStatus.PENDING),
            )
            assertEquals(OrderState.Placed(orderId, PaymentStatus.PENDING), r.state)
        }

        @Test
        fun `reconciliation not finding the order moves to failed`() {
            val r = reduce(OrderState.NeedsReconcile(key, now), CheckoutEvent.ReconcileNotFound)
            assertIs<OrderState.Failed>(r.state)
        }

        @Test
        fun `a retry while reconciling re-drives the reconcile and never submits a new order`() {
            val reconciling = OrderState.NeedsReconcile(key, now)
            val r = reduce(reconciling, CheckoutEvent.Retry(now + 1_000))
            assertEquals(reconciling, r.state)
            assertTrue(r.effects.contains(CheckoutEffect.ReconcileOrder(key)))
            assertTrue(r.effects.none { it is CheckoutEffect.SubmitOrder }, "reconcile must not double-place")
        }
    }

    // ----------------------------------------------------------------- rejection

    @Nested
    inner class Rejection {

        @Test
        fun `a server rejection moves placing to failed`() {
            val r = reduce(OrderState.Placing(key, now), CheckoutEvent.OrderRejected("payment_declined"))
            assertIs<OrderState.Failed>(r.state)
        }
    }
}
