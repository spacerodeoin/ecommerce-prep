package dev.prep.cart

import org.junit.jupiter.api.Nested
import org.junit.jupiter.api.Test
import kotlin.test.assertEquals

/**
 * This suite IS the spec. The theme: **lines are the truth; every rupee is derived from
 * them.** No stored total can drift from what the cart actually contains.
 */
class CartReducerTest {

    private fun sku(s: String) = Sku(s)
    private fun add(sku: String, price: Long, maxQty: Int, qty: Int = 1) =
        CartEvent.AddItem(sku(sku), Money(price), maxQty, qty)

    private fun reduce(cart: Cart, event: CartEvent) = CartReducer.reduce(cart, event)
    private fun line(cart: Cart, sku: String) = cart.lines.single { it.sku == sku(sku) }

    // ---------------------------------------------------------------- add & merge

    @Nested
    inner class AddAndMerge {

        @Test
        fun `adding a new item creates a line`() {
            val cart = reduce(Cart(), add("a", 100_00, maxQty = 5))
            assertEquals(1, cart.lines.size)
            assertEquals(1, line(cart, "a").qty)
        }

        @Test
        fun `adding the same sku merges quantities into one line`() {
            var cart = reduce(Cart(), add("a", 100_00, maxQty = 5))
            cart = reduce(cart, add("a", 100_00, maxQty = 5))
            assertEquals(1, cart.lines.size, "must not create a duplicate line")
            assertEquals(2, line(cart, "a").qty)
        }

        @Test
        fun `adding more than maxQty clamps to the cap`() {
            val cart = reduce(Cart(), add("a", 100_00, maxQty = 3, qty = 5))
            assertEquals(3, line(cart, "a").qty)
        }

        @Test
        fun `a merge that would exceed maxQty clamps`() {
            var cart = reduce(Cart(), add("a", 100_00, maxQty = 3, qty = 2))
            cart = reduce(cart, add("a", 100_00, maxQty = 3, qty = 2))
            assertEquals(3, line(cart, "a").qty)
        }
    }

    // ------------------------------------------------------------------- set qty

    @Nested
    inner class SetQty {

        @Test
        fun `setQty updates the quantity`() {
            var cart = reduce(Cart(), add("a", 100_00, maxQty = 9))
            cart = reduce(cart, CartEvent.SetQty(sku("a"), 4))
            assertEquals(4, line(cart, "a").qty)
        }

        @Test
        fun `setQty to zero removes the line`() {
            var cart = reduce(Cart(), add("a", 100_00, maxQty = 9))
            cart = reduce(cart, CartEvent.SetQty(sku("a"), 0))
            assertEquals(emptyList(), cart.lines)
        }

        @Test
        fun `setQty above maxQty clamps`() {
            var cart = reduce(Cart(), add("a", 100_00, maxQty = 3))
            cart = reduce(cart, CartEvent.SetQty(sku("a"), 10))
            assertEquals(3, line(cart, "a").qty)
        }

        @Test
        fun `setQty on an absent sku is a no-op`() {
            val cart = Cart()
            assertEquals(cart, reduce(cart, CartEvent.SetQty(sku("ghost"), 3)))
        }
    }

    // -------------------------------------------------------------------- remove

    @Nested
    inner class Remove {

        @Test
        fun `removeItem drops the line`() {
            var cart = reduce(Cart(), add("a", 100_00, maxQty = 9))
            cart = reduce(cart, CartEvent.RemoveItem(sku("a")))
            assertEquals(emptyList(), cart.lines)
        }
    }

    // ----------------------------------------------------------- derived money

    @Nested
    inner class DerivedMoney {

        @Test
        fun `subtotal is the sum of the line totals`() {
            var cart = reduce(Cart(), add("a", 100_00, maxQty = 9))
            cart = reduce(cart, add("b", 50_00, maxQty = 9, qty = 2))
            assertEquals(Money(200_00), cart.subtotal)
        }

        @Test
        fun `subtotal recomputes after a quantity change — it is never stale`() {
            var cart = reduce(Cart(), add("a", 100_00, maxQty = 9))
            assertEquals(Money(100_00), cart.subtotal)
            cart = reduce(cart, CartEvent.SetQty(sku("a"), 3))
            assertEquals(Money(300_00), cart.subtotal)
        }
    }

    // -------------------------------------------------------------------- coupon

    @Nested
    inner class Coupons {

        private fun twoItemCart(): Cart {
            var cart = reduce(Cart(), add("a", 100_00, maxQty = 9))
            return reduce(cart, add("b", 100_00, maxQty = 9))
        }

        @Test
        fun `total with no coupon equals the subtotal`() {
            val cart = twoItemCart()
            assertEquals(cart.subtotal, cart.total)
        }

        @Test
        fun `a percent coupon reduces the total`() {
            val cart = reduce(twoItemCart(), CartEvent.ApplyCoupon(Coupon.PercentOff(basisPoints = 1_000)))
            assertEquals(Money(180_00), cart.total, "10% off ₹200 is ₹180")
        }

        @Test
        fun `a flat coupon never drives the total below zero`() {
            var cart = reduce(Cart(), add("a", 100_00, maxQty = 9))
            cart = reduce(cart, CartEvent.ApplyCoupon(Coupon.FlatOff(Money(150_00))))
            assertEquals(Money(0), cart.total, "a ₹150 coupon on a ₹100 cart is ₹0, never negative")
        }

        @Test
        fun `removing the coupon restores the full subtotal`() {
            var cart = reduce(twoItemCart(), CartEvent.ApplyCoupon(Coupon.PercentOff(1_000)))
            cart = reduce(cart, CartEvent.RemoveCoupon)
            assertEquals(cart.subtotal, cart.total)
        }
    }
}
