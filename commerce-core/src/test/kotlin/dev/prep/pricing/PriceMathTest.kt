package dev.prep.pricing

import org.junit.jupiter.api.Nested
import org.junit.jupiter.api.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/**
 * This suite IS the spec. The theme: **the price you showed is not automatically the price you
 * charge** — discounts round by a stated policy, stack in an order that matters, and a change
 * between add and checkout is surfaced.
 */
class PriceMathTest {

    // -------------------------------------------------------------- percent off

    @Nested
    inner class PercentOff {

        @Test
        fun `ten percent off a round amount is exact`() {
            assertEquals(Money(90_00), PriceMath.applyPercentOff(Money(100_00), basisPoints = 1_000, rounding = Rounding.HALF_UP))
        }

        @Test
        fun `a half-paise discount breaks ties by the stated rounding`() {
            // 50% of 1 minor = 0.5 discount. HALF_EVEN floors to 0 (even); HALF_UP goes to 1.
            assertEquals(Money(1), PriceMath.applyPercentOff(Money(1), 5_000, Rounding.HALF_EVEN))
            assertEquals(Money(0), PriceMath.applyPercentOff(Money(1), 5_000, Rounding.HALF_UP))
            assertEquals(Money(1), PriceMath.applyPercentOff(Money(1), 5_000, Rounding.DOWN))
        }

        @Test
        fun `a discount over one hundred percent floors the price at zero`() {
            assertEquals(Money(0), PriceMath.applyPercentOff(Money(100), 15_000, Rounding.DOWN))
        }
    }

    // ------------------------------------------------------------ stacking order

    @Nested
    inner class StackingOrder {

        private val base = Money(1_000_00)
        private val tenPercent = Discount.Percent(1_000)
        private val hundredOff = Discount.Flat(Money(100_00))

        @Test
        fun `percent then flat`() {
            // 1000 → 900 (10% off) → 800 (−₹100)
            assertEquals(Money(800_00), PriceMath.applyDiscounts(base, listOf(tenPercent, hundredOff), Rounding.HALF_UP))
        }

        @Test
        fun `flat then percent`() {
            // 1000 → 900 (−₹100) → 810 (10% off)
            assertEquals(Money(810_00), PriceMath.applyDiscounts(base, listOf(hundredOff, tenPercent), Rounding.HALF_UP))
        }

        @Test
        fun `the order changes the answer`() {
            val a = PriceMath.applyDiscounts(base, listOf(tenPercent, hundredOff), Rounding.HALF_UP)
            val b = PriceMath.applyDiscounts(base, listOf(hundredOff, tenPercent), Rounding.HALF_UP)
            assertTrue(a != b, "stacking order is not commutative: $a vs $b")
        }

        @Test
        fun `a flat discount larger than the amount floors at zero`() {
            assertEquals(Money(0), PriceMath.applyDiscounts(Money(50_00), listOf(Discount.Flat(Money(80_00))), Rounding.DOWN))
        }
    }

    // -------------------------------------------------------------------- tax

    @Nested
    inner class Tax {

        @Test
        fun `tax is added on the amount`() {
            assertEquals(Money(118_00), PriceMath.applyTax(Money(100_00), taxBasisPoints = 1_800, rounding = Rounding.HALF_UP))
        }

        @Test
        fun `a half-paise tax breaks ties by the stated rounding`() {
            // 50% tax of 1 minor = 0.5. HALF_EVEN → +0 → 1; HALF_UP → +1 → 2.
            assertEquals(Money(1), PriceMath.applyTax(Money(1), 5_000, Rounding.HALF_EVEN))
            assertEquals(Money(2), PriceMath.applyTax(Money(1), 5_000, Rounding.HALF_UP))
        }
    }

    // --------------------------------------------------------- price change

    @Nested
    inner class PriceChangeDetection {

        @Test
        fun `an unchanged price reports unchanged`() {
            assertEquals(PriceChange.Unchanged, PriceMath.detectPriceChange(Money(500_00), Money(500_00)))
        }

        @Test
        fun `a higher price at checkout reports an increase with the delta`() {
            assertEquals(PriceChange.Increased(Money(50_00)), PriceMath.detectPriceChange(Money(500_00), Money(550_00)))
        }

        @Test
        fun `a lower price at checkout reports a decrease with the delta`() {
            assertEquals(PriceChange.Decreased(Money(50_00)), PriceMath.detectPriceChange(Money(500_00), Money(450_00)))
        }
    }
}
