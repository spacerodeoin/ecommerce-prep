package dev.prep.pricing

/**
 * The pricing operations that go wrong in production.
 *
 * Rules the tests encode:
 *
 *  1. A percentage discount rounds the *discount* per a stated [Rounding] (no default), and
 *     HALF_EVEN is unbiased where HALF_UP quietly favours the platform.
 *  2. Discounts apply in list order and each floors the running amount at zero — and the
 *     order changes the result (percent-then-flat ≠ flat-then-percent).
 *  3. Tax is added on the (already discounted) amount, rounded per policy.
 *  4. `detectPriceChange` compares price-at-add against price-now: Unchanged / Increased /
 *     Decreased — so a change is surfaced, not silently charged.
 *
 * Keep it pure and integer-only.
 */
object PriceMath {

    /** [amount] minus a [basisPoints] percentage of it, discount rounded per [rounding]. */
    fun applyPercentOff(amount: Money, basisPoints: Int, rounding: Rounding): Money {
        TODO("Session 6: implement me — read PriceMathTest first, it is the spec")
    }

    /** Apply [discounts] to [base] in order, flooring at zero after each. */
    fun applyDiscounts(base: Money, discounts: List<Discount>, rounding: Rounding): Money {
        TODO("Session 6: implement me")
    }

    /** Add [taxBasisPoints] tax to [amount], rounded per [rounding]. */
    fun applyTax(amount: Money, taxBasisPoints: Int, rounding: Rounding): Money {
        TODO("Session 6: implement me")
    }

    /** Compare the price the user saw ([atAdd]) against the current price ([now]). */
    fun detectPriceChange(atAdd: Money, now: Money): PriceChange {
        TODO("Session 6: implement me")
    }
}
