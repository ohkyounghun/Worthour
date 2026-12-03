package com.worthour.ui.qr

import android.content.pm.PackageManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.QrCode
import androidx.compose.material.icons.filled.QrCodeScanner
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.journeyapps.barcodescanner.ScanContract
import com.journeyapps.barcodescanner.ScanOptions
import com.worthour.R
import com.worthour.ui.theme.WorthourPrimary
import com.worthour.ui.theme.WorthourSurface
import com.worthour.ui.theme.WorthourTheme
import java.util.Locale

@Composable
fun QrSharingScreen(
    onNavigateBack: () -> Unit,
    onNavigateToImportPreview: (String) -> Unit = {},
    modifier: Modifier = Modifier,
    viewModel: QrSharingViewModel = viewModel()
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val scannerPromptText = stringResource(id = R.string.qr_scanner_prompt)

    val scanLauncher = rememberLauncherForActivityResult(ScanContract()) { result ->
        if (result.contents != null) {
            viewModel.onQrCodeScanned(result.contents, onNavigateToImportPreview)
        }
    }

    val cameraPermissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { isGranted ->
        if (isGranted) {
            val options = ScanOptions().apply {
                setPrompt(scannerPromptText)
                setBeepEnabled(false)
                setOrientationLocked(true)
                setCaptureActivity(PortraitCaptureActivity::class.java)
                setDesiredBarcodeFormats(ScanOptions.QR_CODE)
            }
            scanLauncher.launch(options)
        } else {
            viewModel.onCameraPermissionDenied()
        }
    }

    val onStartScan = {
        val permission = android.Manifest.permission.CAMERA
        if (ContextCompat.checkSelfPermission(context, permission) == PackageManager.PERMISSION_GRANTED) {
            val options = ScanOptions().apply {
                setPrompt(scannerPromptText)
                setBeepEnabled(false)
                setOrientationLocked(true)
                setCaptureActivity(PortraitCaptureActivity::class.java)
                setDesiredBarcodeFormats(ScanOptions.QR_CODE)
            }
            scanLauncher.launch(options)
        } else {
            cameraPermissionLauncher.launch(permission)
        }
    }

    QrSharingScreenContent(
        uiState = uiState,
        onNavigateBack = onNavigateBack,
        onRequestShowQrCode = { viewModel.onRequestShowQrCode() },
        onStartScan = onStartScan,
        onToggleSelection = { id -> viewModel.toggleSelection(id) },
        onSelectAll = { select -> viewModel.selectAll(select) },
        onHideQrDisplay = { viewModel.hideQrDisplay() },
        onDismissError = { viewModel.dismissErrorMessage() },
        modifier = modifier
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun QrSharingScreenContent(
    uiState: QrSharingUiState,
    onNavigateBack: () -> Unit,
    onRequestShowQrCode: () -> Unit,
    onStartScan: () -> Unit = {},
    onToggleSelection: (Long) -> Unit,
    onSelectAll: (Boolean) -> Unit,
    onHideQrDisplay: () -> Unit,
    onDismissError: () -> Unit,
    modifier: Modifier = Modifier
) {
    // 1. Error Dialog
    if (uiState.errorMessage != null) {
        AlertDialog(
            onDismissRequest = onDismissError,
            title = { Text(stringResource(id = R.string.dialog_validation_error_title)) },
            text = { Text(uiState.errorMessage) },
            confirmButton = {
                TextButton(onClick = onDismissError) {
                    Text(stringResource(id = R.string.btn_ok), fontWeight = FontWeight.Bold)
                }
            }
        )
    }

    // 2. QR Code Display Dialog (Modal overlay displaying large QR with white margin)
    if (uiState.isShowQrMode && uiState.generatedQrBitmap != null) {
        AlertDialog(
            onDismissRequest = onHideQrDisplay,
            title = {
                Text(
                    text = stringResource(id = R.string.qr_display_title),
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.fillMaxWidth()
                )
            },
            text = {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = stringResource(id = R.string.qr_display_subtitle),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center
                    )

                    Spacer(modifier = Modifier.height(16.dp))

                    // QR Image container with clean white background and quiet zone padding
                    Box(
                        modifier = Modifier
                            .size(260.dp)
                            .clip(RoundedCornerShape(16.dp))
                            .background(Color.White)
                            .padding(20.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Image(
                            bitmap = uiState.generatedQrBitmap.asImageBitmap(),
                            contentDescription = "Subscription QR Code",
                            modifier = Modifier.fillMaxSize()
                        )
                    }

                    Spacer(modifier = Modifier.height(12.dp))

                    Text(
                        text = stringResource(
                            id = R.string.qr_bytes_info,
                            uiState.qrByteSize,
                            QrSharingViewModel.MAX_QR_BYTES
                        ),
                        style = MaterialTheme.typography.labelMedium,
                        color = WorthourPrimary,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = onHideQrDisplay,
                    colors = ButtonDefaults.buttonColors(containerColor = WorthourPrimary),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Text(stringResource(id = R.string.btn_close), fontWeight = FontWeight.Bold)
                }
            }
        )
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = stringResource(id = R.string.qr_sharing_title),
                        fontWeight = FontWeight.Bold
                    )
                },
                navigationIcon = {
                    IconButton(onClick = onNavigateBack) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "Back"
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.background
                )
            )
        },
        containerColor = MaterialTheme.colorScheme.background,
        modifier = modifier
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // 1. Show My QR Code Action Card (Clickable)
            item {
                QrActionCard(
                    title = stringResource(id = R.string.qr_show_title),
                    subtitle = stringResource(id = R.string.qr_show_subtitle),
                    icon = Icons.Default.QrCode,
                    noticeText = null,
                    badgeText = null,
                    enabled = true,
                    onClick = onRequestShowQrCode
                )
            }

            // 2. Subscription Selection Section (When byte size exceeds 2000 or user wants to customize)
            if (uiState.isSelectionRequiredMode || uiState.selections.isNotEmpty()) {
                item {
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(20.dp),
                        colors = CardDefaults.cardColors(containerColor = WorthourSurface)
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(18.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            // Title and byte count placed directly below title (left-aligned)
                            Column(
                                modifier = Modifier.fillMaxWidth(),
                                verticalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Text(
                                    text = stringResource(id = R.string.qr_select_title),
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = stringResource(
                                        id = R.string.qr_bytes_info,
                                        uiState.qrByteSize,
                                        QrSharingViewModel.MAX_QR_BYTES
                                    ),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (uiState.isSizeExceeded) MaterialTheme.colorScheme.error else WorthourPrimary,
                                    fontWeight = FontWeight.Bold
                                )
                            }

                            // Warning Banner if size exceeds 2000 bytes
                            if (uiState.isSizeExceeded) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(12.dp))
                                        .background(MaterialTheme.colorScheme.errorContainer)
                                        .padding(12.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Warning,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.error,
                                        modifier = Modifier.size(20.dp)
                                    )
                                    Text(
                                        text = stringResource(id = R.string.qr_size_exceeded_warning),
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onErrorContainer
                                    )
                                }
                            } else if (!uiState.selections.any { it.isSelected }) {
                                Text(
                                    text = stringResource(id = R.string.qr_no_selection_warning),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    fontSize = 12.sp
                                )
                            }

                            // Select All / Deselect All Buttons
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                TextButton(
                                    onClick = { onSelectAll(true) },
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Text(stringResource(id = R.string.qr_btn_select_all))
                                }
                                TextButton(
                                    onClick = { onSelectAll(false) },
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Text(stringResource(id = R.string.qr_btn_deselect_all))
                                }
                            }

                            // Checkbox list of subscriptions
                            uiState.selections.forEach { selection ->
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(vertical = 2.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                                        modifier = Modifier.weight(1f)
                                    ) {
                                        Checkbox(
                                            checked = selection.isSelected,
                                            onCheckedChange = { onToggleSelection(selection.subscriptionId) },
                                            colors = CheckboxDefaults.colors(checkedColor = WorthourPrimary)
                                        )
                                        Column {
                                            Text(
                                                text = selection.shareable.name,
                                                style = MaterialTheme.typography.bodyMedium,
                                                fontWeight = FontWeight.Bold
                                            )
                                            Text(
                                                text = com.worthour.data.CurrencyConverter.formatPrice(selection.shareable.price, selection.shareable.currency),
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                    }
                                }
                            }

                            val isGenerateEnabled = !uiState.isSizeExceeded && uiState.selections.any { it.isSelected }

                            Button(
                                onClick = onRequestShowQrCode,
                                enabled = isGenerateEnabled,
                                shape = RoundedCornerShape(16.dp),
                                colors = ButtonDefaults.buttonColors(containerColor = WorthourPrimary),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(48.dp)
                            ) {
                                Text(
                                    text = stringResource(id = R.string.qr_btn_generate),
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }
                }
            }

            // 3. Scan QR Code Action Card (Enabled, triggers camera scan & permission request)
            item {
                QrActionCard(
                    title = stringResource(id = R.string.qr_scan_title),
                    subtitle = stringResource(id = R.string.qr_scan_subtitle),
                    icon = Icons.Default.QrCodeScanner,
                    noticeText = stringResource(id = R.string.qr_scan_notice),
                    badgeText = null,
                    enabled = true,
                    onClick = onStartScan
                )
            }
        }
    }
}

