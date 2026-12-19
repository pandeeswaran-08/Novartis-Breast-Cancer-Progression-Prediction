package com.example.ui.components

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material.icons.filled.HourglassTop
import androidx.compose.material.icons.filled.Info
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.PredictionRecordEntity
import com.example.ml.FeatureContribution
import com.example.ui.PredictionRunStatus
import com.example.ui.theme.LocalClinicalColors
import com.example.ui.theme.MonoMediumStyle
import com.example.ui.theme.MonoSmallStyle
import java.util.Locale
import kotlin.math.abs

/**
 * E. Prediction Status Indicator: Completed, Processing, or Failed.
 */
@Composable
fun PredictionStatusIndicator(
    status: PredictionRunStatus,
    modifier: Modifier = Modifier,
) {
    val clinical = LocalClinicalColors.current
    val (label, container, content, icon) = when (status) {
        PredictionRunStatus.COMPLETED, PredictionRunStatus.IDLE -> Quad(
            "Completed",
            clinical.successContainer,
            clinical.onSuccessContainer,
            Icons.Filled.CheckCircle,
        )
        PredictionRunStatus.PROCESSING -> Quad(
            "Processing",
            MaterialTheme.colorScheme.primaryContainer,
            MaterialTheme.colorScheme.onPrimaryContainer,
            Icons.Filled.HourglassTop,
        )
        PredictionRunStatus.FAILED -> Quad(
            "Failed",
            clinical.criticalContainer,
            clinical.onCriticalContainer,
            Icons.Filled.ErrorOutline,
        )
    }

    Surface(
        color = container,
        shape = RoundedCornerShape(999.dp),
        modifier = modifier,
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(5.dp),
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = content,
                modifier = Modifier.size(14.dp),
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = content,
                maxLines = 1,
            )
        }
    }
}

private data class Quad<A, B, C, D>(val a: A, val b: B, val c: C, val d: D)

/**
 * A. Prediction Result Card: classification, status badge, timestamp, reference ID.
 */
@Composable
fun PredictionResultCard(
    prediction: PredictionRecordEntity,
    status: PredictionRunStatus = PredictionRunStatus.COMPLETED,
    modifier: Modifier = Modifier,
) {
    val clinical = LocalClinicalColors.current
    val isAlert = prediction.overallOutcome.equals("Malignant", ignoreCase = true) ||
        prediction.overallOutcome.equals("Progression", ignoreCase = true)

    ClinicalCard(modifier = modifier) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = "Prediction Result",
                style = MaterialTheme.typography.headlineSmall,
                color = MaterialTheme.colorScheme.onSurface,
            )
            PredictionStatusIndicator(status = status)
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(12.dp))
                .background(
                    if (isAlert) clinical.warningContainer else clinical.noProgressionContainer,
                )
                .padding(horizontal = 14.dp, vertical = 12.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(2.dp),
            ) {
                Text(
                    text = "Classification",
                    style = MaterialTheme.typography.labelSmall,
                    color = if (isAlert) clinical.onWarningContainer else clinical.onNoProgressionContainer,
                )
                Text(
                    text = prediction.overallOutcome,
                    style = MaterialTheme.typography.headlineMedium,
                    color = if (isAlert) clinical.onWarningContainer else clinical.onNoProgressionContainer,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            OutcomeBadge(prediction.overallOutcome)
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            MetaField(
                label = "Reference ID",
                value = prediction.id.take(16),
                modifier = Modifier.weight(1f),
            )
            MetaField(
                label = "Date",
                value = prediction.displayDate,
                modifier = Modifier.weight(1f),
            )
        }
    }
}

