package com.worthour.ui.home

import android.app.Application
import android.content.Context
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.worthour.data.AppDatabase
import com.worthour.data.Currency
import com.worthour.data.ExchangeRateRepository
import com.worthour.data.GetSubscriptionValueUseCase
import com.worthour.data.SubscriptionCalculator
import com.worthour.data.SubscriptionEntity
import com.worthour.data.SubscriptionRepository
import com.worthour.data.SubscriptionValueItem
import com.worthour.data.UsageRepository
import com.worthour.usage.UsageStatsReader
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Locale
import kotlin.math.round

object HomePrefs {
    private const val PREFS_NAME = "worthour_home_prefs"
    private const val KEY_DISPLAY_CURRENCY = "spending_display_currency"

    fun getDisplayCurrency(context: Context): Currency {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val name = prefs.getString(KEY_DISPLAY_CURRENCY, Currency.KRW.name)
        return try { Currency.valueOf(name!!) } catch (_: Exception) { Currency.KRW }
    }

    fun setDisplayCurrency(context: Context, currency: Currency) {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        prefs.edit().putString(KEY_DISPLAY_CURRENCY, currency.name).apply()
    }
}

data class TopAppUsage(
    val packageName: String,
    val usageTimeMillis: Long
)

data class HomeSubscriptionItem(
    val entity: SubscriptionEntity,
    val valueScore: ValueScore = ValueScore.MEASURING
)

data class UpcomingPaymentItem(
    val subscription: SubscriptionEntity,
    val dDayDays: Long
) {
    val dDayText: String
        get() = when {
            dDayDays == 0L -> "D-Day"
            dDayDays > 0 -> "D-$dDayDays"
            else -> "Date passed"
        }
}

data class HomeUiState(
    val totalMonthlySpending: Int = 0,
    val totalMonthlySpendingText: String = "₩0",
    val selectedDisplayCurrency: Currency = Currency.KRW,
    val isCurrencyToggleEnabled: Boolean = false,
    val activeSubscriptionsCount: Int = 0,
    val upcomingPayment: UpcomingPaymentItem? = null,
    val subscriptions: List<HomeSubscriptionItem> = emptyList(),
    val permissionWarning: Boolean = false,
    val topApps: List<TopAppUsage> = emptyList(),
    val exchangeRateInfoText: String? = null,
    val isLoading: Boolean = false
)

private data class HomeDataTuple(
    val subValueItems: List<SubscriptionValueItem>,
    val permWarning: Boolean,
    val apps: List<TopAppUsage>,
    val today: LocalDate
)

class HomeViewModel(application: Application) : AndroidViewModel(application) {

    private val usageRepository: UsageRepository
    private val subscriptionRepository: SubscriptionRepository
    private val getSubscriptionValueUseCase: GetSubscriptionValueUseCase

    private val _displayCurrency = MutableStateFlow(HomePrefs.getDisplayCurrency(application))
    val displayCurrency: StateFlow<Currency> = _displayCurrency.asStateFlow()

    private val _topApps = MutableStateFlow<List<TopAppUsage>>(emptyList())
    val topApps: StateFlow<List<TopAppUsage>> = _topApps.asStateFlow()

    private val _permissionWarning = MutableStateFlow(false)
    val permissionWarning: StateFlow<Boolean> = _permissionWarning.asStateFlow()

    private val _currentDate = MutableStateFlow(LocalDate.now())

    init {
        val database = AppDatabase.getDatabase(application)
        val usageStatsReader = UsageStatsReader(application)
        val exchangeRateRepo = ExchangeRateRepository(application)
        usageRepository = UsageRepository(database.usageRecordDao(), usageStatsReader)
        subscriptionRepository = SubscriptionRepository(database.subscriptionDao())
        getSubscriptionValueUseCase = GetSubscriptionValueUseCase(subscriptionRepository, usageRepository, exchangeRateRepo)

        loadTodayTopApps()
        checkAndFetchExchangeRateToday()

        viewModelScope.launch(Dispatchers.IO) {
            com.worthour.data.SubscriptionRolloverManager.processAllSubscriptionsRollover(getApplication())
        }

        // Periodic check for date change (midnight passing while app is open)
        viewModelScope.launch(Dispatchers.IO) {
            while (true) {
                val now = LocalDate.now()
                if (now != _currentDate.value) {
                    _currentDate.value = now
                    com.worthour.data.SubscriptionRolloverManager.processAllSubscriptionsRollover(getApplication())
                    checkAndFetchExchangeRateToday()
                }
                delay(60_000L)
            }
        }
    }

