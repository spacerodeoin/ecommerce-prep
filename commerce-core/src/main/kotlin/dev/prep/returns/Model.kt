package dev.prep.returns

/** Money in minor units. */
@JvmInline
value class Money(val minorUnits: Long) {
    init { require(minorUnits >= 0) { "Money cannot be negative: $minorUnits" } }
}

enum class RejectReason { OUTSIDE_WINDOW, ITEM_DAMAGED_BY_CUSTOMER, NON_RETURNABLE }

/**
 * The post-purchase return lifecycle.
 *
 * The state that carries the session's idea is [RefundIssued]: the money has left the
 * platform but has NOT settled into the customer's bank yet. That gap can last days. Marking
 * it `Refunded` before settlement tells the customer they've been paid when they haven't —
 * so `RefundIssued` is its own state, and only [RefundSettled] closes it.
 */
sealed interface ReturnState {
    val isTerminal: Boolean get() = false

    data class Requested(val reason: String) : ReturnState
    data object Approved : ReturnState
    data class Rejected(val reason: RejectReason) : ReturnState { override val isTerminal = true }
    data object PickedUp : ReturnState

    /** Refund initiated to the PSP; not yet settled to the customer's account. */
    data class RefundIssued(val amount: Money, val issuedAtEpochMs: Long) : ReturnState

    data class Refunded(val amount: Money) : ReturnState { override val isTerminal = true }
    data object Cancelled : ReturnState { override val isTerminal = true }
}

sealed interface ReturnEvent {
    data object Approve : ReturnEvent
    data class Reject(val reason: RejectReason) : ReturnEvent
    data object MarkPickedUp : ReturnEvent
    data class IssueRefund(val amount: Money, val atEpochMs: Long) : ReturnEvent
    data object RefundSettled : ReturnEvent
    data class RefundSettlementDeadlineElapsed(val atEpochMs: Long) : ReturnEvent
    data class CancelReturn(val atEpochMs: Long) : ReturnEvent
}

sealed interface ReturnEffect {
    data class InitiateRefund(val amount: Money) : ReturnEffect
    data object NotifyRefundSettled : ReturnEffect
    data class RaiseStuckRefundAlert(val stuckForMs: Long) : ReturnEffect
}

data class ReturnResult(val state: ReturnState, val effects: List<ReturnEffect> = emptyList())
