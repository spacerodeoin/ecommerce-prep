package dev.prep.cart

/** A stock-keeping unit — the identity of a product line in the cart. */
@JvmInline
value class Sku(val value: String)

/** Money in minor units (paise). Never `Double`. */
@JvmInline
value class Money(val minorUnits: Long) {
    init { require(minorUnits >= 0) { "Money cannot be negative: $minorUnits" } }
    operator fun plus(other: Money) = Money(minorUnits + other.minorUnits)
    override fun toString() = "₹${minorUnits / 100}.${(minorUnits % 100).toString().padStart(2, '0')}"
}

/**
 * One line in the cart. [qty] is capped at [maxQty] (per-customer limit / stock ceiling).
 * [unitPrice] is the price *snapshotted when the line was created*.
 */
data class CartLine(
    val sku: Sku,
    val unitPrice: Money,
    val qty: Int,
    val maxQty: Int,
) {
    val lineTotal: Money get() = Money(unitPrice.minorUnits * qty)
}

/** A coupon. Percent is in basis points (250 = 2.5%); flat is an absolute amount. */
sealed interface Coupon {
    data class PercentOff(val basisPoints: Int) : Coupon
    data class FlatOff(val amount: Money) : Coupon
}

/**
 * The cart. Note what is NOT here: a stored total.
 *
 * [subtotal], [discount], and [total] are all **derived** from the lines and coupon, computed
 * on read. A stored total is a second source of truth that drifts from the lines the instant
 * anyone forgets to recompute it — and a cart that charges a total its own lines don't sum to
 * is a support ticket and a chargeback.
 */
data class Cart(
    val lines: List<CartLine> = emptyList(),
    val coupon: Coupon? = null,
) {
    val subtotal: Money get() = lines.fold(Money(0)) { acc, line -> acc + line.lineTotal }

    val discount: Money
        get() = when (val c = coupon) {
            null -> Money(0)
            is Coupon.PercentOff -> Money(subtotal.minorUnits * c.basisPoints / 10_000)
            is Coupon.FlatOff -> Money(minOf(c.amount.minorUnits, subtotal.minorUnits))
        }

    val total: Money get() = Money(subtotal.minorUnits - discount.minorUnits)
}

sealed interface CartEvent {
    /** Add [qty] of a SKU. If the SKU is already in the cart, the quantities merge. */
    data class AddItem(val sku: Sku, val unitPrice: Money, val maxQty: Int, val qty: Int = 1) : CartEvent
    data class SetQty(val sku: Sku, val qty: Int) : CartEvent
    data class RemoveItem(val sku: Sku) : CartEvent
    data class ApplyCoupon(val coupon: Coupon) : CartEvent
    data object RemoveCoupon : CartEvent
}