@Composable
private fun MetaField(
    label: String,
    value: String,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(10.dp))
            .background(MaterialTheme.colorScheme.surfaceContainerLow)
            .padding(horizontal = 12.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(2.dp),
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1,
        )
        Text(
            text = value,
            style = MonoSmallStyle,
            color = MaterialTheme.colorScheme.onSurface,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

/**
 * B. Confidence Visualization Card: animated circular progress ring + explanation.
 */
@Composable
fun ConfidenceVisualizationCard(
    confidencePct: Double,
    outcomeLabel: String,
    modifier: Modifier = Modifier,
) {
    val clinical = LocalClinicalColors.current
    val clampedTarget = (confidencePct / 100.0).toFloat().coerceIn(0f, 1f)
    val animatedProgress by animateFloatAsState(
        targetValue = clampedTarget,
        animationSpec = tween(durationMillis = 600),
        label = "confidence_arc",
    )
    val isAlert = outcomeLabel.equals("Malignant", ignoreCase = true) ||
        outcomeLabel.equals("Progression", ignoreCase = true)
    val activeColor = if (isAlert) clinical.onWarningContainer else MaterialTheme.colorScheme.tertiary
    val trackColor = MaterialTheme.colorScheme.surfaceContainerHigh

    ClinicalCard(modifier = modifier) {
        Text(
            text = "Model Confidence",
            style = MaterialTheme.typography.headlineSmall,
            color = MaterialTheme.colorScheme.onSurface,
        )

        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            Box(
                modifier = Modifier.size(104.dp),
                contentAlignment = Alignment.Center,
            ) {
                Canvas(modifier = Modifier.size(104.dp)) {
                    val strokePx = 10.dp.toPx()
                    val inset = strokePx / 2f
                    val arcSize = Size(size.width - strokePx, size.height - strokePx)
                    drawArc(
                        color = trackColor,
                        startAngle = -90f,
                        sweepAngle = 360f,
                        useCenter = false,
                        topLeft = Offset(inset, inset),
                        size = arcSize,
                        style = Stroke(width = strokePx, cap = StrokeCap.Round),
                    )
                    drawArc(
                        color = activeColor,
                        startAngle = -90f,
                        sweepAngle = animatedProgress * 360f,
                        useCenter = false,
                        topLeft = Offset(inset, inset),
                        size = arcSize,
                        style = Stroke(width = strokePx, cap = StrokeCap.Round),
                    )
                }
                Text(
                    text = String.format(Locale.US, "%.1f%%", confidencePct.coerceIn(0.0, 100.0)),
                    style = MaterialTheme.typography.titleLarge,
                    color = MaterialTheme.colorScheme.onSurface,
                )
            }

            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                Text(
                    text = "Primary output: $outcomeLabel",
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = "This percentage reflects statistical model confidence only. It is not medical certainty or a patient prognosis.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}

/**
 * C. Prediction Summary Card: Total, Benign, Malignant + proportion bar + activity.
 */
@Composable
fun PredictionSummaryCard(
    totalCount: Int,
    benignCount: Int,
    malignantCount: Int,
    benignLabel: String = "Benign",
    malignantLabel: String = "Malignant",
    recentActivityText: String? = null,
    modifier: Modifier = Modifier,
) {
    val clinical = LocalClinicalColors.current
    val safeTotal = totalCount.coerceAtLeast(1).toFloat()
    val benignFraction = (benignCount / safeTotal).coerceIn(0f, 1f)
    val malignantFraction = (malignantCount / safeTotal).coerceIn(0f, 1f)

    ClinicalCard(modifier = modifier) {
        Text(
            text = "Prediction Summary",
            style = MaterialTheme.typography.headlineSmall,
            color = MaterialTheme.colorScheme.onSurface,
        )

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            SummaryStatTile(
                label = "Total",
                value = totalCount.toString(),
                valueColor = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.weight(1f),
            )
            SummaryStatTile(
                label = benignLabel,
                value = benignCount.toString(),
                valueColor = MaterialTheme.colorScheme.tertiary,
                modifier = Modifier.weight(1f),
            )
            SummaryStatTile(
                label = malignantLabel,
                value = malignantCount.toString(),
                valueColor = clinical.onWarningContainer,
                modifier = Modifier.weight(1f),
            )
        }

        // Stacked distribution bar
        val benignColor = MaterialTheme.colorScheme.tertiary
        val malignantColor = clinical.onWarningContainer
        val bgTrack = MaterialTheme.colorScheme.surfaceContainerHigh
        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(10.dp)
                .clip(RoundedCornerShape(999.dp)),
        ) {
            drawRect(color = bgTrack)
            val benignWidth = size.width * benignFraction
            val malignantWidth = size.width * malignantFraction
            if (benignWidth > 0f) {
                drawRect(
                    color = benignColor,
                    topLeft = Offset.Zero,
                    size = Size(benignWidth, size.height),
                )
            }
            if (malignantWidth > 0f) {
                drawRect(
                    color = malignantColor,
                    topLeft = Offset(benignWidth, 0f),
                    size = Size(malignantWidth, size.height),
                )
            }
        }

        if (!recentActivityText.isNullOrBlank()) {
            Text(
                text = recentActivityText,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@Composable
private fun SummaryStatTile(
    label: String,
    value: String,
    valueColor: Color,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(12.dp))
            .background(MaterialTheme.colorScheme.surfaceContainerLow)
            .padding(vertical = 12.dp, horizontal = 8.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(2.dp),
    ) {
        Text(
            text = value,
            style = MaterialTheme.typography.headlineMedium,
            color = valueColor,
            maxLines = 1,
        )
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

/**
 * D. Feature Visualization Card: clean horizontal bar chart of input/indicator values.
 */
@Composable
fun FeatureVisualizationCard(
    title: String,
    subtitle: String,
    items: List<FeatureContribution>,
    modifier: Modifier = Modifier,
) {
    if (items.isEmpty()) return
    val clinical = LocalClinicalColors.current
    val maxMagnitude = remember(items) {
        items.maxOfOrNull { abs(it.impact) }?.takeIf { it > 0.0 } ?: 1.0
    }

    ClinicalCard(modifier = modifier) {
        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(
                text = title,
                style = MaterialTheme.typography.headlineSmall,
                color = MaterialTheme.colorScheme.onSurface,
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }

        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            items.forEach { item ->
                val ratio = (abs(item.impact) / maxMagnitude).toFloat().coerceIn(0.04f, 1f)
                val isPositive = item.impact >= 0.0
                val barColor = if (isPositive) {
                    MaterialTheme.colorScheme.primary
                } else {
                    MaterialTheme.colorScheme.tertiary
                }
                val trackColor = MaterialTheme.colorScheme.surfaceContainerHigh

                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = item.featureLabel,
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f),
                        )
                        Text(
                            text = String.format(Locale.US, "%.2f", item.impact),
                            style = MonoMediumStyle,
                            color = if (isPositive) barColor else clinical.onNoProgressionContainer,
                        )
                    }
                    Canvas(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(8.dp)
                            .clip(RoundedCornerShape(999.dp)),
                    ) {
                        drawRect(color = trackColor)
                        drawRect(
                            color = barColor,
                            topLeft = Offset.Zero,
                            size = Size(size.width * ratio, size.height),
                        )
                    }
                }
            }
        }
    }
}

/**
 * Reusable clinical decision-support disclaimer banner.
 */
@Composable
fun ClinicalDisclaimerBanner(
    text: String,
    modifier: Modifier = Modifier,
) {
    Surface(
        color = MaterialTheme.colorScheme.primaryContainer,
        shape = RoundedCornerShape(14.dp),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = modifier.fillMaxWidth(),
    ) {
        Row(
            modifier = Modifier.padding(14.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalAlignment = Alignment.Top,
        ) {
            Icon(
                imageVector = Icons.Filled.Info,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(18.dp),
            )
            Text(
                text = text,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onPrimaryContainer,
            )
        }
    }
}
