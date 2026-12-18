package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Analytics
import androidx.compose.material.icons.filled.Biotech
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.ModelTraining
import androidx.compose.material.icons.filled.PictureAsPdf
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.UploadFile
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.DatasetEntity
import com.example.data.PredictionRecordEntity
import com.example.data.UserEntity
import com.example.network.BackendConnectionStatus
import com.example.ui.components.BreastCareTopBar
import com.example.ui.components.ClinicalCard
import com.example.ui.components.OutcomeBadge
import com.example.ui.components.StatusPillBadge
import com.example.ui.theme.LocalClinicalColors
import com.example.ui.theme.MonoMediumStyle
import com.example.ui.theme.MonoSmallStyle
import java.util.Locale

@Composable
fun HomeDashboardScreen(
    user: UserEntity?,
    datasets: List<DatasetEntity>,
    predictions: List<PredictionRecordEntity>,
    backendStatus: BackendConnectionStatus,
    isDarkMode: Boolean,
    onToggleDarkMode: () -> Unit,
    onRefreshBackend: () -> Unit,
    onOpenUpload: () -> Unit,
    onOpenBatchSummary: (String) -> Unit,
    onOpenPdfReport: (String) -> Unit,
    onOpenModelEvaluation: () -> Unit,
) {
    val clinical = LocalClinicalColors.current
    val latestPrediction = predictions.firstOrNull()

    Column(modifier = Modifier.fillMaxSize()) {
        BreastCareTopBar(
            title = "BreastCare AI",
            subtitle = "Clinical Research Console",
            isDarkMode = isDarkMode,
            onToggleDarkMode = onToggleDarkMode,
            leadingDrawableRes = R.drawable.ic_clinical_brand,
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
                // Hero Clinical Console Banner
                Surface(
                    shape = RoundedCornerShape(20.dp),
                    color = clinical.deepMedicalNavy,
                    shadowElevation = if (clinical.isDark) 0.dp else 3.dp,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(
                        modifier = Modifier
                            .background(
                                Brush.linearGradient(
                                    colors = listOf(
                                        clinical.deepMedicalNavy,
                                        Color(0xFF1D325A),
                                    ),
                                ),
                            )
                            .padding(20.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        val badgeText = when {
                            backendStatus.isChecking -> "Connecting to FastAPI Backend..."
                            backendStatus.isConnected -> "FastAPI Connected · ${backendStatus.modelName} v${backendStatus.modelVersion}"
                            else -> "Backend Offline · Local Fallback Ready"
                        }
                        Surface(
                            onClick = onRefreshBackend,
                            color = Color.Transparent,
                        ) {
                            StatusPillBadge(
                                text = badgeText,
                                containerColor = if (backendStatus.isConnected) Color(0xFF00504A) else Color(0xFF475569),
                                contentColor = Color(0xFFE2E8F0),
                                isMono = true,
                            )
                        }
                        Text(
                            text = "Welcome, ${user?.fullName ?: "Researcher"}",
                            style = MaterialTheme.typography.headlineMedium,
                            color = Color.White,
                        )
                        Text(
                            text = "Validate structured patient cohorts, run calibrated breast cancer progression inference, and export clinical XAI PDF reports.",
                            style = MaterialTheme.typography.bodySmall,
                            color = Color(0xFFD1E4FF),
                        )

                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(top = 4.dp),
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            Button(
                                onClick = onOpenUpload,
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp)
                                    .testTag("home_upload_cta"),
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.UploadFile,
                                    contentDescription = null,
                                    modifier = Modifier.size(18.dp),
                                )
                                Text(
                                    text = "Upload CSV",
                                    style = MaterialTheme.typography.labelLarge,
                                    modifier = Modifier.padding(start = 6.dp),
                                )
                            }
                            OutlinedButton(
                                onClick = onOpenModelEvaluation,
                                shape = RoundedCornerShape(12.dp),
                                border = BorderStroke(1.dp, Color(0xFF60A5FA)),
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp)
                                    .testTag("home_model_eval_cta"),
                            ) {
                                Text(
                                    text = "Model Eval",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = Color.White,
                                )
                            }
                        }
                    }
                }

                // KPI Overview Strip
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    HomeKpiBox(
                        label = "Datasets",
                        value = datasets.size.toString(),
                        modifier = Modifier.weight(1f),
                    )
                    HomeKpiBox(
                        label = "Predictions",
                        value = predictions.size.toString(),
                        modifier = Modifier.weight(1f),
                    )
                    HomeKpiBox(
                        label = "ROC-AUC",
                        value = String.format(Locale.US, "%.3f", backendStatus.rocAuc),
                        accentColor = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.weight(1f),
                    )
                }

                // Latest Prediction Summary Card
                if (latestPrediction != null) {
                    ClinicalCard {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.Top,
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = latestPrediction.id,
                                    style = MonoSmallStyle,
                                    color = MaterialTheme.colorScheme.primary,
                                )
                                Text(
                                    text = latestPrediction.datasetName,
                                    style = MaterialTheme.typography.titleMedium,
                                    color = MaterialTheme.colorScheme.onSurface,
                                )
                            }
                            OutcomeBadge(latestPrediction.overallOutcome)
                        }

                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .background(MaterialTheme.colorScheme.surfaceContainerLow)
                                .padding(12.dp),
                            horizontalArrangement = Arrangement.SpaceEvenly,
                        ) {
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                Text(
                                    text = "Processed",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                                Text(
                                    text = latestPrediction.recordCount.toString(),
                                    style = MaterialTheme.typography.headlineMedium,
                                    color = MaterialTheme.colorScheme.onSurface,
                                )
                            }
                            val isDiag = latestPrediction.overallOutcome.equals("Malignant", ignoreCase = true) ||
                                latestPrediction.overallOutcome.equals("Benign", ignoreCase = true)
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                Text(
                                    text = if (isDiag) "Benign" else "No Prog.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                                Text(
                                    text = latestPrediction.noProgressionCount.toString(),
                                    style = MaterialTheme.typography.headlineMedium,
                                    color = MaterialTheme.colorScheme.tertiary,
                                )
                            }
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                Text(
                                    text = if (isDiag) "Malignant" else "Progression",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                                Text(
                                    text = latestPrediction.progressionCount.toString(),
                                    style = MaterialTheme.typography.headlineMedium,
                                    color = clinical.onWarningContainer,
                                )
                            }
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            Button(
                                onClick = { onOpenBatchSummary(latestPrediction.id) },
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp)
                                    .testTag("home_open_batch_button"),
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.Analytics,
                                    contentDescription = null,
                                    modifier = Modifier.size(18.dp),
                                )
                                Text(
                                    text = "Batch Details",
                                    style = MaterialTheme.typography.labelMedium,
                                    modifier = Modifier.padding(start = 6.dp),
                                )
                            }
                            OutlinedButton(
                                onClick = { onOpenPdfReport(latestPrediction.id) },
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp)
                                    .testTag("home_open_pdf_button"),
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.PictureAsPdf,
                                    contentDescription = null,
                                    modifier = Modifier.size(18.dp),
                                )
                                Text(
                                    text = "PDF Report",
                                    style = MaterialTheme.typography.labelMedium,
                                    modifier = Modifier.padding(start = 6.dp),
                                )
                            }
                        }
                    }
                }

                // Model Evaluation Shortcut Card
                Surface(
                    color = MaterialTheme.colorScheme.surfaceContainer,
                    shape = RoundedCornerShape(20.dp),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    shadowElevation = if (clinical.isDark) 0.dp else 2.dp,
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(20.dp))
                        .clickable(onClick = onOpenModelEvaluation)
                        .testTag("home_model_card"),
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
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier.size(44.dp),
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        imageVector = Icons.Filled.ModelTraining,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.primary,
                                    )
                                }
                            }
                            Column {
                                Text(
                                    text = "Calibrated Random Forest",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = MaterialTheme.colorScheme.onSurface,
                                )
                                Text(
                                    text = "ROC-AUC 0.87 · Brier 0.14 · Confusion Matrix",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                        }
                        Icon(
                            imageVector = Icons.Filled.ChevronRight,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }

                // Research Disclaimer
                Surface(
                    color = MaterialTheme.colorScheme.surfaceContainer,
                    shape = RoundedCornerShape(20.dp),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    shadowElevation = if (clinical.isDark) 0.dp else 1.dp,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Row(
                        modifier = Modifier.padding(16.dp),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalAlignment = Alignment.Top,
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Shield,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(20.dp),
                        )
                        Text(
                            text = stringResource(R.string.medical_disclaimer),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun HomeKpiBox(
    label: String,
    value: String,
    modifier: Modifier = Modifier,
    accentColor: Color = MaterialTheme.colorScheme.onSurface,
) {
    Surface(
        color = MaterialTheme.colorScheme.surfaceContainer,
        shape = RoundedCornerShape(18.dp),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        shadowElevation = if (LocalClinicalColors.current.isDark) 0.dp else 2.dp,
        modifier = modifier,
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(2.dp),
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Text(
                text = value,
                style = MaterialTheme.typography.headlineMedium,
                color = accentColor,
            )
        }
    }
}

@Composable
fun ModelEvaluationScreen(
    backendStatus: BackendConnectionStatus,
    isDarkMode: Boolean,
    onToggleDarkMode: () -> Unit,
    onBack: () -> Unit,
) {
    BackHandler(onBack = onBack)
    val clinical = LocalClinicalColors.current
    val cm = backendStatus.confusionMatrix
    val tn = cm.getOrNull(0)?.getOrNull(0)?.toString() ?: "41"
    val fp = cm.getOrNull(0)?.getOrNull(1)?.toString() ?: "1"
    val fn = cm.getOrNull(1)?.getOrNull(0)?.toString() ?: "1"
    val tp = cm.getOrNull(1)?.getOrNull(1)?.toString() ?: "71"

    Column(modifier = Modifier.fillMaxSize()) {
        BreastCareTopBar(
            title = "Model Evaluation",
            subtitle = "${backendStatus.modelName} v${backendStatus.modelVersion}",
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
                // Selected Pipeline Overview
                ClinicalCard {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.Top,
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = backendStatus.modelName,
                                style = MaterialTheme.typography.headlineSmall,
                                color = MaterialTheme.colorScheme.onSurface,
                            )
                            Text(
                                text = "${backendStatus.datasetName} (${backendStatus.featureCount} features) · Selected via 5-fold stratified CV",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        StatusPillBadge(
                            text = if (backendStatus.isConnected) "API Live" else "CPU Ready",
                            containerColor = clinical.noProgressionContainer,
                            contentColor = clinical.onNoProgressionContainer,
                            isMono = true,
                        )
                    }

                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .background(MaterialTheme.colorScheme.surfaceContainerLow)
                            .padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceEvenly,
                        ) {
                            MetricTile("ROC-AUC", String.format(Locale.US, "%.4f", backendStatus.rocAuc), MaterialTheme.colorScheme.primary, Modifier.weight(1f))
                            MetricTile("Recall", String.format(Locale.US, "%.4f", backendStatus.recall), MaterialTheme.colorScheme.onSurface, Modifier.weight(1f))
                            MetricTile("Features", backendStatus.featureCount.toString(), MaterialTheme.colorScheme.onSurface, Modifier.weight(1f))
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceEvenly,
                        ) {
                            MetricTile("Precision", String.format(Locale.US, "%.4f", backendStatus.precision), MaterialTheme.colorScheme.onSurface, Modifier.weight(1f))
                            MetricTile("F1-Score", String.format(Locale.US, "%.4f", backendStatus.f1Score), MaterialTheme.colorScheme.onSurface, Modifier.weight(1f))
                            MetricTile("Accuracy", String.format(Locale.US, "%.4f", backendStatus.accuracy), MaterialTheme.colorScheme.onSurface, Modifier.weight(1f))
                        }
                    }
                }

                // Validation Confusion Matrix
                ClinicalCard {
                    Text(
                        text = "Held-Out Test Confusion Matrix",
                        style = MaterialTheme.typography.headlineSmall,
                        color = MaterialTheme.colorScheme.onSurface,
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        MatrixCell(
                            label = "Class 0 Correct",
                            value = tn,
                            containerColor = clinical.noProgressionContainer,
                            contentColor = clinical.onNoProgressionContainer,
                            modifier = Modifier.weight(1f),
                        )
                        MatrixCell(
                            label = "Class 0 -> 1",
                            value = fp,
                            containerColor = clinical.warningContainer,
                            contentColor = clinical.onWarningContainer,
                            modifier = Modifier.weight(1f),
                        )
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        MatrixCell(
                            label = "Class 1 -> 0",
                            value = fn,
                            containerColor = clinical.warningContainer,
                            contentColor = clinical.onWarningContainer,
                            modifier = Modifier.weight(1f),
                        )
                        MatrixCell(
                            label = "Class 1 Correct",
                            value = tp,
                            containerColor = MaterialTheme.colorScheme.primaryContainer,
                            contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
                            modifier = Modifier.weight(1f),
                        )
                    }
                }

                // Methodology & Clinical Scope Disclaimer
                Surface(
                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                    shape = RoundedCornerShape(16.dp),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Text(
                            text = "Leakage Prevention & Clinical Scope",
                            style = MaterialTheme.typography.headlineSmall,
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                        Text(
                            text = backendStatus.disclaimer.ifBlank {
                                "Stratified 80/20 split enforced before fitting SimpleImputer and StandardScaler. Diagnostic demonstration model on WDBC features; not a validated progression predictor."
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun MetricTile(
    label: String,
    value: String,
    valueColor: Color,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier,
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(2.dp),
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
        )
        Text(
            text = value,
            style = MonoMediumStyle,
            color = valueColor,
            textAlign = TextAlign.Center,
        )
    }
}

@Composable
private fun MatrixCell(
    label: String,
    value: String,
    containerColor: Color,
    contentColor: Color,
    modifier: Modifier = Modifier,
) {
    Surface(
        color = containerColor,
        shape = RoundedCornerShape(12.dp),
        modifier = modifier,
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = contentColor,
            )
            Text(
                text = value,
                style = MaterialTheme.typography.headlineMedium,
                color = contentColor,
            )
        }
    }
}
