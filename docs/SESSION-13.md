# Session 13 — Returns / Refunds State Machine

## Your task

Implement `ReturnsReducer.reduce(state, event): ReturnResult` in
`commerce-core/src/main/kotlin/dev/prep/returns/ReturnsReducer.kt`.

The tests are red. Make them green without editing them.

```bash
cd ~/StudioProjects/ecommerce-prep && ./gradlew :commerce-core:test --tests "dev.prep.returns.*"
```

## The one idea

The return lifecycle is mostly a straightforward chain — `Requested → Approved → PickedUp →
RefundIssued → Refunded` — with one state that carries the whole session: **a refund issued is
not a refund settled.**

When you `IssueRefund`, the money leaves the platform and enters the payment rails, but it can
take days to actually land in the customer's bank. `RefundIssued` is that gap. Tell the
customer "refunded" the moment you issue it and you've lied — they'll check their account and
open a ticket. So `RefundIssued` is its own state, only `RefundSettled` closes it, and a
settlement that hangs too long *escalates* rather than being fabricated into `Refunded`. It's
the same "unknown is not done" spine as checkout (session 7) and every reconcile in this track.

Plus the ordinary rigor: terminal states absorb late webhooks, and a cancel is only valid
before the item's been picked up.

## Rules the tests encode

1. The lifecycle transitions in order.
2. `IssueRefund` → `RefundIssued` + `InitiateRefund`, but **no** `NotifyRefundSettled`.
3. `RefundSettled` → `Refunded` + exactly one `NotifyRefundSettled`.
4. A settlement past `STUCK_THRESHOLD_MS` → escalate, state unchanged.
5. Terminal states absorb everything; cancel-after-pickup is a no-op.

## Hints

- One `when (state)` outer, `when (event)` inner — or the reverse; guard terminal first so
  absorption is one check.
- Invalid combinations return `ReturnResult(state)` unchanged, no effects.
- Carry `issuedAtEpochMs` in `RefundIssued` so the stuck check measures a duration.

## When you're green

- The customer returned 1 of 3 items in the order. Your machine tracks *the return* with a
  single `amount`. How do you model returning the other two later, independently?
- The refund settled to a closed bank account and bounced. What state is that, and does your
  machine have it?
- A store-credit refund settles instantly; a bank refund takes 5 days. Should `RefundIssued`
  even exist for the first kind?

That first question is the **planted model deficiency** — the same one that's run through the
whole track. The return is modelled per-order with one `amount`, so a **partial / per-line
return** can't be expressed; you can't return one SKU and keep the return open for the rest.
Name the structure you'd use (per-line returns, echoing the cart lines of session 3).
Thirteenth and last time asking — then session 14 ties every one of these deficiencies together.
