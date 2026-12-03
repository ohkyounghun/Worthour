package com.worthour.data

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow
import java.time.LocalDate

@Dao
interface SubscriptionDao {
    @Insert
    suspend fun insertSubscription(subscription: SubscriptionEntity): Long

    @Update
    suspend fun updateSubscription(subscription: SubscriptionEntity)

    @Delete
    suspend fun deleteSubscription(subscription: SubscriptionEntity)

    @Insert
    suspend fun insertApp(app: AppEntity): Long

    @Query("DELETE FROM linked_apps WHERE subscriptionId = :subId")
    suspend fun deleteLinkedApps(subId: Long)

    @Query("SELECT * FROM subscriptions")
    fun getAllSubscriptions(): Flow<List<SubscriptionEntity>>

    @Query("SELECT * FROM subscriptions WHERE id = :id")
    fun getSubscriptionById(id: Long): Flow<SubscriptionEntity?>

    @Query("""
        UPDATE subscriptions
        SET nextPaymentDate = :newNextPaymentDate,
            freeTrialEndDate = :newFreeTrialEndDate
        WHERE id = :id
          AND nextPaymentDate = :expectedNextPaymentDate
          AND ((freeTrialEndDate IS NULL AND :expectedFreeTrialEndDate IS NULL) OR freeTrialEndDate = :expectedFreeTrialEndDate)
          AND cycle = :expectedCycle
    """)
    suspend fun updateSubscriptionDatesIfUnchanged(
        id: Long,
        expectedNextPaymentDate: LocalDate,
        expectedFreeTrialEndDate: LocalDate?,
        expectedCycle: PaymentCycle,
        newNextPaymentDate: LocalDate,
        newFreeTrialEndDate: LocalDate?
    ): Int

    @Query("DELETE FROM subscriptions WHERE id = :id")
    suspend fun deleteSubscriptionById(id: Long)

    @Query("DELETE FROM subscriptions")
    suspend fun deleteAllSubscriptions()

    @Query("DELETE FROM linked_apps")
    suspend fun deleteAllLinkedApps()

    @Query("SELECT * FROM linked_apps WHERE subscriptionId = :subId")
    fun getLinkedApps(subId: Long): Flow<List<AppEntity>>
}
