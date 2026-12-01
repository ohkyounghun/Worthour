package com.worthour.data

import android.content.Context
import com.worthour.notification.PaymentNotificationScheduler
import com.worthour.widget.WorthourWidgetReceiver
import kotlinx.coroutines.flow.firstOrNull
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import java.time.LocalDate

object SubscriptionRolloverManager {

    private val mutex = Mutex()

    /**
     * Checks and performs rollover for all subscriptions in Room DB as of [today].
     * Mutex-protected to prevent concurrent executions from double-rolling or race conditions.
     * Updates Room DB only if dates in DB match the queried dates (preserving user concurrent edits).
     * Refreshes Widget regardless of permissions, and reschedules Notifications if permission granted.
     */
    suspend fun processAllSubscriptionsRollover(
        context: Context,
        today: LocalDate = LocalDate.now()
    ) {
        mutex.withLock {
            val database = AppDatabase.getDatabase(context)
            val repository = SubscriptionRepository(database.subscriptionDao())
            val subscriptions = repository.getAllSubscriptions().firstOrNull() ?: emptyList()

            var anyUpdated = false

            subscriptions.forEach { sub ->
                // Re-fetch current DB state right before rollover
                val currentInDb = repository.getSubscriptionById(sub.id).firstOrNull() ?: return@forEach

                val updatedSub = SubscriptionRolloverHelper.rolloverIfNeeded(currentInDb, today)
                if (updatedSub != null) {
                    // Update ONLY the date fields in DB, conditional on dates and cycle matching expected values
                    val rowsUpdated = repository.updateSubscriptionDatesIfUnchanged(
                        id = currentInDb.id,
                        expectedNextPaymentDate = currentInDb.nextPaymentDate,
                        expectedFreeTrialEndDate = currentInDb.freeTrialEndDate,
                        expectedCycle = currentInDb.cycle,
                        newNextPaymentDate = updatedSub.nextPaymentDate,
                        newFreeTrialEndDate = updatedSub.freeTrialEndDate
                    )

                    if (rowsUpdated > 0) {
                        anyUpdated = true
                        val freshlyUpdatedSub = currentInDb.copy(
                            nextPaymentDate = updatedSub.nextPaymentDate,
                            freeTrialEndDate = updatedSub.freeTrialEndDate
                        )

                        // Schedule notification if permission is granted
                        if (PaymentNotificationScheduler.hasNotificationPermission(context)) {
                            PaymentNotificationScheduler.scheduleNotification(context, freshlyUpdatedSub)
                        }
                    }
                }
            }

            if (anyUpdated) {
                // Refresh Widget (runs regardless of notification permission)
                WorthourWidgetReceiver.updateWidgets(context)
            }
        }
    }
}
