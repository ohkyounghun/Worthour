package com.worthour.ui.qr

import android.widget.Toast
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Info
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.CircularProgressIndicator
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
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.worthour.R
import com.worthour.data.AnalysisType
import com.worthour.data.PaymentCycle
import com.worthour.data.ShareableSubscription
import com.worthour.ui.home.SubscriptionServiceIcon
import com.worthour.ui.theme.WorthourPrimary
import com.worthour.ui.theme.WorthourSurface
import com.worthour.ui.theme.WorthourTheme
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Locale

@Composable
fun QrImportPreviewScreen(
    scannedJsonString: String,
    onNavigateBack: () -> Unit,
    onNavigateToHome: () -> Unit = {},
    modifier: Modifier = Modifier,
    viewModel: QrImportPreviewViewModel = viewModel()
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current

    LaunchedEffect(scannedJsonString) {
        viewModel.loadAndPrepareImport(scannedJsonString)
    }

    val appContext = context.applicationContext
    LaunchedEffect(uiState.isSavedSuccess) {
        if (uiState.isSavedSuccess) {
            val successMsg = appContext.getString(R.string.qr_import_success_msg, uiState.savedCount)
            Toast.makeText(appContext, successMsg, Toast.LENGTH_SHORT).show()
            onNavigateToHome()
        }
    }

    QrImportPreviewScreenContent(
        uiState = uiState,
        onNavigateBack = onNavigateBack,
        onToggleItemSelection = { index -> viewModel.toggleItemSelection(index) },
        onSelectAll = { select -> viewModel.selectAll(select) },
        onImportSelected = { viewModel.importSelectedSubscriptions() },
        onDismissError = { viewModel.dismissErrorMessage() },
        modifier = modifier
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun QrImportPreviewScreenContent(
    uiState: QrImportUiState,
    onNavigateBack: () -> Unit,
    onToggleItemSelection: (Int) -> Unit,
    onSelectAll: (Boolean) -> Unit,
    onImportSelected: () -> Unit,
    onDismissError: () -> Unit,
    modifier: Modifier = Modifier
) {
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

    val selectedCount = uiState.items.count { it.isSelected }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = stringResource(id = R.string.qr_import_title),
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
            // Header Card
            item {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = WorthourSurface)
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.Info,
                                contentDescription = null,
                                tint = WorthourPrimary
                            )
                            Text(
                                text = stringResource(id = R.string.qr_import_subtitle, uiState.items.size),
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }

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
                    }
                }
            }

            // Scanned Subscriptions List
            items(
                items = uiState.items,
                key = { item -> item.index }
            ) { item ->
                val sub = item.shareable
                val isExactDuplicate = item.duplicateStatus == ImportDuplicateStatus.EXACT_DUPLICATE
                val isSameName = item.duplicateStatus == ImportDuplicateStatus.SAME_NAME_DIFFERENT

                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(
                        containerColor = if (isExactDuplicate) WorthourSurface.copy(alpha = 0.6f) else WorthourSurface
                    ),
                    elevation = CardDefaults.cardElevation(defaultElevation = if (isExactDuplicate) 0.dp else 1.dp)
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Checkbox(
                                checked = item.isSelected,
                                onCheckedChange = { onToggleItemSelection(item.index) },
                                enabled = !isExactDuplicate,
                                colors = CheckboxDefaults.colors(checkedColor = WorthourPrimary)
                            )

                            Spacer(modifier = Modifier.width(4.dp))

                            SubscriptionServiceIcon(name = sub.name)

                            Spacer(modifier = Modifier.width(12.dp))

                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = sub.name,
                                    style = MaterialTheme.typography.bodyLarge,
                                    fontWeight = FontWeight.Bold,
                                    color = if (isExactDuplicate) MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f) else MaterialTheme.colorScheme.onSurface
                                )
                                Spacer(modifier = Modifier.height(2.dp))
                                val dateFormatted = sub.nextPaymentDate.format(DateTimeFormatter.ofPattern("MMM d, yyyy", Locale.US))
                                Text(
                                    text = "Next bill · $dateFormatted",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                if (sub.linkedAppPackageNames.isNotEmpty()) {
                                    Text(
                                        text = "Linked app: ${sub.linkedAppPackageNames.joinToString(", ")}",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = WorthourPrimary,
                                        fontSize = 11.sp
                                    )
                                }
                            }

                            Column(horizontalAlignment = Alignment.End) {
                                Text(
                                    text = com.worthour.data.CurrencyConverter.formatPrice(sub.price, sub.currency),
                                    style = MaterialTheme.typography.bodyMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = if (isExactDuplicate) MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f) else MaterialTheme.colorScheme.onSurface
                                )
                                Text(
                                    text = if (sub.cycle == PaymentCycle.YEARLY) "Yearly" else "Monthly",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }

                        // Duplicate Warning Badge
                        if (isExactDuplicate || isSameName) {
                            val badgeText = if (isExactDuplicate) {
                                stringResource(id = R.string.qr_import_badge_exact_duplicate)
                            } else {
                                stringResource(id = R.string.qr_import_badge_same_name)
                            }
                            val badgeBgColor = if (isExactDuplicate) {
                                MaterialTheme.colorScheme.surfaceVariant
                            } else {
                                MaterialTheme.colorScheme.secondaryContainer
                            }
                            val badgeTextColor = if (isExactDuplicate) {
                                MaterialTheme.colorScheme.onSurfaceVariant
                            } else {
                                MaterialTheme.colorScheme.onSecondaryContainer
                            }

                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(badgeBgColor)
                                    .padding(horizontal = 10.dp, vertical = 4.dp)
                            ) {
                                Text(
                                    text = badgeText,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = badgeTextColor
                                )
                            }
                        }
                    }
                }
            }

            // Action Button
            item {
                Spacer(modifier = Modifier.height(8.dp))
                Button(
                    onClick = onImportSelected,
                    enabled = selectedCount > 0 && !uiState.isSaving,
                    shape = RoundedCornerShape(16.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = WorthourPrimary),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(50.dp)
                ) {
                    if (uiState.isSaving) {
                        CircularProgressIndicator(
                            color = Color.White,
                            modifier = Modifier.height(24.dp)
                        )
                    } else {
                        Text(
                            text = stringResource(id = R.string.qr_import_btn_format, selectedCount),
                            fontWeight = FontWeight.Bold,
                            fontSize = 16.sp
                        )
                    }
                }
            }
        }
    }
}