@Composable
fun QrActionCard(
    title: String,
    subtitle: String,
    icon: ImageVector,
    noticeText: String?,
    badgeText: String?,
    enabled: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Card(
        enabled = enabled,
        onClick = onClick,
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(
            containerColor = WorthourSurface,
            disabledContainerColor = WorthourSurface.copy(alpha = 0.7f)
        ),
        elevation = CardDefaults.cardElevation(defaultElevation = if (enabled) 1.dp else 0.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(20.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(48.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .background(WorthourPrimary.copy(alpha = if (enabled) 0.15f else 0.10f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = icon,
                        contentDescription = null,
                        tint = WorthourPrimary.copy(alpha = if (enabled) 1.0f else 0.5f),
                        modifier = Modifier.size(26.dp)
                    )
                }

                Spacer(modifier = Modifier.width(14.dp))

                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = title,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface.copy(alpha = if (enabled) 1.0f else 0.6f)
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = subtitle,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = if (enabled) 1.0f else 0.6f)
                    )
                }

                if (badgeText != null) {
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(10.dp))
                            .background(MaterialTheme.colorScheme.onSurface.copy(alpha = 0.08f))
                            .padding(horizontal = 8.dp, vertical = 4.dp)
                    ) {
                        Text(
                            text = badgeText,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f)
                        )
                    }
                }
            }

            if (noticeText != null) {
                Spacer(modifier = Modifier.height(14.dp))
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.Info,
                        contentDescription = null,
                        tint = WorthourPrimary.copy(alpha = 0.6f),
                        modifier = Modifier.size(16.dp)
                    )
                    Text(
                        text = noticeText,
                        style = MaterialTheme.typography.bodySmall,
                        color = WorthourPrimary.copy(alpha = 0.7f),
                        fontWeight = FontWeight.Medium,
                        fontSize = 12.sp
                    )
                }
            }
        }
    }
}

@Preview(showBackground = true)
@Composable
fun QrSharingScreenPreview() {
    WorthourTheme {
        QrSharingScreenContent(
            uiState = QrSharingUiState(),
            onNavigateBack = {},
            onRequestShowQrCode = {},
            onStartScan = {},
            onToggleSelection = {},
            onSelectAll = {},
            onHideQrDisplay = {},
            onDismissError = {}
        )
    }
}
