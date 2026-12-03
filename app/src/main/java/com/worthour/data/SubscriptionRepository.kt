package com.worthour.data

import androidx.room.withTransaction
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.firstOrNull

class SubscriptionRepository(private val subscriptionDao: SubscriptionDao) {

    fun getAllSubscriptions(): Flow<List<SubscriptionEntity>> {
        return subscriptionDao.getAllSubscriptions()
    }

    fun getSubscriptionById(id: Long): Flow<SubscriptionEntity?> {
        return subscriptionDao.getSubscriptionById(id)
    }

    fun getLinkedApps(subId: Long): Flow<List<AppEntity>> {
        return subscriptionDao.getLinkedApps(subId)
    }

    suspend fun saveSubscriptionWithApps(
        subscription: SubscriptionEntity,
        packageNames: List<String>
    ): Long {
        val subId = if (subscription.id == 0L) {
            subscriptionDao.insertSubscription(subscription)
        } else {
            subscriptionDao.updateSubscription(subscription)
            subscription.id
        }
        subscriptionDao.deleteLinkedApps(subId)
        packageNames.distinct().forEach { pkg ->
            if (pkg.isNotBlank()) {
                subscriptionDao.insertApp(AppEntity(subscriptionId = subId, packageName = pkg))
            }
        }
        return subId
    }

    suspend fun deleteSubscriptionById(id: Long) {
        subscriptionDao.deleteLinkedApps(id)
        subscriptionDao.deleteSubscriptionById(id)
    }

    suspend fun deleteAllSubscriptions() {
        subscriptionDao.deleteAllLinkedApps()
        subscriptionDao.deleteAllSubscriptions()
    }

    suspend fun insertSubscription(subscription: SubscriptionEntity): Long {
        return subscriptionDao.insertSubscription(subscription)
    }

    suspend fun updateSubscription(subscription: SubscriptionEntity) {
        subscriptionDao.updateSubscription(subscription)
    }

    suspend fun updateSubscriptionDatesIfUnchanged(
        id: Long,
        expectedNextPaymentDate: java.time.LocalDate,
        expectedFreeTrialEndDate: java.time.LocalDate?,
        expectedCycle: PaymentCycle,
        newNextPaymentDate: java.time.LocalDate,
        newFreeTrialEndDate: java.time.LocalDate?
    ): Int {
        return subscriptionDao.updateSubscriptionDatesIfUnchanged(
            id = id,
            expectedNextPaymentDate = expectedNextPaymentDate,
            expectedFreeTrialEndDate = expectedFreeTrialEndDate,
            expectedCycle = expectedCycle,
            newNextPaymentDate = newNextPaymentDate,
            newFreeTrialEndDate = newFreeTrialEndDate
        )
    }

    suspend fun deleteSubscription(subscription: SubscriptionEntity) {
        subscriptionDao.deleteSubscription(subscription)
    }

    suspend fun insertApp(app: AppEntity): Long {
        return subscriptionDao.insertApp(app)
    }

    suspend fun deleteLinkedApps(subId: Long) {
        subscriptionDao.deleteLinkedApps(subId)
    }

    suspend fun importShareableSubscriptionsTransaction(
        database: AppDatabase,
        shareables: List<ShareableSubscription>,
        today: java.time.LocalDate = java.time.LocalDate.now()
    ): List<SubscriptionEntity> {
        val newlySaved = mutableListOf<SubscriptionEntity>()

        database.withTransaction {
            for (shareable in shareables) {
                val shareableEntity = shareable.toSubscriptionEntity(id = 0L)
                val rolledEntity = SubscriptionRolloverHelper.rolloverIfNeeded(shareableEntity, today) ?: shareableEntity

                val existingSubs = subscriptionDao.getAllSubscriptions().firstOrNull() ?: emptyList()
                val exactDuplicate = existingSubs.firstOrNull { existing ->
                    val rolledExisting = SubscriptionRolloverHelper.rolloverIfNeeded(existing, today) ?: existing
                    rolledExisting.name.trim().equals(rolledEntity.name.trim(), ignoreCase = true) &&
                    rolledExisting.price == rolledEntity.price &&
                    rolledExisting.cycle == rolledEntity.cycle &&
                    rolledExisting.nextPaymentDate == rolledEntity.nextPaymentDate &&
                    rolledExisting.freeTrialEndDate == rolledEntity.freeTrialEndDate
                }

                if (exactDuplicate == null) {
                    val savedId = saveSubscriptionWithApps(rolledEntity, shareable.linkedAppPackageNames)
                    newlySaved.add(rolledEntity.copy(id = savedId))
                }
            }
        }

        return newlySaved
    }
}
