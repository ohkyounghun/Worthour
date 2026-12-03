package com.worthour.ui.qr

import android.app.Application
import android.graphics.Bitmap
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.worthour.data.AppDatabase
import com.worthour.data.ShareableSubscription
import com.worthour.data.SubscriptionJsonConverter
import com.worthour.data.SubscriptionRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class ShareableSubscriptionSelection(
    val subscriptionId: Long,
    val shareable: ShareableSubscription,
    val isSelected: Boolean = true
)

data class QrSharingUiState(
    val selections: List<ShareableSubscriptionSelection> = emptyList(),
    val isShowQrMode: Boolean = false,
    val isSelectionRequiredMode: Boolean = false,
    val generatedQrBitmap: Bitmap? = null,
    val qrPayloadString: String = "",
    val qrByteSize: Int = 0,
    val isSizeExceeded: Boolean = false,
    val isLoading: Boolean = false,
    val errorMessage: String? = null
)

class QrSharingViewModel(application: Application) : AndroidViewModel(application) {

    private val subscriptionRepository: SubscriptionRepository
    private val _uiState = MutableStateFlow(QrSharingUiState())
    val uiState: StateFlow<QrSharingUiState> = _uiState.asStateFlow()

    init {
        val database = AppDatabase.getDatabase(application)
        subscriptionRepository = SubscriptionRepository(database.subscriptionDao())
        loadSubscriptions()
    }

    fun loadSubscriptions() {
        viewModelScope.launch(Dispatchers.IO) {
            _uiState.update { it.copy(isLoading = true) }
            val subs = subscriptionRepository.getAllSubscriptions().first()
            val selectionList = subs.map { sub ->
                val linkedApps = subscriptionRepository.getLinkedApps(sub.id).first()
                val pkgNames = linkedApps.map { it.packageName }
                ShareableSubscriptionSelection(
                    subscriptionId = sub.id,
                    shareable = ShareableSubscription.fromEntity(sub, pkgNames),
                    isSelected = true
                )
            }
            updateSelectionAndByteSize(selectionList)
            _uiState.update { it.copy(isLoading = false) }
        }
    }

    fun onRequestShowQrCode() {
        val state = _uiState.value
        if (state.selections.isEmpty()) {
            _uiState.update { it.copy(errorMessage = "No subscriptions added yet. Please add a subscription first.") }
            return
        }

        val selectedShareables = state.selections.filter { it.isSelected }.map { it.shareable }
        if (selectedShareables.isEmpty()) {
            _uiState.update { it.copy(isSelectionRequiredMode = true) }
            return
        }

        val jsonString = SubscriptionJsonConverter.toJson(selectedShareables)
        val payload = "$PAYLOAD_PREFIX$jsonString"
        val byteSize = QrCodeGenerator.getUtf8ByteSize(payload)

        if (byteSize > MAX_QR_BYTES) {
            _uiState.update {
                it.copy(
                    isShowQrMode = false,
                    isSelectionRequiredMode = true,
                    generatedQrBitmap = null,
                    qrPayloadString = payload,
                    qrByteSize = byteSize,
                    isSizeExceeded = true
                )
            }
            return
        }

        val bitmap = QrCodeGenerator.generateQrBitmap(payload)
        if (bitmap != null) {
            _uiState.update {
                it.copy(
                    isShowQrMode = true,
                    isSelectionRequiredMode = false,
                    generatedQrBitmap = bitmap,
                    qrPayloadString = payload,
                    qrByteSize = byteSize,
                    isSizeExceeded = false
                )
            }
        } else {
            _uiState.update {
                it.copy(
                    isShowQrMode = false,
                    isSelectionRequiredMode = true,
                    generatedQrBitmap = null,
                    qrPayloadString = payload,
                    qrByteSize = byteSize,
                    isSizeExceeded = false,
                    errorMessage = "Failed to generate QR code bitmap. Please try selecting fewer subscriptions."
                )
            }
        }
    }

    fun onQrCodeScanned(scannedText: String, onValidScannedJson: (String) -> Unit) {
        if (!scannedText.startsWith(PAYLOAD_PREFIX)) {
            _uiState.update { it.copy(errorMessage = "Invalid QR code. Please scan a valid Worthour QR code.") }
            return
        }

        val rawJson = scannedText.removePrefix(PAYLOAD_PREFIX)
        try {
            val list = SubscriptionJsonConverter.listFromJson(rawJson)
            if (list.isEmpty()) {
                _uiState.update { it.copy(errorMessage = "No subscriptions found in this QR code.") }
                return
            }
            onValidScannedJson(rawJson)
        } catch (e: Exception) {
            _uiState.update { it.copy(errorMessage = "Failed to parse subscription data. The QR code may be damaged or invalid.") }
        }
    }

    fun onCameraPermissionDenied() {
        _uiState.update { it.copy(errorMessage = "Camera permission is required to scan QR codes. Please enable Camera permission in Settings.") }
    }

    fun toggleSelection(subscriptionId: Long) {
        val updatedList = _uiState.value.selections.map { selection ->
            if (selection.subscriptionId == subscriptionId) {
                selection.copy(isSelected = !selection.isSelected)
            } else selection
        }
        updateSelectionAndByteSize(updatedList)
    }

    fun selectAll(select: Boolean) {
        val updatedList = _uiState.value.selections.map { it.copy(isSelected = select) }
        updateSelectionAndByteSize(updatedList)
    }

    private fun updateSelectionAndByteSize(updatedList: List<ShareableSubscriptionSelection>) {
        val selectedShareables = updatedList.filter { it.isSelected }.map { it.shareable }
        val jsonString = if (selectedShareables.isEmpty()) "" else SubscriptionJsonConverter.toJson(selectedShareables)
        val payload = if (jsonString.isBlank()) "" else "$PAYLOAD_PREFIX$jsonString"
        val byteSize = if (payload.isBlank()) 0 else QrCodeGenerator.getUtf8ByteSize(payload)
        val isExceeded = byteSize > MAX_QR_BYTES

        _uiState.update {
            it.copy(
                selections = updatedList,
                qrByteSize = byteSize,
                isSizeExceeded = isExceeded
            )
        }
    }

    fun hideQrDisplay() {
        _uiState.update {
            it.copy(
                isShowQrMode = false
            )
        }
    }

    fun dismissErrorMessage() {
        _uiState.update { it.copy(errorMessage = null) }
    }

    companion object {
        const val PAYLOAD_PREFIX = "worthour:v1:"
        const val MAX_QR_BYTES = 2000
    }
}
