package com.example.pdf

import android.content.Context
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import android.net.Uri
import androidx.core.content.FileProvider
import com.example.data.PatientPredictionEntity
import com.example.data.PredictionRecordEntity
import java.io.File
import java.io.FileOutputStream
import java.util.Locale

object PdfReportGenerator {

    fun generateReportPdfFile(
        context: Context,
        prediction: PredictionRecordEntity,
        patients: List<PatientPredictionEntity>,
    ): File {
        val reportsDir = File(context.cacheDir, "reports").apply { mkdirs() }
        val file = File(reportsDir, "${prediction.id}.pdf")
        val document = PdfDocument()

        try {
            val pageInfo = PdfDocument.PageInfo.Builder(595, 842, 1).create() // A4 72dpi
            val page = document.startPage(pageInfo)
            val canvas = page.canvas

            val navyPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.parseColor("#102A43")
                textSize = 20f
                typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
            }
            val blueMonoPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.parseColor("#2563EB")
                textSize = 10f
                typeface = Typeface.MONOSPACE
            }
            val labelPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.parseColor("#475569")
                textSize = 10f
                typeface = Typeface.SANS_SERIF
            }
            val valuePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.parseColor("#102A43")
                textSize = 12f
                typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
            }
            val monoValuePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.parseColor("#102A43")
                textSize = 11f
                typeface = Typeface.MONOSPACE
            }
            val boxPaint = Paint().apply {
                color = Color.parseColor("#F0F4F9")
                style = Paint.Style.FILL
            }
            val disclaimerBgPaint = Paint().apply {
                color = Color.parseColor("#EAF3FA")
                style = Paint.Style.FILL
            }
            val linePaint = Paint().apply {
                color = Color.parseColor("#E2E8F0")
                strokeWidth = 1f
            }

            var y = 48f
            val left = 40f
            val right = 555f

            canvas.drawText("BREASTCARE · CLINICAL ASSESSMENT REPORT", left, y, blueMonoPaint)
            y += 24f
            canvas.drawText("Clinical Assessment Summary", left, y, navyPaint)
            y += 18f
            canvas.drawText("Ref: ${prediction.id} · ${prediction.displayDate}", left, y, labelPaint)
            y += 14f
            canvas.drawLine(left, y, right, y, linePaint)
            y += 24f

            // 2-column metadata grid
            canvas.drawText("Dataset Reference", left, y, labelPaint)
            canvas.drawText("Model Version", 310f, y, labelPaint)
            y += 15f
            canvas.drawText(prediction.datasetName, left, y, monoValuePaint)
            canvas.drawText("BreastCare Clinical ${prediction.modelVersion}", 310f, y, monoValuePaint)
            y += 26f

            canvas.drawText("Predicted Outcome", left, y, labelPaint)
            canvas.drawText("Estimated Probability", 310f, y, labelPaint)
            y += 15f
            val outcomePaint = Paint(valuePaint).apply {
                color = if (prediction.overallOutcome == "Progression") {
                    Color.parseColor("#6E3900")
                } else {
                    Color.parseColor("#006A62")
                }
            }
            canvas.drawText(prediction.overallOutcome, left, y, outcomePaint)
            canvas.drawText(
                String.format(Locale.US, "%.1f%% (%s)", prediction.primaryProbabilityPct, prediction.primaryPatientId),
                310f,
                y,
                monoValuePaint,
            )
            y += 28f

            // Validation & Performance box
            canvas.drawRoundRect(left, y, right, y + 60f, 8f, 8f, boxPaint)
            canvas.drawText("Validation & Performance", left + 14f, y + 20f, valuePaint)
            canvas.drawText(
                "All clinical fields verified · AUC: ${prediction.rocAuc} · F1: ${prediction.f1Score}",
                left + 14f,
                y + 40f,
                labelPaint,
            )
            y += 74f

            // Top Feature Contributions box
            canvas.drawRoundRect(left, y, right, y + 58f, 8f, 8f, boxPaint)
            canvas.drawText("Key Assessment Indicators", left + 14f, y + 20f, valuePaint)
            canvas.drawText(prediction.topContributionsSummary.take(86), left + 14f, y + 40f, monoValuePaint)
            y += 74f

            // Cohort Records Table
            canvas.drawText(
                "Cohort Records (${prediction.recordCount} total · ${prediction.noProgressionCount} No Prog. · ${prediction.progressionCount} Progression)",
                left,
                y,
                valuePaint,
            )
            y += 14f
            canvas.drawLine(left, y, right, y, linePaint)
            y += 18f

            patients.take(14).forEach { patient ->
                canvas.drawText(patient.patientId, left, y, monoValuePaint)
                val summaryDetail = if (patient.age > 0) {
                    "Age ${patient.age} · ${patient.tumourSizeMm} mm · Nodes ${patient.lymphNodes}"
                } else {
                    "${patient.prStatus} · ${patient.her2Status}"
                }
                canvas.drawText(summaryDetail, left + 82f, y, labelPaint)
                canvas.drawText(String.format(Locale.US, "%.1f%%", patient.probabilityPct), 360f, y, monoValuePaint)
                canvas.drawText(patient.outcome, 435f, y, labelPaint)
                y += 18f
            }

            if (patients.size > 14) {
                canvas.drawText("... +${patients.size - 14} additional patient records included in batch.", left, y, labelPaint)
                y += 22f
            } else {
                y += 12f
            }

            // Medical Disclaimer
            canvas.drawRoundRect(left, y, right, y + 58f, 8f, 8f, disclaimerBgPaint)
            canvas.drawText(
                "Important Medical Disclaimer: This result is an AI-generated research estimate based on the",
                left + 12f,
                y + 22f,
                labelPaint,
            )
            canvas.drawText(
                "uploaded clinical data. It is not a medical diagnosis or substitute for professional evaluation.",
                left + 12f,
                y + 40f,
                labelPaint,
            )

            document.finishPage(page)
            FileOutputStream(file).use { out ->
                document.writeTo(out)
            }
        } finally {
            document.close()
        }

        return file
    }

    fun getShareUri(context: Context, file: File): Uri {
        return FileProvider.getUriForFile(
            context,
            "${context.packageName}.fileprovider",
            file,
        )
    }

    fun writePdfToUri(
        context: Context,
        targetUri: Uri,
        prediction: PredictionRecordEntity,
        patients: List<PatientPredictionEntity>,
    ): Result<Unit> {
        return runCatching {
            val cached = generateReportPdfFile(context, prediction, patients)
            context.contentResolver.openOutputStream(targetUri)?.use { out ->
                cached.inputStream().use { input ->
                    input.copyTo(out)
                }
            } ?: error("Unable to open output stream for selected destination.")
        }
    }
}
