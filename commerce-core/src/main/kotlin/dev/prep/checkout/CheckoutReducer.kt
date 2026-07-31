package dev.prep.checkout

/**
 * Pure function: (order state, event) -> (new state, effects).
 *
 * Rules the tests encode:
 *
 *  1. `PlaceOrder` from `Draft` submits once; a second `PlaceOrder` while `Placing` (or once
 *     `Placed`) does NOT submit again — that's the double-place guard.
 *  2. `SubmitTimedOut` from `Placing` → `NeedsReconcile` (may have landed), never `Failed`.
 *  3. `Retry` from `Failed` re-submits under the SAME idempotency key; `Retry` from
 *     `NeedsReconcile` re-drives the reconcile — it never submits a new order.
 *  4. Reconciliation resolves to `Placed` (found) or `Failed` (not found).
 *  5. Reaching `Placed` emits exactly one `NotifyPlaced`. `Placed` carries the payment status —
 *     which may be `PENDING`.
 *
 * Keep it pure. Every timestamp arrives in the event.
 */
object CheckoutReducer {

    fun reduce(state: OrderState, event: CheckoutEvent): CheckoutResult {
        TODO("Session 7: implement me — read CheckoutReducerTest first, it is the spec")
    }
}
