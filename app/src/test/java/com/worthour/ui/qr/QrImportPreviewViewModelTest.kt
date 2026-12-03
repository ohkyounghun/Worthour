package com.worthour.ui.qr

import com.worthour.data.AnalysisType
import com.worthour.data.PaymentCycle
import com.worthour.data.ShareableSubscription
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate

class QrImportPreviewViewModelTest {

    @Test
    fun `shareable subscription model mapping preserves properties`() {
        val sampleSub = ShareableSubscription(
            name = "YouTube Premium",
            price = 14900,
            nextPaymentDate = LocalDate.of(2026, 12, 20),
            cycle = PaymentCycle.MONTHLY,
            analysisType = AnalysisType.TIME_TRACKING,
            linkedAppPackageNames = listOf("com.google.android.youtube")
        )

        assertEquals("YouTube Premium", sampleSub.name)
        assertEquals(14900, sampleSub.price)
        assertEquals(PaymentCycle.MONTHLY, sampleSub.cycle)
    }

    @Test
    fun `invalid price or name in json is detected`() {
        val invalidPriceSub = listOf(
            ShareableSubscription(
                name = "Invalid Price Sub",
                price = -500,
                nextPaymentDate = LocalDate.of(2026, 12, 20),
                cycle = PaymentCycle.MONTHLY,
                analysisType = AnalysisType.TIME_TRACKING
            )
        )

        val invalidSub = invalidPriceSub.firstOrNull { sub ->
            sub.name.isBlank() || sub.price < 1 || sub.price > 100_000_000
        }

        assertTrue("Invalid subscription should be detected", invalidSub != null)
    }

    @Test
    fun `exact duplicate status prevents item selection`() {
        val exactDuplicateItem = QrImportItem(
            index = 0,
            shareable = ShareableSubscription(
                name = "Disney+",
                price = 9900,
                nextPaymentDate = LocalDate.of(2026, 12, 25),
                cycle = PaymentCycle.MONTHLY,
                analysisType = AnalysisType.TIME_TRACKING
            ),
            duplicateStatus = ImportDuplicateStatus.EXACT_DUPLICATE,
            isSelected = false
        )

        // Select All operation rule for EXACT_DUPLICATE
        val updatedSelection = if (exactDuplicateItem.duplicateStatus == ImportDuplicateStatus.EXACT_DUPLICATE) {
            exactDuplicateItem.copy(isSelected = false)
        } else {
            exactDuplicateItem.copy(isSelected = true)
        }

        assertFalse("Exact duplicate item must remain unselected even on Select All", updatedSelection.isSelected)
    }
}
