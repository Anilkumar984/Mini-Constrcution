package com.example.core.domain

import com.example.core.common.MoneyUtils
import com.example.core.common.TimezoneUtils
import java.math.BigDecimal
import java.math.RoundingMode
import java.time.Duration
import java.time.Instant

data class BillingResult(
    val elapsedSeconds: Long,
    val billableMinutes: Int,
    val subtotal: BigDecimal,
    val discount: BigDecimal,
    val adjustment: BigDecimal,
    val total: BigDecimal,
    val paid: BigDecimal,
    val refunded: BigDecimal,
    val balance: BigDecimal
)

/**
 * Pure BigDecimal billing engine mirroring the PostgreSQL `compute_rental_amount` RPC.
 * Uses server timestamps (startedAt / pausedAt / endedAt) as the financial source of truth.
 */
object BillingEngine {

    fun elapsedSeconds(
        session: RentalSession,
        now: Instant = Instant.now()
    ): Long {
        val start = TimezoneUtils.parseInstant(session.startedAt)
        val effectiveEnd = when {
            session.status == SessionStatus.COMPLETED && !session.endedAt.isNullOrBlank() ->
                TimezoneUtils.parseInstant(session.endedAt)
            session.status == SessionStatus.PAUSED && !session.pausedAt.isNullOrBlank() ->
                TimezoneUtils.parseInstant(session.pausedAt)
            else -> now
        }
        val rawSeconds = Duration.between(start, effectiveEnd).seconds.coerceAtLeast(0L)
        return (rawSeconds - session.totalPausedSeconds.toLong()).coerceAtLeast(0L)
    }

    /**
     * Computes the minimum charge for a given minimum play time (e.g., 15 minutes minimum).
     */
    fun computeMinimumCharge(
        minimumMinutes: Int,
        rentalRate: BigDecimal,
        incrementMinutes: Int,
        roundingMode: RoundingModeType
    ): BigDecimal {
        if (minimumMinutes <= 0 || rentalRate <= BigDecimal.ZERO) return BigDecimal.ZERO
        val inc = incrementMinutes.coerceAtLeast(1)
        val units = if (roundingMode == RoundingModeType.ROUND_UP) {
            BigDecimal.valueOf(minimumMinutes.toLong())
                .divide(BigDecimal.valueOf(inc.toLong()), 0, RoundingMode.CEILING)
        } else {
            BigDecimal.valueOf(minimumMinutes.toLong())
                .divide(BigDecimal.valueOf(inc.toLong()), 4, RoundingMode.HALF_UP)
        }
        return units.multiply(rentalRate).setScale(2, RoundingMode.HALF_UP)
    }

    fun calculate(
        elapsedSeconds: Long,
        pricingMethod: PricingMethod,
        rentalRate: BigDecimal,
        minimumCharge: BigDecimal = BigDecimal.ZERO,
        incrementMinutes: Int = pricingMethod.defaultIncrementMinutes,
        gracePeriodMinutes: Int = 0,
        roundingMode: RoundingModeType = RoundingModeType.ROUND_UP,
        fixedPackageMinutes: Int? = null,
        minimumMinutes: Int = 0,
        discountAmount: BigDecimal = BigDecimal.ZERO,
        adjustmentAmount: BigDecimal = BigDecimal.ZERO,
        paidAmount: BigDecimal = BigDecimal.ZERO,
        refundedAmount: BigDecimal = BigDecimal.ZERO
    ): BillingResult {
        val safeElapsed = elapsedSeconds.coerceAtLeast(0L)
        val safeGraceSec = gracePeriodMinutes.coerceAtLeast(0) * 60L
        val safeMin = minimumCharge.coerceAtLeast(BigDecimal.ZERO).setScale(2, RoundingMode.HALF_UP)
        val safeRate = rentalRate.coerceAtLeast(BigDecimal.ZERO).setScale(2, RoundingMode.HALF_UP)

        val effectiveSeconds = (safeElapsed - safeGraceSec).coerceAtLeast(0L)

        val (rawBillableMinutes, rawSubtotal) = when {
            effectiveSeconds == 0L && safeElapsed <= safeGraceSec -> {
                0 to safeMin
            }
            pricingMethod == PricingMethod.FIXED_PACKAGE -> {
                val mins = fixedPackageMinutes?.takeIf { it > 0 } ?: incrementMinutes.coerceAtLeast(1)
                mins to maxOf(safeMin, safeRate)
            }
            else -> {
                val unitMinutes = when (pricingMethod) {
                    PricingMethod.PER_MIN -> 1
                    PricingMethod.PER_5_MIN -> 5
                    PricingMethod.PER_10_MIN -> 10
                    PricingMethod.PER_15_MIN -> 15
                    PricingMethod.PER_HOUR -> 60
                    PricingMethod.FIXED_PACKAGE -> incrementMinutes.coerceAtLeast(1)
                }
                val unitSeconds = BigDecimal.valueOf(unitMinutes * 60L)
                val effBd = BigDecimal.valueOf(effectiveSeconds)

                if (roundingMode == RoundingModeType.ROUND_UP) {
                    val units = effBd.divide(unitSeconds, 0, RoundingMode.CEILING)
                    val mins = (units.toInt() * unitMinutes)
                    val amount = units.multiply(safeRate).setScale(2, RoundingMode.HALF_UP)
                    mins to maxOf(safeMin, amount)
                } else {
                    val mins = effBd.divide(BigDecimal.valueOf(60L), 0, RoundingMode.CEILING).toInt()
                    val units = effBd.divide(unitSeconds, 6, RoundingMode.HALF_UP)
                    val amount = units.multiply(safeRate).setScale(2, RoundingMode.HALF_UP)
                    mins to maxOf(safeMin, amount)
                }
            }
        }

        val billableMinutes = if (minimumMinutes > 0) {
            maxOf(minimumMinutes, rawBillableMinutes)
        } else {
            rawBillableMinutes
        }

        val subtotal = rawSubtotal.setScale(2, RoundingMode.HALF_UP)
        val discount = discountAmount.coerceAtLeast(BigDecimal.ZERO).setScale(2, RoundingMode.HALF_UP)
        val adjustment = adjustmentAmount.setScale(2, RoundingMode.HALF_UP)
        val total = (subtotal - discount + adjustment)
            .coerceAtLeast(BigDecimal.ZERO)
            .setScale(2, RoundingMode.HALF_UP)
        val paid = paidAmount.coerceAtLeast(BigDecimal.ZERO).setScale(2, RoundingMode.HALF_UP)
        val refunded = refundedAmount.coerceAtLeast(BigDecimal.ZERO).setScale(2, RoundingMode.HALF_UP)
        val netPaid = paid - refunded
        val balance = (total - netPaid).setScale(2, RoundingMode.HALF_UP)

        return BillingResult(
            elapsedSeconds = safeElapsed,
            billableMinutes = billableMinutes,
            subtotal = subtotal,
            discount = discount,
            adjustment = adjustment,
            total = total,
            paid = paid,
            refunded = refunded,
            balance = balance
        )
    }

