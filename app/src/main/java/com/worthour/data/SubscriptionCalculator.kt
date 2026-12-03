package com.worthour.data

import com.worthour.ui.home.UpcomingPaymentItem
import java.time.LocalDate
import java.time.temporal.ChronoUnit
import java.util.Locale
import kotlin.math.round

object SubscriptionCalculator {

    /**
     * Calculates the Monthly Equivalent spending text for display (e.g. "₩59,800", "$9.99", or "₩59,800 + $9.99").
     * Excludes ongoing free trials (where today < freeTrialEndDate).
     * If usdToKrwRate is provided, converts USD to target currency (KRW or USD).
     * If usdToKrwRate is null, excludes USD from KRW total and displays separate amounts ("₩59,800 + $9.99").
     */
    fun calculateMonthlyTotalText(
        subscriptions: List<SubscriptionEntity>,
        today: LocalDate = LocalDate.now(),
        usdToKrwRate: Double? = null,
        targetCurrency: Currency = Currency.KRW
    ): String {
        val activeForSpending = subscriptions.filter { sub ->
            val trialEnd = sub.freeTrialEndDate
            trialEnd == null || !today.isBefore(trialEnd)
        }

        if (usdToKrwRate != null) {
            if (targetCurrency == Currency.KRW) {
                val krwTotal = activeForSpending.sumOf { sub ->
                    CurrencyConverter.toMonthlyPrice(
                        price = sub.price,
                        fromCurrency = sub.currency,
                        targetCurrency = Currency.KRW,
                        cycle = sub.cycle,
                        usdToKrwRate = usdToKrwRate
                    ) ?: 0.0
                }
                return String.format(Locale.US, "₩%,d", round(krwTotal).toInt())
            } else {
                val usdTotal = activeForSpending.sumOf { sub ->
                    CurrencyConverter.toMonthlyPrice(
                        price = sub.price,
                        fromCurrency = sub.currency,
                        targetCurrency = Currency.USD,
                        cycle = sub.cycle,
                        usdToKrwRate = usdToKrwRate
                    ) ?: 0.0
                }
                return String.format(Locale.US, "$%.2f", usdTotal)
            }
        } else {
            var krwTotal = 0.0
            var usdTotal = 0.0
            for (sub in activeForSpending) {
                if (sub.currency == Currency.USD) {
                    val dollars = sub.price / 100.0
                    val monthlyUsd = if (sub.cycle == PaymentCycle.YEARLY) dollars / 12.0 else dollars
                    usdTotal += monthlyUsd
                } else {
                    val won = sub.price.toDouble()
                    val monthlyKrw = if (sub.cycle == PaymentCycle.YEARLY) won / 12.0 else won
                    krwTotal += monthlyKrw
                }
            }
            return when {
                usdTotal > 0.0 && krwTotal > 0.0 -> String.format(Locale.US, "₩%,d + $%.2f", round(krwTotal).toInt(), usdTotal)
                usdTotal > 0.0 -> String.format(Locale.US, "$%.2f", usdTotal)
                else -> String.format(Locale.US, "₩%,d", round(krwTotal).toInt())
            }
        }
    }

    /**
     * Calculates the Monthly Equivalent total spending in KRW (integer).
     * Excludes ongoing free trials (where today < freeTrialEndDate).
     * If usdToKrwRate is null, USD subscriptions are EXCLUDED from the KRW sum.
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
            if (sub.currency == Currency.USD) {
                if (usdToKrwRate != null) {
                    CurrencyConverter.toMonthlyKrw(
                        price = sub.price,
                        currency = Currency.USD,
                        cycle = sub.cycle,
                        usdToKrwRate = usdToKrwRate
                    ) ?: 0.0
                } else {
                    0.0
                }
            } else {
                if (sub.cycle == PaymentCycle.YEARLY) sub.price.toDouble() / 12.0 else sub.price.toDouble()
            }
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