    fun refreshToday() {
        val now = LocalDate.now()
        if (now != _currentDate.value) {
            _currentDate.value = now
            viewModelScope.launch(Dispatchers.IO) {
                com.worthour.data.SubscriptionRolloverManager.processAllSubscriptionsRollover(getApplication())
            }
        }
        checkAndFetchExchangeRateToday()
    }

    private fun checkAndFetchExchangeRateToday() {
        viewModelScope.launch(Dispatchers.IO) {
            val exchangeRateRepo = ExchangeRateRepository(getApplication<Application>())
            val savedDateStr = exchangeRateRepo.getSavedDate()
            val todayStr = LocalDate.now().toString()
            if (savedDateStr != todayStr || exchangeRateRepo.getSavedUsdToKrwRate() == null) {
                exchangeRateRepo.fetchUsdToKrwRate()
            }
        }
    }

    fun onToggleDisplayCurrency(currency: Currency) {
        val rate = ExchangeRateRepository(getApplication<Application>()).getSavedUsdToKrwRate()
        if (rate == null) return
        _displayCurrency.value = currency
        HomePrefs.setDisplayCurrency(getApplication(), currency)
    }

    fun refreshExchangeRate() {
        viewModelScope.launch(Dispatchers.IO) {
            ExchangeRateRepository(getApplication<Application>()).fetchUsdToKrwRate()
        }
    }

    val uiState: StateFlow<HomeUiState> = combine(
        combine(
            getSubscriptionValueUseCase.getAllSubscriptionValuesFlow(_currentDate),
            _permissionWarning,
            _topApps,
            _currentDate
        ) { subValueItems, permWarning, apps, today ->
            HomeDataTuple(subValueItems, permWarning, apps, today)
        },
        _displayCurrency,
        ExchangeRateRepository(getApplication<Application>()).getSavedExchangeRateInfoFlow()
    ) { dataTuple, selectedCurrency, rateInfo ->
        val (subValueItems, permWarning, apps, today) = dataTuple
        val subs = subValueItems.map { it.subscription }
        val rate = rateInfo?.rate

        val isToggleEnabled = (rate != null)
        val activeCurrency = if (isToggleEnabled) selectedCurrency else Currency.KRW

        val spendingText = SubscriptionCalculator.calculateMonthlyTotalText(
            subscriptions = subs,
            today = today,
            usdToKrwRate = rate,
            targetCurrency = activeCurrency
        )

        val rateInfoText = if (rateInfo != null) {
            val rateFormatted = String.format(Locale.US, "₩%,d", round(rateInfo.rate).toInt())
            val dateFormatted = try {
                LocalDate.parse(rateInfo.date).format(DateTimeFormatter.ofPattern("MMM d", Locale.US))
            } catch (_: Exception) {
                rateInfo.date
            }
            "1 USD = $rateFormatted · $dateFormatted"
        } else null

        val activeCount = subs.size

        // Upcoming Payment (today or future) via SubscriptionCalculator
        val upcoming = SubscriptionCalculator.findUpcomingPayment(subs, today)

        // Subscription items sorted by nextPaymentDate
        val sortedHomeItems = subValueItems
            .sortedBy { it.subscription.nextPaymentDate }
            .map { item ->
                HomeSubscriptionItem(
                    entity = item.subscription,
                    valueScore = item.valueScore
                )
            }

        HomeUiState(
            totalMonthlySpending = SubscriptionCalculator.calculateMonthlyTotal(subs, today, rate),
            totalMonthlySpendingText = spendingText,
            selectedDisplayCurrency = activeCurrency,
            isCurrencyToggleEnabled = isToggleEnabled,
            activeSubscriptionsCount = activeCount,
            upcomingPayment = upcoming,
            subscriptions = sortedHomeItems,
            permissionWarning = permWarning,
            topApps = apps,
            exchangeRateInfoText = rateInfoText
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = HomeUiState(isLoading = true)
    )

    fun loadTodayTopApps() {
        viewModelScope.launch(Dispatchers.IO) {
            val usageMap = usageRepository.getUsageForDate(LocalDate.now())
            if (usageMap.isEmpty()) {
                _permissionWarning.value = true
                _topApps.value = emptyList()
            } else {
                _permissionWarning.value = false
                val sorted = usageMap.map { TopAppUsage(it.key, it.value) }
                    .sortedByDescending { it.usageTimeMillis }
                    .take(5)
                _topApps.value = sorted
            }
        }
    }
}
