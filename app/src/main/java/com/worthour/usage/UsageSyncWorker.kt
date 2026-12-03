package com.worthour.usage

import android.content.Context
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import com.worthour.data.ExchangeRateRepository

class UsageSyncWorker(
    appContext: Context,
    workerParams: WorkerParameters
) : CoroutineWorker(appContext, workerParams) {

    override suspend fun doWork(): Result {
        // Process payment date rollover first (runs even if usage stats or notification permission is disabled)
        try {
            com.worthour.data.SubscriptionRolloverManager.processAllSubscriptionsRollover(applicationContext)
        } catch (e: Exception) {
            // Do not fail worker if rollover encounters an issue
        }

        // Fetch exchange rate (runs even if usage stats permission is disabled)
        try {
            ExchangeRateRepository(applicationContext).fetchUsdToKrwRate()
        } catch (e: Exception) {
            // Do not fail worker if exchange rate fetch fails
        }

        val permissionChecker = UsagePermissionChecker(applicationContext)
        if (!permissionChecker.hasUsageStatsPermission()) {
            return Result.success()
        }

        UsageSyncManager.syncRecentDays(applicationContext, days = 7)
        return Result.success()
    }
}
