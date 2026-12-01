package com.worthour.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Test
import java.time.LocalDate

class SubscriptionRolloverHelperTest {

    @Test
    fun `payment date is today - keeps date as D-Day and returns null`() {
        val today = LocalDate.of(2026, 12, 2)
        val subscription = SubscriptionEntity(
            id = 1L,
            name = "Test Sub",
            price = 10000,
            nextPaymentDate = today,
            freeTrialEndDate = null,
            cycle = PaymentCycle.MONTHLY,
            analysisType = AnalysisType.TIME_TRACKING
        )

        val result = SubscriptionRolloverHelper.rolloverIfNeeded(subscription, today)

        assertNull(result)
    }

    @Test
    fun `monthly payment 1 day past on 12-3 - rolls over by 30 days to 2027-01-01`() {
        val today = LocalDate.of(2026, 12, 3)
        val pastDate = LocalDate.of(2026, 12, 2)
        val subscription = SubscriptionEntity(
            id = 2L,
            name = "Monthly Sub",
            price = 10000,
            nextPaymentDate = pastDate,
            freeTrialEndDate = null,
            cycle = PaymentCycle.MONTHLY,
            analysisType = AnalysisType.TIME_TRACKING
        )

        val result = SubscriptionRolloverHelper.rolloverIfNeeded(subscription, today)

        assertNotNull(result)
        assertEquals(LocalDate.of(2027, 1, 1), result!!.nextPaymentDate)
    }

    @Test
    fun `monthly payment 90 days past - advances to first date on or after today and is idempotent`() {
        val today = LocalDate.of(2026, 12, 1)
        val pastDate = LocalDate.of(2026, 9, 1)
        val subscription = SubscriptionEntity(
            id = 3L,
            name = "Long Past Sub",
            price = 10000,
            nextPaymentDate = pastDate,
            freeTrialEndDate = null,
            cycle = PaymentCycle.MONTHLY,
            analysisType = AnalysisType.TIME_TRACKING
        )

        val result = SubscriptionRolloverHelper.rolloverIfNeeded(subscription, today)

        assertNotNull(result)
        assertEquals(LocalDate.of(2026, 12, 30), result!!.nextPaymentDate)

        val secondRunResult = SubscriptionRolloverHelper.rolloverIfNeeded(result, today)
        assertNull(secondRunResult)
    }

    @Test
    fun `free trial end date past - clears freeTrialEndDate to null and rolls over next payment`() {
        val today = LocalDate.of(2026, 11, 16)
        val trialEnd = LocalDate.of(2026, 11, 15)
        val subscription = SubscriptionEntity(
            id = 4L,
            name = "Trial Sub",
            price = 10000,
            nextPaymentDate = trialEnd,
            freeTrialEndDate = trialEnd,
            cycle = PaymentCycle.MONTHLY,
            analysisType = AnalysisType.TIME_TRACKING
        )

        val result = SubscriptionRolloverHelper.rolloverIfNeeded(subscription, today)

        assertNotNull(result)
        assertNull(result!!.freeTrialEndDate)
        assertEquals(LocalDate.of(2026, 12, 15), result.nextPaymentDate)
    }

    @Test
    fun `yearly payment on leap year 2-29 - rolls over to 2-28 next year`() {
        val today = LocalDate.of(2028, 3, 1)
        val leapYearDate = LocalDate.of(2028, 2, 29)
        val subscription = SubscriptionEntity(
            id = 5L,
            name = "Yearly Leap Sub",
            price = 120000,
            nextPaymentDate = leapYearDate,
            freeTrialEndDate = null,
            cycle = PaymentCycle.YEARLY,
            analysisType = AnalysisType.TIME_TRACKING
        )

        val result = SubscriptionRolloverHelper.rolloverIfNeeded(subscription, today)

        assertNotNull(result)
        assertEquals(LocalDate.of(2029, 2, 28), result!!.nextPaymentDate)

        val nextYearToday = LocalDate.of(2029, 3, 1)
        val secondYearResult = SubscriptionRolloverHelper.rolloverIfNeeded(result, nextYearToday)
        assertNotNull(secondYearResult)
        assertEquals(LocalDate.of(2030, 2, 28), secondYearResult!!.nextPaymentDate)
    }
}
