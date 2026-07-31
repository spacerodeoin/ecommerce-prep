# Session 10 — Optimistic Wishlist Mutations

## Your task

Implement `WishlistReducer.reduce(wishlist, event): Wishlist` in
`commerce-core/src/main/kotlin/dev/prep/wishlist/WishlistReducer.kt`.

The tests are red. Make them green without editing them.

```bash
cd ~/StudioProjects/ecommerce-prep && ./gradlew :commerce-core:test --tests "dev.prep.wishlist.*"
```

## The one idea

Tapping the heart must feel instant — you can't wait for a network round-trip to fill it in.
So you render the change *optimistically* and reconcile with the server after. The discipline
is that **an optimistic state is not a confirmed one**, and the type says so:

- `PENDING_ADD` renders as wishlisted, but a failed request must roll it *back to absent* — it
  never actually added.
- `PENDING_REMOVE` renders as gone, but a failed request must roll it *back to confirmed* — it's
  still there.
- Re-toggling before the request lands cancels the pending op (add-then-remove = nothing;
  remove-then-add = back to confirmed).
- A `ServerSync` reconciles the confirmed items with the server, but must **not** clobber an
  in-flight `PENDING_*` — a stale snapshot cannot undo a mutation the user just made.

Get the rollback wrong and the heart stays filled on an item that never saved; get the sync
wrong and it flickers empty every time a poll races the user's tap.

## Rules the tests encode

1. `AddRequested`/`RemoveRequested` render immediately as `PENDING_*`.
2. `AddConfirmed` → `CONFIRMED`; `RemoveConfirmed` → dropped.
3. `AddFailed` → dropped; `RemoveFailed` → `CONFIRMED`.
4. Re-toggle cancels the pending op.
5. `ServerSync` reconciles `CONFIRMED` vs the server set; never overwrites a `PENDING_*`.

## Hints

- One `when (event)`, and inside each, a `when (items[sku])` on the current status.
- `ServerSync`: keep every `PENDING_*` as-is; for `CONFIRMED`, keep only if in the server set;
  then add any server sku you don't already have as `CONFIRMED`.

## When you're green

- The user adds, the request is slow, they remove, then re-add — three taps before the first
  response lands. Your reducer processed them optimistically. Now the *first* add's response
  arrives (failure). What does it roll back, and is that still correct?
- Two devices, same account, both toggling the same item. `ServerSync` runs on each. Do they
  converge?
- The add failed because the item is out of stock, not because the network dropped. Should the
  rollback look any different to the user?

That first question is the **planted model deficiency**. `PENDING_ADD`/`PENDING_REMOVE` mark
*that* a mutation is in flight but carry no **mutation id**, so when a response arrives you
can't tell *which* optimistic op it corresponds to — a stale failure rolls back a newer op. Name
the token you'd attach to each pending mutation (compare it to session 7's idempotency key).
Tenth time asking.
