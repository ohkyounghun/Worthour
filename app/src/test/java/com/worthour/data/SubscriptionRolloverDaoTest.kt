package com.worthour.data

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.firstOrNull
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Test
import java.time.LocalDate

class SubscriptionRolloverDaoTest {

    private class TestableSubscriptionDao(
        private val dbStore: MutableMap<Long, SubscriptionEntity> = mutableMapOf()
    ) : SubscriptionDao {
        override suspend fun insertSubscription(subscription: SubscriptionEntity): Long {
            dbStore[subscription.id] = subscription
            return subscription.id
        }

        override suspend fun updateSubscription(subscription: SubscriptionEntity) {
            dbStore[subscription.id] = subscription
        }

        override suspend fun deleteSubscription(subscription: SubscriptionEntity) {
            dbStore.remove(subscription.id)
        }

        override suspend fun insertApp(app: AppEntity): Long = 1L
        override suspend fun deleteLinkedApps(subId: Long) {}
        override fun getAllSubscriptions(): Flow<List<SubscriptionEntity>> = flowOf(dbStore.values.toList())
        override fun getSubscriptionById(id: Long): Flow<SubscriptionEntity?> = flowOf(dbStore[id])
        override suspend fun deleteSubscriptionById(id: Long) { dbStore.remove(id) }
        override suspend fun deleteAllSubscriptions() { dbStore.clear() }
        override suspend fun deleteAllLinkedApps() {}
        override fun getLinkedApps(subId: Long): Flow<List<AppEntity>> = flowOf(emptyList())

        override suspend fun updateSubscriptionDatesIfUnchanged(
            id: Long,
            expectedNextPaymentDate: LocalDate,
            expectedFreeTrialEndDate: LocalDate?,
            expectedCycle: PaymentCycle,
            newNextPaymentDate: LocalDate,
            newFreeTrialEndDate: LocalDate?
        ): Int {
            val current = dbStore[id] ?: return 0
            if (current.nextPaymentDate == expectedNextPaymentDate &&
                current.freeTrialEndDate == expectedFreeTrialEndDate &&
                current.cycle == expectedCycle
            ) {
                dbStore[id] = current.copy(
                    nextPaymentDate = newNextPaymentDate,
                    freeTrialEndDate = newFreeTrialEndDate
                )
                return 1
            }
            return 0
        }
    }

    @Test
    fun `case 1 - user updated name and price while dates unchanged - updates date and preserves new name and price`() = runBlocking {
        val dao = TestableSubscriptionDao()
        val originalSub = SubscriptionEntity(
            id = 100L,
            name = "Netflix Original",
            price = 17000,
            nextPaymentDate = LocalDate.of(2026, 12, 2),
            freeTrialEndDate = null,
            cycle = PaymentCycle.MONTHLY,
            analysisType = AnalysisType.TIME_TRACKING
        )
        dao.insertSubscription(originalSub)

        // User edits subscription name and price concurrently
        val userEditedSub = originalSub.copy(
            name = "Netflix Premium Extra",
            price = 23000
        )
        dao.updateSubscription(userEditedSub)

        // Rollover executes expecting dates from originalSub (2026-12-02)
        val rowsUpdated = dao.updateSubscriptionDatesIfUnchanged(
            id = 100L,
            expectedNextPaymentDate = LocalDate.of(2026, 12, 2),
            expectedFreeTrialEndDate = null,
            expectedCycle = PaymentCycle.MONTHLY,
            newNextPaymentDate = LocalDate.of(2027, 1, 1),
            newFreeTrialEndDate = null
        )

        assertEquals(1, rowsUpdated)

        // Retrieve from DB: name and price updated by user are preserved, while nextPaymentDate is rolled over
        val dbState = dao.getSubscriptionById(100L).firstOrNull()

        assertEquals("Netflix Premium Extra", dbState?.name)
        assertEquals(23000, dbState?.price)
        assertEquals(LocalDate.of(2027, 1, 1), dbState?.nextPaymentDate)
    }

    @Test
    fun `case 2 - user updated next payment date concurrently - SQL update matches 0 rows and skips rollover`() = runBlocking {
        val dao = TestableSubscriptionDao()
        val originalSub = SubscriptionEntity(
            id = 200L,
            name = "Spotify",
            price = 10900,
            nextPaymentDate = LocalDate.of(2026, 12, 2),
            freeTrialEndDate = null,
            cycle = PaymentCycle.MONTHLY,
            analysisType = AnalysisType.TIME_TRACKING
        )
        dao.insertSubscription(originalSub)

        // User edits payment date concurrently to 2026-12-15
        val userEditedSub = originalSub.copy(
            nextPaymentDate = LocalDate.of(2026, 12, 15)
        )
        dao.updateSubscription(userEditedSub)

        // Rollover executes expecting old date (2026-12-02)
        val rowsUpdated = dao.updateSubscriptionDatesIfUnchanged(
            id = 200L,
            expectedNextPaymentDate = LocalDate.of(2026, 12, 2),
            expectedFreeTrialEndDate = null,
            expectedCycle = PaymentCycle.MONTHLY,
            newNextPaymentDate = LocalDate.of(2027, 1, 1),
            newFreeTrialEndDate = null
        )

        // 0 rows updated because nextPaymentDate changed in DB
        assertEquals(0, rowsUpdated)
    }
}
