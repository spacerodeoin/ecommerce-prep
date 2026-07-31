package dev.prep.returns

/**
 * Pure function: (return state, event) -> (new state, effects).
 *
 * Rules the tests encode:
 *
 *  1. Lifecycle: `Requested` → `Approved` → `PickedUp` → `RefundIssued` → `Refunded`.
 *  2. `IssueRefund` (from `PickedUp`) emits `InitiateRefund` and moves to `RefundIssued` — it
 *     does NOT notify the customer of a settlement. Issued is not settled.
 *  3. `RefundSettled` (from `RefundIssued`) → `Refunded` + exactly one `NotifyRefundSettled`.
 *  4. A settlement that hangs past [STUCK_THRESHOLD_MS] escalates without changing state — you
 *     never fabricate a `Refunded` you can't confirm.
 *  5. Terminal states (`Rejected`, `Refunded`, `Cancelled`) absorb every later event.
 *  6. `CancelReturn` is valid before pickup; once `PickedUp`, it is a no-op (the item is gone).
 *
 * Invalid transitions are no-ops: return the state unchanged with no effects.
 *
 * Keep it pure.
 */
object ReturnsReducer {

    /** How long a refund may sit unsettled before we escalate. */
    const val STUCK_THRESHOLD_MS: Long = 3L * 24 * 60 * 60 * 1000 // 3 days

    fun reduce(state: ReturnState, event: ReturnEvent): ReturnResult {
        TODO("Session 13: implement me — read ReturnsReducerTest first, it is the spec")
    }
}