    fun calculateForSession(
        session: RentalSession,
        now: Instant = Instant.now(),
        discountOverride: BigDecimal? = null,
        adjustmentOverride: BigDecimal? = null
    ): BillingResult {
        val elapsed = elapsedSeconds(session, now)
        val checkoutGraceSec = maxOf(session.snapGraceMinutes, 3) * 60L
        val plannedSec = (session.plannedMinutes ?: 0) * 60L
        val billableElapsed = if (
            session.status.isLive &&
            plannedSec > 0L &&
            elapsed > plannedSec &&
            elapsed <= plannedSec + checkoutGraceSec
        ) {
            plannedSec
        } else {
            elapsed
        }
        val calc = calculate(
            elapsedSeconds = billableElapsed,
            pricingMethod = session.snapPricingMethod,
            rentalRate = MoneyUtils.bd(session.snapRentalRate),
            minimumCharge = MoneyUtils.bd(session.snapMinimumCharge),
            incrementMinutes = session.snapIncrementMinutes,
            gracePeriodMinutes = session.snapGraceMinutes,
            roundingMode = session.snapRoundingMode,
            fixedPackageMinutes = session.snapFixedPackageMinutes,
            discountAmount = discountOverride ?: MoneyUtils.bd(session.discountAmount),
            adjustmentAmount = adjustmentOverride ?: MoneyUtils.bd(session.adjustmentAmount),
            paidAmount = MoneyUtils.bd(session.paidAmount),
            refundedAmount = MoneyUtils.bd(session.refundedAmount)
        )
        return calc.copy(elapsedSeconds = elapsed)
    }

    /**
     * Computes the expected 1-session charge for a session's planned duration (e.g. 15 min).
     */
    fun plannedChargeForSession(session: RentalSession): BigDecimal? {
        val mins = session.plannedMinutes?.takeIf { it > 0 } ?: return null
        return calculate(
            elapsedSeconds = mins * 60L,
            pricingMethod = session.snapPricingMethod,
            rentalRate = MoneyUtils.bd(session.snapRentalRate),
            minimumCharge = MoneyUtils.bd(session.snapMinimumCharge),
            incrementMinutes = session.snapIncrementMinutes,
            gracePeriodMinutes = session.snapGraceMinutes,
            roundingMode = session.snapRoundingMode,
            fixedPackageMinutes = session.snapFixedPackageMinutes
        ).subtotal
    }

    /**
     * Estimates the rental price for a toy over an intended duration.
     */
    fun estimateToyPrice(toy: Toy, targetMinutes: Int): BigDecimal {
        val targetSec = targetMinutes.coerceAtLeast(1) * 60L
        val res = calculate(
            elapsedSeconds = targetSec,
            pricingMethod = toy.pricingMethod,
            rentalRate = MoneyUtils.bd(toy.rentalRate),
            minimumCharge = MoneyUtils.bd(toy.minimumCharge),
            incrementMinutes = toy.billingIncrementMinutes,
            gracePeriodMinutes = toy.gracePeriodMinutes,
            roundingMode = toy.roundingMode,
            fixedPackageMinutes = toy.fixedPackageMinutes
        )
        return res.total
    }
}
