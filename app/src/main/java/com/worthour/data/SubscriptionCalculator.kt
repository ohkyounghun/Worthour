package com.worthour.data

import com.worthour.ui.home.UpcomingPaymentItem
import java.time.LocalDate
import java.time.temporal.ChronoUnit
import kotlin.math.round

object SubscriptionCalculator {

    /**
     * Calculates the Monthly Equivalent total spending in KRW.
     * Excludes ongoing free trials (where today < freeTrialEndDate).
     * Yearly subscriptions contribute price / 12.
     * Uses CurrencyConverter to convert USD subscriptions using usdToKrwRate.
     */
    fun calculateMonthlyTotal(
        subscriptions: List<SubscriptionEntity>,
        today: LocalDate = LocalDate.now(),
        usdToKrwRate: Double? = null
    ): Int {
        val activeForSpending = subscriptions.filter { sub ->
            val trialEnd = sub.freeTrialEndDate
            trialEnd == null || !today.isBefore(trialEnd)
        }

        val totalSpendingDouble = activeForSpending.sumOf { sub ->
            CurrencyConverter.toMonthlyKrw(
                price = sub.price,
                currency = sub.currency,
                cycle = sub.cycle,
                usdToKrwRate = usdToKrwRate ?: 1300.0
            ) ?: (if (sub.cycle == PaymentCycle.YEARLY) sub.price.toDouble() / 12.0 else sub.price.toDouble())
        }
        return round(totalSpendingDouble).toInt()
    }

    /**
     * Finds the nearest upcoming payment (today or in future), sorted by nextPaymentDate ascending.
     * Returns null if no upcoming payment exists.
     */
    fun findUpcomingPayment(
        subscriptions: List<SubscriptionEntity>,
        today: LocalDate = LocalDate.now()
    ): UpcomingPaymentItem? {
        return subscriptions.filter { !it.nextPaymentDate.isBefore(today) }
            .minByOrNull { it.nextPaymentDate }
            ?.let { sub ->
                val days = ChronoUnit.DAYS.between(today, sub.nextPaymentDate)
                UpcomingPaymentItem(sub, days)
            }
    }
}
