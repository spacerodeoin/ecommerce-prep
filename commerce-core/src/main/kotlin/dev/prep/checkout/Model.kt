package dev.prep.checkout

/** Client-generated, stable across retries. The idempotency key that stops a double-place. */
@JvmInline
value class IdempotencyKey(val value: String)

@JvmInline
value class OrderId(val value: String)

/**
 * The payment side of a placed order. `Placed` is not `Paid`: a UPI/netbanking order is placed
 * with the payment still [PENDING], and the app must not tell the user "paid" until it clears.
 */
enum class PaymentStatus { PENDING, CONFIRMED, FAILED }

/**
 * The checkout lifecycle. The important state is [NeedsReconcile]: a submit whose response we
 * never got. The order MAY have been placed — retrying blindly double-places it, calling it
 * `Failed` drops a paid order. So we reconcile.
 *
 * [Placing], [NeedsReconcile], and [Failed] all carry the [IdempotencyKey] so a retry re-uses
 * it and the server dedupes.
 */
sealed interface OrderState {
    data object Draft : OrderState
    data class Placing(val key: IdempotencyKey, val sinceEpochMs: Long) : OrderState
    data class NeedsReconcile(val key: IdempotencyKey, val sinceEpochMs: Long) : OrderState
    data class Placed(val orderId: OrderId, val payment: PaymentStatus) : OrderState
    data class Failed(val key: IdempotencyKey, val reason: String) : OrderState
}

sealed interface CheckoutEvent {
    data class PlaceOrder(val key: IdempotencyKey, val atEpochMs: Long) : CheckoutEvent
    data class OrderAccepted(val orderId: OrderId, val payment: PaymentStatus) : CheckoutEvent
    data class OrderRejected(val reason: String) : CheckoutEvent
    data class SubmitTimedOut(val atEpochMs: Long) : CheckoutEvent

    /** Reconciliation came back: the order either existed (accepted) or did not (rejected). */
    data class ReconcileFound(val orderId: OrderId, val payment: PaymentStatus) : CheckoutEvent
    data object ReconcileNotFound : CheckoutEvent

    /** Retry a failed placement, or re-drive a stuck reconcile. */
    data class Retry(val atEpochMs: Long) : CheckoutEvent
}

sealed interface CheckoutEffect {
    data class SubmitOrder(val key: IdempotencyKey) : CheckoutEffect
    data class ReconcileOrder(val key: IdempotencyKey) : CheckoutEffect
    data class NotifyPlaced(val orderId: OrderId) : CheckoutEffect
}

data class CheckoutResult(val state: OrderState, val effects: List<CheckoutEffect> = emptyList())
