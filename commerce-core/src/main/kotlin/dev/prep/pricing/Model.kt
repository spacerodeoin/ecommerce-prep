package dev.prep.pricing

/** Money in minor units (paise). Never `Double`. */
@JvmInline
value class Money(val minorUnits: Long) {
    init { require(minorUnits >= 0) { "Money cannot be negative: $minorUnits" } }
    override fun toString() = "₹${minorUnits / 100}.${(minorUnits % 100).toString().padStart(2, '0')}"
}

/** Rounding is a stated policy, never a default — it decides who absorbs the fraction. */
enum class Rounding { DOWN, UP, HALF_UP, HALF_EVEN }

/**
 * A discount. Percent is basis points (1000 = 10%); flat is an absolute amount. The *order*
 * a list of these is applied in changes the answer — 10%-then-₹100-off is not ₹100-off-then-10%.
 */
sealed interface Discount {
    data class Percent(val basisPoints: Int) : Discount
    data class Flat(val amount: Money) : Discount
}

/**
 * Whether the price the user is about to be charged differs from the price they saw when they
 * added the item. The whole reason to keep price-at-add and price-now as separate values.
 */
sealed interface PriceChange {
    data object Unchanged : PriceChange
    data class Increased(val delta: Money) : PriceChange
    data class Decreased(val delta: Money) : PriceChange
}
