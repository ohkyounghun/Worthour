package com.worthour.ui.qr

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.worthour.data.AppDatabase
import com.worthour.data.ShareableSubscription
import com.worthour.data.SubscriptionJsonConverter
import com.worthour.data.SubscriptionRepository
import com.worthour.data.SubscriptionRolloverHelper
import com.worthour.notification.PaymentNotificationScheduler
import com.worthour.widget.WorthourWidgetReceiver
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.time.LocalDate

enum class ImportDuplicateStatus {
    NONE,
    SAME_NAME_DIFFERENT,
    EXACT_DUPLICATE
}

data class QrImportItem(
    val index: Int,
    val shareable: ShareableSubscription,
    val duplicateStatus: ImportDuplicateStatus = ImportDuplicateStatus.NONE,
    val isSelected: Boolean = true
)

data class QrImportUiState(
    val items: List<QrImportItem> = emptyList(),
    val isSaving: Boolean = false,
    val isSavedSuccess: Boolean = false,
    val savedCount: Int = 0,
    val errorMessage: String? = null
)

class QrImportPreviewViewModel(application: Application) : AndroidViewModel(application) {

    private val subscriptionRepository: SubscriptionRepository

    init {
        val database = AppDatabase.getDatabase(application)
        subscriptionRepository = SubscriptionRepository(database.subscriptionDao())
    }

    private val _uiState = MutableStateFlow(QrImportUiState())
    val uiState: StateFlow<QrImportUiState> = _uiState.asStateFlow()

    fun loadAndPrepareImport(scannedJsonString: String) {
        viewModelScope.launch(Dispatchers.IO) {
            try {
                val scannedList = SubscriptionJsonConverter.listFromJson(scannedJsonString)
                if (scannedList.isEmpty()) {
                    _uiState.update { it.copy(errorMessage = "No valid subscriptions found in QR code.") }
                    return@launch
                }

                // Check validation rules (name blank or price out of range)
                val invalidSub = scannedList.firstOrNull { sub ->
                    sub.name.isBlank() || sub.price < 1 || sub.price > 100_000_000
                }
                if (invalidSub != null) {
                    _uiState.update { it.copy(errorMessage = "Subscription details in QR code exceed valid limits.") }
                    return@launch
                }

                val existingLocalSubs = subscriptionRepository.getAllSubscriptions().first()
                val today = LocalDate.now()

                val importItems = scannedList.mapIndexed { index, shareable ->
                    val matchingLocal = existingLocalSubs.firstOrNull {
                        it.name.trim().equals(shareable.name.trim(), ignoreCase = true)
                    }

                    val shareableEntity = shareable.toSubscriptionEntity(id = 0L)
                    val rolledShareable = SubscriptionRolloverHelper.rolloverIfNeeded(shareableEntity, today) ?: shareableEntity

                    val duplicateStatus = if (matchingLocal == null) {
                        ImportDuplicateStatus.NONE
                    } else {
                        val rolledLocal = SubscriptionRolloverHelper.rolloverIfNeeded(matchingLocal, today) ?: matchingLocal
                        if (rolledLocal.price == rolledShareable.price &&
                            rolledLocal.cycle == rolledShareable.cycle &&
                            rolledLocal.nextPaymentDate == rolledShareable.nextPaymentDate &&
                            rolledLocal.freeTrialEndDate == rolledShareable.freeTrialEndDate
                        ) {
                            ImportDuplicateStatus.EXACT_DUPLICATE
                        } else {
                            ImportDuplicateStatus.SAME_NAME_DIFFERENT
                        }
                    }

                    val defaultSelected = (duplicateStatus == ImportDuplicateStatus.NONE)

                    QrImportItem(
                        index = index,
                        shareable = shareable,
                        duplicateStatus = duplicateStatus,
                        isSelected = defaultSelected
                    )
                }

                _uiState.update { it.copy(items = importItems) }
            } catch (e: Exception) {
                _uiState.update { it.copy(errorMessage = "Failed to parse QR code data.") }
            }
        }
    }

    fun toggleItemSelection(index: Int) {
        _uiState.update { state ->
            val updated = state.items.map { item ->
                if (item.index == index && item.duplicateStatus != ImportDuplicateStatus.EXACT_DUPLICATE) {
                    item.copy(isSelected = !item.isSelected)
                } else item
            }
            state.copy(items = updated)
        }
    }

    fun selectAll(select: Boolean) {
        _uiState.update { state ->
            val updated = state.items.map { item ->
                if (item.duplicateStatus == ImportDuplicateStatus.EXACT_DUPLICATE) {
                    item.copy(isSelected = false)
                } else {
                    item.copy(isSelected = select)
                }
            }
            state.copy(items = updated)
        }
    }

    fun importSelectedSubscriptions() {
        if (_uiState.value.isSaving) return

        val selectedItems = _uiState.value.items.filter { it.isSelected }
        if (selectedItems.isEmpty()) return

        // Set isSaving = true synchronously BEFORE launching coroutine to block rapid double-clicks
        _uiState.update { it.copy(isSaving = true) }

        viewModelScope.launch(Dispatchers.IO) {
            val database = AppDatabase.getDatabase(getApplication())
            val today = LocalDate.now()
            val selectedShareables = selectedItems.map { it.shareable }

            try {
                // Execute duplicate check & saving in a single Room transaction
                val newlySavedEntities = subscriptionRepository.importShareableSubscriptionsTransaction(
                    database = database,
                    shareables = selectedShareables,
                    today = today
                )

                if (PaymentNotificationScheduler.hasNotificationPermission(getApplication())) {
                    newlySavedEntities.forEach { subEntity ->
                        PaymentNotificationScheduler.scheduleNotification(getApplication(), subEntity)
                    }
                }

                if (newlySavedEntities.isNotEmpty()) {
                    WorthourWidgetReceiver.updateWidgets(getApplication())
                }

                _uiState.update {
                    it.copy(
                        isSaving = false,
                        isSavedSuccess = true,
                        savedCount = newlySavedEntities.size
                    )
                }
            } catch (e: Exception) {
                _uiState.update {
                    it.copy(
                        isSaving = false,
                        errorMessage = "Failed to import subscriptions. Please try again."
                    )
                }
            }
        }
    }

    fun dismissErrorMessage() {
        _uiState.update { it.copy(errorMessage = null) }
    }
}
