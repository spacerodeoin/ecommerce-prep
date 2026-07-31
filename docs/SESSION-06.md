# Session 6 — Price & Discount Correctness

## Your task

Implement `applyPercentOff`, `applyDiscounts`, `applyTax`, and `detectPriceChange` in
`commerce-core/src/main/kotlin/dev/prep/pricing/PriceMath.kt`.

The tests are red. Make them green without editing them.

```bash
cd ~/StudioProjects/ecommerce-prep && ./gradlew :commerce-core:test --tests "dev.prep.pricing.*"
```

## The one idea

Three things separate a senior pricing answer from a staff one:

**Rounding is a stated policy.** A percentage discount rarely divides evenly; *someone* absorbs
the fraction of a paise. `HALF_UP` on every discount quietly rounds the *discount* down and
favours the platform; `HALF_EVEN` is unbiased across a catalog. The function takes the mode as
a required argument — the caller owns that choice.

**Stacking order is not commutative.** 10%-off-then-₹100-off is a different number than
₹100-off-then-10%-off. `applyDiscounts` applies a *list*, in order, and the order is a business
rule the caller states — your job is to apply it faithfully and floor at zero after each step.

**Price-at-add is not price-now.** The price moved while the item sat in the cart. Keeping the
two as separate values is what lets `detectPriceChange` surface "this got ₹50 cheaper / pricier"
at checkout instead of silently charging the new number.

## Rules the tests encode

1. `applyPercentOff` rounds the discount per the mode; over 100% floors the price at zero.
2. `applyDiscounts` folds in order, flooring at zero; order changes the result.
3. `applyTax` adds tax on the amount, rounded per the mode.
4. `detectPriceChange` → `Unchanged` / `Increased(delta)` / `Decreased(delta)`.

## Hints

- Compute the discount as `amount.minorUnits * basisPoints`, then divide by `10000` with the
  remainder in hand; round per mode (HALF_EVEN needs the parity of the quotient).
- `applyPercentOff` subtracts the *rounded discount* and floors at zero.
- `applyDiscounts` is a `fold` over the list; `Percent` calls `applyPercentOff`, `Flat`
  subtracts and floors.

## When you're green

- A "not combinable with other offers" coupon and a "10% bank offer" both sit in the user's
  discount list. Your `applyDiscounts` stacks them happily. Should it have?
- The price dropped ₹50 between add and checkout, so you charge less — great. It rose ₹50 —
  do you charge more silently, block, or ask? Where does that decision live?
- GST is 5% on apparel under ₹1000 and 12% above. Your `applyTax` takes one rate. Where does
  the slab logic go?

That first question is the **planted model deficiency**. `Discount` can be `Percent` or `Flat`
but carries no **stackability / exclusivity** — the engine cannot represent "this coupon does
not combine," so it will stack two mutually-exclusive offers and under-charge. Name the field
you'd add to `Discount`, and how `applyDiscounts` would honour it. Sixth time asking.
