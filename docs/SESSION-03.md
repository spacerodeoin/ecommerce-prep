# Session 3 — Cart State Management

## Your task

Implement `CartReducer.reduce(cart, event): Cart` in
`commerce-core/src/main/kotlin/dev/prep/cart/CartReducer.kt`.

The tests are red. Make them green without editing them.

```bash
cd ~/StudioProjects/ecommerce-prep && ./gradlew :commerce-core:test --tests "dev.prep.cart.*"
```

## The one idea

A cart is a reducer, and the only interesting decisions are the merges and the caps:

- **Add merges.** Adding a SKU already in the cart bumps the existing line's quantity — it does
  not create a second line for the same product.
- **Quantities clamp, they don't error.** Adding past `maxQty` (a per-customer or stock limit)
  caps silently; setting a quantity to zero removes the line.
- **Every rupee is derived.** `subtotal`, `discount`, `total` are computed from the lines and
  coupon on read — there is no stored total to drift. This is already done for you in
  `Model.kt`; your job is to never break the invariant by writing one.

The reason the derived-total rule is worth a whole session: a stored total is a second source
of truth. Someone changes a quantity through a path that forgets to recompute it, and now the
cart charges a number its own lines don't sum to. That's a chargeback and a lost customer.

## Rules the tests encode

1. `AddItem` on an existing SKU merges quantities; clamps to `maxQty`.
2. `SetQty` sets (clamped to `maxQty`); zero or below removes the line; absent SKU is a no-op.
3. `RemoveItem` drops the line.
4. `ApplyCoupon` / `RemoveCoupon` attach and detach; the money stays derived.

## Hints

- One `when (event)`; for the SKU-mutating events, `map`/`filter` over `lines` and rebuild.
- The clamp is `minOf(requestedQty, line.maxQty)` in both `AddItem` (post-merge) and `SetQty`.
- Do not compute totals in the reducer — return the `Cart`, read `cart.total` at the edge.

## When you're green

- The price of a SKU dropped ₹200 between when the user added it and now. Your `CartLine`
  snapshotted the old price. Which total is right — the one they saw or the one that's live —
  and how does the user find out it changed?
- The user added the last unit; it sold out to someone else while their app was backgrounded.
  Your cart still shows it as buyable. What in the model says otherwise? (Nothing yet.)
- Two coupons: 10% off and ₹100 off. Which applies first, and does your `discount` even let
  the user stack them?

That second question is the **planted model deficiency**. `CartLine` has no availability — a
line is always purchasable as far as the type is concerned, so a cart can hold a sold-out item
and nothing detects it. "An item you added is not an item you can buy." Name the field you'd
add per line (session 5 builds the state machine behind it). Third time asking.
