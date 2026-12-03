package com.worthour.data

import java.time.LocalDate

object SubscriptionRolloverHelper {

    /**
     * Checks if [subscription] requires date rollover as of [today].
     * Returns an updated SubscriptionEntity with new nextPaymentDate and/or freeTrialEndDate = null,
     * or null if no rollover/change is required.
     */
    fun rolloverIfNeeded(
        subscription: SubscriptionEntity,
        today: LocalDate = LocalDate.now()
    ): SubscriptionEntity? {
        var nextPay = subscription.nextPaymentDate
        var trialEnd = subscription.freeTrialEndDate
        var updated = false

        // 1. Free Trial Expiration:
        // Trial is active through trialEnd (today <= trialEnd).
        // Once today > trialEnd, trial is over: set trialEnd = null and roll over nextPay if needed.
        if (trialEnd != null && today.isAfter(trialEnd)) {
            trialEnd = null
            updated = true
        }

        // 2. Next Payment Date Rollover:
        // Keep nextPaymentDate if nextPay >= today (if nextPay == today, it's D-Day).
        // Only roll over if nextPay < today.
        if (nextPay.isBefore(today)) {
            updated = true
            while (nextPay.isBefore(today)) {
                nextPay = when (subscription.cycle) {
                    PaymentCycle.MONTHLY -> nextPay.plusMonths(1)
                    PaymentCycle.YEARLY -> nextPay.plusYears(1)
                }
            }
        }

        return if (updated) {
            subscription.copy(
                nextPaymentDate = nextPay,
                freeTrialEndDate = trialEnd
            )
        } else null
    }
}