@Preview(showBackground = true)
@Composable
fun QrImportPreviewScreenPreview() {
    WorthourTheme {
        QrImportPreviewScreenContent(
            uiState = QrImportUiState(
                items = listOf(
                    QrImportItem(
                        index = 0,
                        shareable = ShareableSubscription(
                            name = "네이버 플러스 멤버십",
                            price = 4900,
                            nextPaymentDate = LocalDate.of(2026, 12, 15),
                            cycle = PaymentCycle.MONTHLY,
                            analysisType = AnalysisType.TIME_TRACKING,
                            linkedAppPackageNames = listOf("com.nhn.android.search")
                        ),
                        duplicateStatus = ImportDuplicateStatus.EXACT_DUPLICATE,
                        isSelected = false
                    ),
                    QrImportItem(
                        index = 1,
                        shareable = ShareableSubscription(
                            name = "YouTube Premium",
                            price = 14900,
                            nextPaymentDate = LocalDate.of(2026, 12, 20),
                            cycle = PaymentCycle.MONTHLY,
                            analysisType = AnalysisType.TIME_TRACKING,
                            linkedAppPackageNames = listOf("com.google.android.youtube")
                        ),
                        duplicateStatus = ImportDuplicateStatus.NONE,
                        isSelected = true
                    )
                )
            ),
            onNavigateBack = {},
            onToggleItemSelection = {},
            onSelectAll = {},
            onImportSelected = {},
            onDismissError = {}
        )
    }
}

