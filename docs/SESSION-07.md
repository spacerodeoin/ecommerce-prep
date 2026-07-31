# Session 7 — Checkout / Order Placement

## Your task

Implement `CheckoutReducer.reduce(state, event): CheckoutResult` in
`commerce-core/src/main/kotlin/dev/prep/checkout/CheckoutReducer.kt`.

The tests are red. Make them green without editing them.

```bash
cd ~/StudioProjects/ecommerce-prep && ./gradlew :commerce-core:test --tests "dev.prep.checkout.*"
```

## The one idea

Placing an order is the single most expensive thing to get wrong: double it and you charge
twice, drop it and you lose a paid order. Two rules carry the whole session:

**An order whose ack you never got is not a failed order.** A submit that times out is
`NeedsReconcile`, not `Failed`. The order MAY be on the server — you go ask (`ReconcileOrder`)
before doing anything, exactly like the mobility trip reducer. Retrying blindly is a
double-place; giving up is a lost order.

**Idempotency is a key, reused.** Every `Placing` / `NeedsReconcile` / `Failed` state carries
the `IdempotencyKey`, so a retry re-submits under the *same* key and the server dedupes. A
second `PlaceOrder` while already placing submits nothing. A retry from `NeedsReconcile`
re-drives the *reconcile*, never a new submit.

And underneath: **placed is not paid.** `Placed` carries a `PaymentStatus` that may be
`PENDING` (async UPI/netbanking). The app must not say "paid" off a `Placed`.

## Rules the tests encode

1. `PlaceOrder` from `Draft` → `Placing` + one `SubmitOrder`; from anywhere else → no-op.
2. `SubmitTimedOut` from `Placing` → `NeedsReconcile` + `ReconcileOrder` (never `Failed`).
3. `Retry` from `Failed` → `Placing` with the same key + `SubmitOrder`; from `NeedsReconcile`
   → `ReconcileOrder` only.
4. `ReconcileFound` → `Placed`; `ReconcileNotFound` → `Failed`.
5. Reaching `Placed` emits exactly one `NotifyPlaced`.

## Hints

- One `when (event)`, each arm gated by the current state; the default for a wrong state is
  `CheckoutResult(state)` (unchanged, no effect) — that emptiness is the double-place guard.
- Carry the key forward: pull it from `Placing`/`NeedsReconcile`/`Failed` when you build the
  next state so a retry never invents a new one.

## When you're green

- `NeedsReconcile` reconciles, finds the order `Placed` with payment `PENDING`. Twenty minutes
  later the UPI collect fails. What state are you in, and did your machine model that path?
- The user backgrounds the app during `Placing` and it's killed. On restart you reload
  `Placing(key, …)`. Do you re-submit or reconcile? (This is session 14's cold-start.)
- Two taps on "Place Order" 100 ms apart. Trace both through the reducer.

The **planted model deficiency** is in that first question. `Placed.payment` is a flat
`PaymentStatus` enum — a `PENDING` payment has its own timeout and its own reconcile, but the
type carries no deadline, no payment reference, no way to drive that second machine. Name what
`Placed` needs so a pending payment can be reconciled the way the order was. Seventh time
asking.
