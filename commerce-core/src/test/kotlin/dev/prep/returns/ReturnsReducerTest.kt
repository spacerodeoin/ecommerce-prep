package dev.prep.returns

import org.junit.jupiter.api.Nested
import org.junit.jupiter.api.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertTrue

/**
 * This suite IS the spec. The theme: **a refund issued is not a refund settled** — the money
 * left the platform but hasn't landed in the customer's bank, and the machine refuses to say
 * "refunded" until it has.
 */
class ReturnsReducerTest {

    private val now = 1_785_000_000_000L
    private val amount = Money(499_00)
    private fun reduce(state: ReturnState, event: ReturnEvent) = ReturnsReducer.reduce(state, event)

    // -------------------------------------------------------------- lifecycle

    @Nested
    inner class Lifecycle {

        @Test
        fun `approve moves a request to approved`() {
            assertEquals(ReturnState.Approved, reduce(ReturnState.Requested("too big"), ReturnEvent.Approve).state)
        }

        @Test
        fun `reject moves a request to rejected`() {
            val r = reduce(ReturnState.Requested("x"), ReturnEvent.Reject(RejectReason.OUTSIDE_WINDOW))
            assertEquals(ReturnState.Rejected(RejectReason.OUTSIDE_WINDOW), r.state)
        }

        @Test
        fun `pickup moves approved to picked up`() {
            assertEquals(ReturnState.PickedUp, reduce(ReturnState.Approved, ReturnEvent.MarkPickedUp).state)
        }

        @Test
        fun `issuing a refund initiates it and moves to refund-issued`() {
            val r = reduce(ReturnState.PickedUp, ReturnEvent.IssueRefund(amount, now))
            assertEquals(ReturnState.RefundIssued(amount, now), r.state)
            assertTrue(r.effects.contains(ReturnEffect.InitiateRefund(amount)))
        }
    }

    // ------------------------------------------------- issued is not settled

    @Nested
    inner class IssuedIsNotSettled {

        @Test
        fun `issuing a refund does not tell the customer they were paid`() {
            val r = reduce(ReturnState.PickedUp, ReturnEvent.IssueRefund(amount, now))
            assertTrue(
                r.effects.none { it is ReturnEffect.NotifyRefundSettled },
                "the money hasn't settled yet; effects were ${r.effects}",
            )
        }

        @Test
        fun `settlement moves refund-issued to refunded and notifies once`() {
            val r = reduce(ReturnState.RefundIssued(amount, now), ReturnEvent.RefundSettled)
            assertEquals(ReturnState.Refunded(amount), r.state)
            assertEquals(1, r.effects.count { it is ReturnEffect.NotifyRefundSettled })
        }

        @Test
        fun `a settlement stuck past the threshold escalates without changing state`() {
            val issued = ReturnState.RefundIssued(amount, now)
            val r = reduce(issued, ReturnEvent.RefundSettlementDeadlineElapsed(now + ReturnsReducer.STUCK_THRESHOLD_MS + 1))
            assertEquals(issued, r.state, "we still can't confirm the money landed")
            assertTrue(r.effects.any { it is ReturnEffect.RaiseStuckRefundAlert })
        }

        @Test
        fun `a settlement check before the threshold does nothing`() {
            val issued = ReturnState.RefundIssued(amount, now)
            val r = reduce(issued, ReturnEvent.RefundSettlementDeadlineElapsed(now + 1_000))
            assertEquals(issued, r.state)
            assertTrue(r.effects.isEmpty())
        }
    }

    // ------------------------------------------------------- terminal absorption

    @Nested
    inner class TerminalStatesAbsorbEverything {

        @Test
        fun `a late settlement after refunded is ignored and does not notify twice`() {
            val refunded = ReturnState.Refunded(amount)
            val r = reduce(refunded, ReturnEvent.RefundSettled)
            assertEquals(refunded, r.state)
            assertTrue(r.effects.isEmpty())
        }

        @Test
        fun `events after a rejection are absorbed`() {
            val rejected = ReturnState.Rejected(RejectReason.NON_RETURNABLE)
            assertEquals(rejected, reduce(rejected, ReturnEvent.MarkPickedUp).state)
        }
    }

    // ------------------------------------------------------------------ cancel

    @Nested
    inner class Cancel {

        @Test
        fun `cancelling before pickup cancels the return`() {
            assertEquals(ReturnState.Cancelled, reduce(ReturnState.Approved, ReturnEvent.CancelReturn(now)).state)
        }

        @Test
        fun `cancelling after pickup is a no-op — the item is already collected`() {
            val r = reduce(ReturnState.PickedUp, ReturnEvent.CancelReturn(now))
            assertEquals(ReturnState.PickedUp, r.state)
            assertTrue(r.effects.isEmpty())
        }
    }

    // -------------------------------------------------------------- full walk

    @Nested
    inner class FullWalk {

        @Test
        fun `a return walks request to refunded`() {
            var s: ReturnState = ReturnState.Requested("too big")
            s = reduce(s, ReturnEvent.Approve).state
            s = reduce(s, ReturnEvent.MarkPickedUp).state
            s = reduce(s, ReturnEvent.IssueRefund(amount, now)).state
            assertIs<ReturnState.RefundIssued>(s)
            s = reduce(s, ReturnEvent.RefundSettled).state
            assertEquals(ReturnState.Refunded(amount), s)
        }
    }
}
