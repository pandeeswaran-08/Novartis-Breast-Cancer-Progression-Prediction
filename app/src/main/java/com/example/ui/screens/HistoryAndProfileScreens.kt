package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.Contrast
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.DeleteSweep
import androidx.compose.material.icons.filled.FolderDelete
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.LockReset
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.PersonRemove
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.PredictionRecordEntity
import com.example.data.UserEntity
import com.example.network.BackendConnectionStatus
import com.example.ui.HistoryDateFilter
import com.example.ui.components.BreastCareTopBar
import com.example.ui.components.ClinicalCard
import com.example.ui.components.OutcomeBadge
import com.example.ui.theme.LocalClinicalColors
import com.example.ui.theme.MonoSmallStyle

@Composable
fun PredictionHistoryScreen(
    predictions: List<PredictionRecordEntity>,
    searchQuery: String,
    dateFilter: HistoryDateFilter,
    isDarkMode: Boolean,
    onToggleDarkMode: () -> Unit,
    onSearchQueryChange: (String) -> Unit,
    onFilterChange: (HistoryDateFilter) -> Unit,
    onOpenPdfReport: (String) -> Unit,
    onOpenBatchSummary: (String) -> Unit,
    onDeletePrediction: (String) -> Unit,
) {
    val clinical = LocalClinicalColors.current
    var pendingDeleteId by remember { mutableStateOf<String?>(null) }

    if (pendingDeleteId != null) {
        AlertDialog(
            onDismissRequest = { pendingDeleteId = null },
            title = { Text("Delete Prediction Record?") },
            text = { Text("Remove ${pendingDeleteId} and its patient-level predictions from local storage?") },
            confirmButton = {
                TextButton(
                    onClick = {
                        pendingDeleteId?.let(onDeletePrediction)
                        pendingDeleteId = null
                    },
                ) {
                    Text("Delete", color = MaterialTheme.colorScheme.error)
                }
            },
            dismissButton = {
                TextButton(onClick = { pendingDeleteId = null }) {
                    Text("Cancel")
                }
            },
        )
    }

    Column(modifier = Modifier.fillMaxSize()) {
        BreastCareTopBar(
            title = "Prediction History",
            subtitle = "Private User Records",
            isDarkMode = isDarkMode,
            onToggleDarkMode = onToggleDarkMode,
            leadingDrawableRes = R.drawable.ic_clinical_history,
        )

        Box(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState()),
            contentAlignment = Alignment.TopCenter,
        ) {
            Column(
                modifier = Modifier
                    .widthIn(max = 600.dp)
                    .fillMaxWidth()
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp),
            ) {
                // Search & Date Filter
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(
                        value = searchQuery,
                        onValueChange = onSearchQueryChange,
                        placeholder = { Text("Search by dataset or prediction ID…") },
                        leadingIcon = {
                            Icon(
                                imageVector = Icons.Filled.Search,
                                contentDescription = null,
                            )
                        },
                        singleLine = true,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("history_search_input"),
                    )

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        HistoryDateFilter.entries.forEach { filter ->
                            val selected = filter == dateFilter
                            Surface(
                                onClick = { onFilterChange(filter) },
                                color = if (selected) {
                                    MaterialTheme.colorScheme.primary
                                } else {
                                    MaterialTheme.colorScheme.surfaceContainer
                                },
                                shape = RoundedCornerShape(999.dp),
                                border = if (selected) {
                                    null
                                } else {
                                    BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                                },
                                modifier = Modifier.testTag("history_filter_${filter.name}"),
                            ) {
                                Text(
                                    text = filter.label,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (selected) {
                                        MaterialTheme.colorScheme.onPrimary
                                    } else {
                                        MaterialTheme.colorScheme.onSurface
                                    },
                                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                                )
                            }
                        }
                    }
                }

                // History Cards
                if (predictions.isEmpty()) {
                    ClinicalCard {
                        Text(
                            text = "No matching prediction records",
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                        Text(
                            text = "Upload a validated clinical dataset or clear your search filter to view saved predictions.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                } else {
                    predictions.forEach { record ->
                        ClinicalCard(
                            modifier = Modifier.clickable { onOpenBatchSummary(record.id) },
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.Top,
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = record.id,
                                        style = MonoSmallStyle,
                                        color = MaterialTheme.colorScheme.primary,
                                    )
                                    Text(
                                        text = record.datasetName,
                                        style = MaterialTheme.typography.titleMedium,
                                        color = MaterialTheme.colorScheme.onSurface,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                }
                                OutcomeBadge(record.overallOutcome)
                            }

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                            ) {
                                val unit = if (record.recordCount == 1) "record" else "records"
                                Text(
                                    text = "${record.displayDate} · ${record.recordCount} $unit",
                                    style = MonoSmallStyle,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                                Text(
                                    text = record.modelVersion,
                                    style = MonoSmallStyle,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }

                            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Surface(
                                    onClick = { onOpenPdfReport(record.id) },
                                    color = MaterialTheme.colorScheme.primaryContainer,
                                    shape = RoundedCornerShape(10.dp),
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(48.dp)
                                        .testTag("open_pdf_${record.id}"),
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Text(
                                            text = "Open PDF Report",
                                            style = MaterialTheme.typography.labelMedium,
                                            color = MaterialTheme.colorScheme.onPrimaryContainer,
                                        )
                                    }
                                }

                                Surface(
                                    onClick = { pendingDeleteId = record.id },
                                    color = clinical.criticalContainer,
                                    shape = RoundedCornerShape(10.dp),
                                    modifier = Modifier
                                        .size(48.dp)
                                        .testTag("delete_${record.id}"),
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Icon(
                                            imageVector = Icons.Filled.Delete,
                                            contentDescription = stringResource(R.string.cd_delete_record),
                                            tint = clinical.onCriticalContainer,
                                            modifier = Modifier.size(20.dp),
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun ProfileSettingsScreen(
    user: UserEntity?,
    datasetCount: Int,
    predictionCount: Int,
    backendUrl: String,
    backendStatus: BackendConnectionStatus,
    isDarkMode: Boolean,
    onToggleDarkMode: () -> Unit,
    onSetDarkMode: (Boolean) -> Unit,
    onUpdateBackendUrl: (String) -> Unit,
    onRefreshBackend: () -> Unit,
    onEditProfile: () -> Unit,
    onDeleteDatasets: () -> Unit,
    onDeletePredictions: () -> Unit,
    onDeleteAccount: () -> Unit,
    onLogout: () -> Unit,
) {
    val clinical = LocalClinicalColors.current
    var confirmAction by remember { mutableStateOf<String?>(null) }
    var urlInput by remember(backendUrl) { mutableStateOf(backendUrl) }

    if (confirmAction != null) {
        val (title, body, action) = when (confirmAction) {
            "datasets" -> Triple(
                "Delete Uploaded Datasets?",
                "Remove all $datasetCount stored CSV/XLSX dataset files from local storage?",
                onDeleteDatasets,
            )
            "predictions" -> Triple(
                "Delete Prediction History?",
                "Clear all $predictionCount saved prediction records?",
                onDeletePredictions,
            )
            else -> Triple(
                "Delete Account & All Data?",
                "This permanently erases your user record, uploaded datasets, prediction history, and PDF reports.",
                onDeleteAccount,
            )
        }
        AlertDialog(
            onDismissRequest = { confirmAction = null },
            title = { Text(title) },
            text = { Text(body) },
            confirmButton = {
                TextButton(
                    onClick = {
                        action()
                        confirmAction = null
                    },
                ) {
                    Text("Confirm", color = MaterialTheme.colorScheme.error)
                }
            },
            dismissButton = {
                TextButton(onClick = { confirmAction = null }) {
                    Text("Cancel")
                }
            },
        )
    }

    Column(modifier = Modifier.fillMaxSize()) {
        BreastCareTopBar(
            title = "Profile & Settings",
            subtitle = "Account & Data Controls",
            isDarkMode = isDarkMode,
            onToggleDarkMode = onToggleDarkMode,
            leadingDrawableRes = R.drawable.ic_clinical_shield,
        )

        Box(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState()),
            contentAlignment = Alignment.TopCenter,
        ) {
            Column(
                modifier = Modifier
                    .widthIn(max = 600.dp)
                    .fillMaxWidth()
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp),
            ) {
                // User Profile Card
                Surface(
                    color = MaterialTheme.colorScheme.surfaceContainer,
                    shape = RoundedCornerShape(16.dp),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    shadowElevation = if (clinical.isDark) 0.dp else 1.dp,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Row(
                        modifier = Modifier.padding(16.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.weight(1f),
                        ) {
                            Surface(
                                color = MaterialTheme.colorScheme.primaryContainer,
                                shape = CircleShape,
                                modifier = Modifier.size(48.dp),
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        imageVector = Icons.Filled.Person,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(24.dp),
                                    )
                                }
                            }
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = user?.fullName ?: "Ananya Sharma",
                                    style = MaterialTheme.typography.headlineSmall,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                                Text(
                                    text = user?.email ?: "ananya.sharma@breastcare.org",
                                    style = MonoSmallStyle,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                        }

                        Surface(
                            onClick = onEditProfile,
                            color = MaterialTheme.colorScheme.surfaceContainerLow,
                            shape = RoundedCornerShape(10.dp),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                            modifier = Modifier
                                .height(48.dp)
                                .testTag("profile_edit_button"),
                        ) {
                            Box(
                                modifier = Modifier.padding(horizontal = 16.dp),
                                contentAlignment = Alignment.Center,
                            ) {
                                Text(
                                    text = "Edit",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurface,
                                )
                            }
                        }
                    }
                }

                // Backend API Connection
                SectionHeader("Backend API Connection")
                GroupedListCard {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                text = if (backendStatus.isChecking) {
                                    "Checking connection..."
                                } else if (backendStatus.isConnected) {
                                    "Connected · ${backendStatus.modelName} v${backendStatus.modelVersion}"
                                } else {
                                    "Offline · ${backendStatus.errorMessage ?: "Server unreachable"}"
                                },
                                style = MonoSmallStyle,
                                color = if (backendStatus.isConnected) {
                                    MaterialTheme.colorScheme.tertiary
                                } else {
                                    clinical.onWarningContainer
                                },
                                modifier = Modifier.weight(1f),
                            )
                        }

                        OutlinedTextField(
                            value = urlInput,
                            onValueChange = { urlInput = it },
                            label = { Text("FastAPI Server Base URL") },
                            placeholder = { Text("http://10.0.2.2:8000/") },
                            singleLine = true,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.fillMaxWidth(),
                        )

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Button(
                                onClick = { onUpdateBackendUrl(urlInput) },
                                shape = RoundedCornerShape(10.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .height(44.dp),
                            ) {
                                Text("Save & Connect", style = MaterialTheme.typography.labelMedium)
                            }
                            OutlinedButton(
                                onClick = onRefreshBackend,
                                shape = RoundedCornerShape(10.dp),
                                modifier = Modifier.height(44.dp),
                            ) {
                                Text("Ping /health", style = MaterialTheme.typography.labelMedium)
                            }
                        }
                    }
                }

                // Account & Appearance
                SectionHeader("Account & Appearance")
                GroupedListCard {
                    SettingsActionRow(
                        icon = Icons.Filled.LockReset,
                        iconTint = MaterialTheme.colorScheme.primary,
                        title = "Change Password",
                        subtitle = "Update hashed local credentials",
                        trailingIcon = Icons.Filled.ChevronRight,
                        onClick = onEditProfile,
                        testTag = "profile_change_password_row",
                    )
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(14.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.weight(1f),
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Contrast,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                            )
                            Column {
                                Text(
                                    text = "Dark Mode",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = MaterialTheme.colorScheme.onSurface,
                                )
                                Text(
                                    text = "Material 3 low-glare theme",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                        }
                        Switch(
                            checked = isDarkMode,
                            onCheckedChange = onSetDarkMode,
                            modifier = Modifier.testTag("profile_dark_mode_switch"),
                        )
                    }
                }

                // Privacy & Governance
                SectionHeader("Privacy & Governance")
                GroupedListCard {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(14.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "No External AI Sharing",
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.onSurface,
                            )
                            Text(
                                text = "Uploaded records stay on local storage",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        Text(
                            text = "Enforced",
                            style = MonoSmallStyle,
                            color = MaterialTheme.colorScheme.tertiary,
                        )
                    }
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(14.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Auto Model Retraining",
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.onSurface,
                            )
                            Text(
                                text = "Uploaded datasets are never auto-used",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        Text(
                            text = "Disabled",
                            style = MonoSmallStyle,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }

                // Data Management
                SectionHeader("Data Management")
                GroupedListCard {
                    SettingsActionRow(
                        icon = Icons.Filled.FolderDelete,
                        iconTint = clinical.onWarningContainer,
                        title = "Delete Uploaded Datasets",
                        subtitle = "Remove $datasetCount stored CSV/XLSX files",
                        trailingIcon = Icons.Filled.Delete,
                        onClick = { confirmAction = "datasets" },
                        testTag = "profile_delete_datasets_row",
                    )
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                    SettingsActionRow(
                        icon = Icons.Filled.DeleteSweep,
                        iconTint = clinical.onWarningContainer,
                        title = "Delete Prediction History",
                        subtitle = "Clear $predictionCount saved prediction records",
                        trailingIcon = Icons.Filled.Delete,
                        onClick = { confirmAction = "predictions" },
                        testTag = "profile_delete_predictions_row",
                    )
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                    SettingsActionRow(
                        icon = Icons.Filled.PersonRemove,
                        iconTint = clinical.onCriticalContainer,
                        title = "Request Account Deletion",
                        titleColor = clinical.onCriticalContainer,
                        subtitle = "Permanently erase user & all records",
                        trailingIcon = Icons.Filled.ChevronRight,
                        trailingTint = clinical.onCriticalContainer,
                        onClick = { confirmAction = "account" },
                        testTag = "profile_delete_account_row",
                    )
                }

                Button(
                    onClick = onLogout,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = clinical.criticalContainer,
                        contentColor = clinical.onCriticalContainer,
                    ),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("logout_button"),
                ) {
                    Text("Logout", style = MaterialTheme.typography.labelLarge)
                }
            }
        }
    }
}

@Composable
fun EditProfileScreen(
    user: UserEntity?,
    isDarkMode: Boolean,
    onToggleDarkMode: () -> Unit,
    onBack: () -> Unit,
    onSaveProfile: (name: String, email: String, onDone: (Result<Unit>) -> Unit) -> Unit,
    onUpdatePassword: (current: String, newPw: String, onDone: (Result<Unit>) -> Unit) -> Unit,
    onDeleteAccount: () -> Unit,
) {
    BackHandler(onBack = onBack)
    val clinical = LocalClinicalColors.current

    var displayName by remember(user?.fullName) { mutableStateOf(user?.fullName ?: "") }
    var email by remember(user?.email) { mutableStateOf(user?.email ?: "") }
    var profileFeedback by remember { mutableStateOf<Pair<Boolean, String>?>(null) }

    var currentPassword by remember { mutableStateOf("") }
    var newPassword by remember { mutableStateOf("") }
    var passwordFeedback by remember { mutableStateOf<Pair<Boolean, String>?>(null) }

    var showDeleteDialog by remember { mutableStateOf(false) }

    if (showDeleteDialog) {
        AlertDialog(
            onDismissRequest = { showDeleteDialog = false },
            title = { Text("Confirm Permanent Account Deletion") },
            text = { Text("This permanently deletes your user record, uploaded datasets, prediction history, and generated PDF reports.") },
            confirmButton = {
                TextButton(
                    onClick = {
                        showDeleteDialog = false
                        onDeleteAccount()
                    },
                ) {
                    Text("Delete Permanently", color = MaterialTheme.colorScheme.error)
                }
            },
            dismissButton = {
                TextButton(onClick = { showDeleteDialog = false }) {
                    Text("Cancel")
                }
            },
        )
    }

    Column(modifier = Modifier.fillMaxSize()) {
        BreastCareTopBar(
            title = "Edit Profile & Security",
            subtitle = "Account Settings",
            isDarkMode = isDarkMode,
            onToggleDarkMode = onToggleDarkMode,
            onBackClick = onBack,
        )

        Box(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState()),
            contentAlignment = Alignment.TopCenter,
        ) {
            Column(
                modifier = Modifier
                    .widthIn(max = 600.dp)
                    .fillMaxWidth()
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp),
            ) {
                // Edit Profile Details
                ClinicalCard {
                    Text(
                        text = "Profile Details",
                        style = MaterialTheme.typography.headlineSmall,
                        color = MaterialTheme.colorScheme.onSurface,
                    )

                    OutlinedTextField(
                        value = displayName,
                        onValueChange = {
                            displayName = it
                            profileFeedback = null
                        },
                        label = { Text("Display Name") },
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("edit_profile_name_input"),
                    )

                    OutlinedTextField(
                        value = email,
                        onValueChange = {
                            email = it
                            profileFeedback = null
                        },
                        label = { Text("Registered Email") },
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("edit_profile_email_input"),
                    )

                    profileFeedback?.let { (ok, msg) ->
                        Surface(
                            color = if (ok) clinical.successContainer else clinical.criticalContainer,
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Text(
                                text = msg,
                                style = MaterialTheme.typography.bodySmall,
                                color = if (ok) clinical.onSuccessContainer else clinical.onCriticalContainer,
                                modifier = Modifier.padding(10.dp),
                            )
                        }
                    }

                    Button(
                        onClick = {
                            onSaveProfile(displayName, email) { res ->
                                profileFeedback = res.fold(
                                    onSuccess = { true to "Profile changes saved." },
                                    onFailure = { false to (it.message ?: "Update failed.") },
                                )
                            }
                        },
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("save_profile_button"),
                    ) {
                        Text("Save Profile Changes", style = MaterialTheme.typography.labelLarge)
                    }
                }

                // Change Password
                ClinicalCard {
                    Text(
                        text = "Change Password",
                        style = MaterialTheme.typography.headlineSmall,
                        color = MaterialTheme.colorScheme.onSurface,
                    )

                    OutlinedTextField(
                        value = currentPassword,
                        onValueChange = {
                            currentPassword = it
                            passwordFeedback = null
                        },
                        label = { Text("Current Password") },
                        placeholder = { Text("Enter current password") },
                        visualTransformation = PasswordVisualTransformation(),
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("current_password_input"),
                    )

                    OutlinedTextField(
                        value = newPassword,
                        onValueChange = {
                            newPassword = it
                            passwordFeedback = null
                        },
                        label = { Text("New Password") },
                        placeholder = { Text("Minimum 8 characters") },
                        visualTransformation = PasswordVisualTransformation(),
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("new_password_input"),
                    )

                    passwordFeedback?.let { (ok, msg) ->
                        Surface(
                            color = if (ok) clinical.successContainer else clinical.criticalContainer,
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Text(
                                text = msg,
                                style = MaterialTheme.typography.bodySmall,
                                color = if (ok) clinical.onSuccessContainer else clinical.onCriticalContainer,
                                modifier = Modifier.padding(10.dp),
                            )
                        }
                    }

                    Button(
                        onClick = {
                            onUpdatePassword(currentPassword, newPassword) { res ->
                                passwordFeedback = res.fold(
                                    onSuccess = {
                                        currentPassword = ""
                                        newPassword = ""
                                        true to "Password updated and hashed."
                                    },
                                    onFailure = { false to (it.message ?: "Password update failed.") },
                                )
                            }
                        },
                        colors = ButtonDefaults.buttonColors(
                            containerColor = MaterialTheme.colorScheme.tertiary,
                            contentColor = MaterialTheme.colorScheme.onTertiary,
                        ),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("update_password_button"),
                    ) {
                        Text("Update Password", style = MaterialTheme.typography.labelLarge)
                    }
                }

                // Account Deletion Confirmation Card
                Surface(
                    color = clinical.criticalContainer,
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            verticalAlignment = Alignment.Top,
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Warning,
                                contentDescription = null,
                                tint = clinical.onCriticalContainer,
                                modifier = Modifier.size(22.dp),
                            )
                            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Text(
                                    text = "Delete Account & All Data",
                                    style = MaterialTheme.typography.headlineSmall,
                                    color = clinical.onCriticalContainer,
                                )
                                Text(
                                    text = "Permanently deletes your user record, uploaded datasets, prediction history, and generated PDF reports.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = clinical.onCriticalContainer,
                                )
                            }
                        }

                        OutlinedButton(
                            onClick = { showDeleteDialog = true },
                            shape = RoundedCornerShape(12.dp),
                            border = BorderStroke(1.dp, clinical.onCriticalContainer),
                            colors = ButtonDefaults.outlinedButtonColors(
                                containerColor = MaterialTheme.colorScheme.surfaceContainer,
                                contentColor = clinical.onCriticalContainer,
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                                .testTag("request_account_deletion_button"),
                        ) {
                            Text("Request Permanent Account Deletion", style = MaterialTheme.typography.labelMedium)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SectionHeader(title: String) {
    Text(
        text = title,
        style = MaterialTheme.typography.headlineSmall,
        color = MaterialTheme.colorScheme.onSurface,
    )
}

@Composable
private fun GroupedListCard(content: @Composable () -> Unit) {
    val clinical = LocalClinicalColors.current
    Surface(
        color = MaterialTheme.colorScheme.surfaceContainer,
        shape = RoundedCornerShape(20.dp),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        shadowElevation = if (clinical.isDark) 0.dp else 2.dp,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column {
            content()
        }
    }
}

@Composable
private fun SettingsActionRow(
    icon: ImageVector,
    iconTint: Color,
    title: String,
    subtitle: String,
    trailingIcon: ImageVector,
    onClick: () -> Unit,
    testTag: String,
    titleColor: Color = MaterialTheme.colorScheme.onSurface,
    trailingTint: Color = MaterialTheme.colorScheme.onSurfaceVariant,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(14.dp)
            .testTag(testTag),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Row(
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.weight(1f),
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = iconTint,
            )
            Column {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleMedium,
                    color = titleColor,
                )
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
        Icon(
            imageVector = trailingIcon,
            contentDescription = null,
            tint = trailingTint,
        )
    }
}
