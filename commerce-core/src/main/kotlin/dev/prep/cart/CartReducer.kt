package dev.prep.cart

/**
 * Pure function: (current cart, event) -> new cart.
 *
 * Rules the tests encode:
 *
 *  1. `AddItem` for a SKU already present merges quantities (never a duplicate line).
 *  2. Quantities are clamped to the line's `maxQty` — adding past it caps, it does not error.
 *  3. `SetQty` to zero (or below) removes the line; `SetQty` on an absent SKU is a no-op.
 *  4. `RemoveItem` drops the line.
 *  5. Coupons attach/detach; every money figure stays derived (you never write a total).
 *
 * Keep it pure. Never store a total — read `cart.subtotal` / `cart.total`.
 */
object CartReducer {

    fun reduce(cart: Cart, event: CartEvent): Cart {
        TODO("Session 3: implement me — read CartReducerTest first, it is the spec")
    }
}
