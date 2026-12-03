package com.worthour.data

import android.content.Context
import android.content.SharedPreferences
import androidx.core.content.edit
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import java.time.LocalDate

data class ExchangeRateInfo(
    val rate: Double,
    val date: String
)

class ExchangeRateRepository(
    private val sharedPreferences: SharedPreferences,
    private val frankfurterService: FrankfurterService = RetrofitClient.frankfurterService,
    private val context: Context? = null
) {
    constructor(
        context: Context,
        frankfurterService: FrankfurterService = RetrofitClient.frankfurterService
    ) : this(
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE),
        frankfurterService,
        context.applicationContext
    )

    suspend fun fetchUsdToKrwRate(force: Boolean = false): Boolean {
        if (!force && hasFetchedRateToday()) {
            return true
        }

        return try {
            val response = frankfurterService.getUsdToKrwRate()
            saveExchangeRate(response.rate, response.date)
            true
        } catch (e: Exception) {
            if (e is CancellationException) throw e
            false
        }
    }

    fun hasFetchedRateToday(): Boolean {
        val lastFetchedLocalDate = sharedPreferences.getString(KEY_LAST_FETCHED_LOCAL_DATE, null)
        val todayLocalDate = LocalDate.now().toString()
        return lastFetchedLocalDate == todayLocalDate && getSavedUsdToKrwRate() != null
    }

    fun getSavedUsdToKrwRate(): Double? {
        val rateStr = sharedPreferences.getString(KEY_RATE, null) ?: return null
        return rateStr.toDoubleOrNull()
    }

    fun getSavedUsdToKrwRateFlow(): Flow<Double?> = callbackFlow {
        val listener = SharedPreferences.OnSharedPreferenceChangeListener { _, key ->
            if (key == KEY_RATE || key == null) {
                trySend(getSavedUsdToKrwRate())
            }
        }
        sharedPreferences.registerOnSharedPreferenceChangeListener(listener)
        trySend(getSavedUsdToKrwRate())

        awaitClose {
            sharedPreferences.unregisterOnSharedPreferenceChangeListener(listener)
        }
    }

    fun getSavedDate(): String? {
        return sharedPreferences.getString(KEY_DATE, null)
    }

    fun getSavedExchangeRateInfo(): ExchangeRateInfo? {
        val rate = getSavedUsdToKrwRate() ?: return null
        val date = getSavedDate() ?: return null
        return ExchangeRateInfo(rate, date)
    }

    fun getSavedExchangeRateInfoFlow(): Flow<ExchangeRateInfo?> = callbackFlow {
        val listener = SharedPreferences.OnSharedPreferenceChangeListener { _, key ->
            if (key == KEY_RATE || key == KEY_DATE || key == null) {
                trySend(getSavedExchangeRateInfo())
            }
        }
        sharedPreferences.registerOnSharedPreferenceChangeListener(listener)
        trySend(getSavedExchangeRateInfo())

        awaitClose {
            sharedPreferences.unregisterOnSharedPreferenceChangeListener(listener)
        }
    }

    fun saveExchangeRate(rate: Double, date: String) {
        val todayLocalDate = LocalDate.now().toString()
        sharedPreferences.edit {
            putString(KEY_RATE, rate.toString())
            putString(KEY_DATE, date)
            putString(KEY_LAST_FETCHED_LOCAL_DATE, todayLocalDate)
        }
        context?.let {
            com.worthour.widget.WorthourWidgetReceiver.updateWidgets(it)
        }
    }

    companion object {
        const val PREFS_NAME = "worthour_exchange_rate_prefs"
        const val KEY_RATE = "usd_to_krw_rate"
        const val KEY_DATE = "usd_to_krw_date"
        const val KEY_LAST_FETCHED_LOCAL_DATE = "usd_to_krw_last_fetched_local_date"
    }
}
