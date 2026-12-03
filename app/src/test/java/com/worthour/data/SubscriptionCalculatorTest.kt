package com.worthour.data

import org.junit.Assert.assertEquals
import org.junit.Test
import java.time.LocalDate

class SubscriptionCalculatorTest {

    @Test
    fun `calculateMonthlyTotalText with rate converts USD to KRW`() {
        val krwSub = SubscriptionEntity(
            id = 1L,
            name = "Melon",
            price = 10000,
            nextPaymentDate = LocalDate.now().plusDays(10),
            freeTrialEndDate = null,
            cycle = PaymentCycle.MONTHLY,
            analysisType = AnalysisType.TIME_TRACKING,
            currency = Currency.KRW
        )
        val usdSub = SubscriptionEntity(
            id = 2L,
            name = "ChatGPT",
            price = 999, // $9.99
            nextPaymentDate = LocalDate.now().plusDays(10),
            freeTrialEndDate = null,
            cycle = PaymentCycle.MONTHLY,
            analysisType = AnalysisType.TIME_TRACKING,
            currency = Currency.USD
        )

        val resultText = SubscriptionCalculator.calculateMonthlyTotalText(
            subscriptions = listOf(krwSub, usdSub),
            today = LocalDate.now(),
            usdToKrwRate = 1350.0,
            targetCurrency = Currency.KRW
        )

        assertEquals("₩23,486", resultText)
    }

    @Test
    fun `calculateMonthlyTotalText without rate returns separate KRW and USD strings`() {
        val krwSub = SubscriptionEntity(
            id = 1L,
            name = "Melon",
            price = 59800,
            nextPaymentDate = LocalDate.now().plusDays(10),
            freeTrialEndDate = null,
            cycle = PaymentCycle.MONTHLY,
            analysisType = AnalysisType.TIME_TRACKING,
            currency = Currency.KRW
        )
        val usdSub = SubscriptionEntity(
            id = 2L,
            name = "ChatGPT",
            price = 999, // $9.99
            nextPaymentDate = LocalDate.now().plusDays(10),
            freeTrialEndDate = null,
            cycle = PaymentCycle.MONTHLY,
            analysisType = AnalysisType.TIME_TRACKING,
            currency = Currency.USD
        )

        val resultText = SubscriptionCalculator.calculateMonthlyTotalText(
            subscriptions = listOf(krwSub, usdSub),
            today = LocalDate.now(),
            usdToKrwRate = null
        )

        assertEquals("₩59,800 + $9.99", resultText)
    }

    @Test
    fun `calculateMonthlyTotalText without rate and only USD returns USD string`() {
        val usdSub = SubscriptionEntity(
            id = 1L,
            name = "ChatGPT",
            price = 999, // $9.99
            nextPaymentDate = LocalDate.now().plusDays(10),
            freeTrialEndDate = null,
            cycle = PaymentCycle.MONTHLY,
            analysisType = AnalysisType.TIME_TRACKING,
            currency = Currency.USD
        )

        val resultText = SubscriptionCalculator.calculateMonthlyTotalText(
            subscriptions = listOf(usdSub),
            today = LocalDate.now(),
            usdToKrwRate = null
        )

        assertEquals("$9.99", resultText)
    }

    @Test
    fun `calculateMonthlyTotal without rate excludes USD from KRW sum`() {
        val krwSub = SubscriptionEntity(
            id = 1L,
            name = "Melon",
            price = 10000,
            nextPaymentDate = LocalDate.now().plusDays(10),
            freeTrialEndDate = null,
            cycle = PaymentCycle.MONTHLY,
            analysisType = AnalysisType.TIME_TRACKING,
            currency = Currency.KRW
        )
        val usdSub = SubscriptionEntity(
            id = 2L,
            name = "ChatGPT",
            price = 999, // $9.99
            nextPaymentDate = LocalDate.now().plusDays(10),
            freeTrialEndDate = null,
            cycle = PaymentCycle.MONTHLY,
            analysisType = AnalysisType.TIME_TRACKING,
            currency = Currency.USD
        )

        val totalKrw = SubscriptionCalculator.calculateMonthlyTotal(
            subscriptions = listOf(krwSub, usdSub),
            today = LocalDate.now(),
            usdToKrwRate = null
        )

        assertEquals(10000, totalKrw)
    }
}
