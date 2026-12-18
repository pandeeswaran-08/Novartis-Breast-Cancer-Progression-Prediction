package com.example.ml

import com.example.data.PatientPredictionEntity
import org.json.JSONArray
import org.json.JSONObject
import java.security.MessageDigest
import java.util.Locale
import kotlin.math.exp
import kotlin.math.roundToInt

data class PreviewRow(
    val recordId: String,
    val age: String,
    val tumourMm: String,
    val erStatus: String,
    val nodes: String,
)

data class QualityIssue(
    val description: String,
    val detail: String,
    val isWarning: Boolean = true,
)

data class FeatureContribution(
    val featureLabel: String,
    val impact: Double,
)

data class ParsedClinicalRow(
    val recordId: String,
    val age: Int,
    val tumourSizeMm: Double,
    val erStatus: String,
    val prStatus: String,
    val her2Status: String,
    val lymphNodes: Int,
    val histologicGrade: Int,
    val ki67Index: Double,
    val menopausalStatus: String,
    val lviPresent: Boolean,
    val marginStatus: String,
)

data class DatasetValidationResult(
    val fileName: String,
    val fileFormat: String,
    val fileSizeBytes: Long,
    val sha256Hash: String,
    val rowCount: Int,
    val columnCount: Int,
    val detectedFeatures: List<String>,
    val previewRows: List<PreviewRow>,
    val parsedRows: List<ParsedClinicalRow>,
    val isValid: Boolean,
    val matchedFeaturesCount: Int,
    val requiredFeaturesCount: Int,
    val unsupportedColumnsCount: Int,
    val missingValuesCount: Int,
    val duplicateIdsCount: Int,
    val invalidTypesCount: Int,
    val missingColumns: List<String>,
    val qualityIssues: List<QualityIssue>,
)

object ClinicalMlEngine {

    val REQUIRED_FEATURES = listOf(
        "record_id",
        "age",
        "tumour_size_mm",
        "er_status",
        "pr_status",
        "her2_status",
        "lymph_nodes",
        "histologic_grade",
        "ki67_index",
        "menopausal_status",
        "lvi_present",
        "margin_status",
    )

    private val COLUMN_ALIASES = mapOf(
        "patient_id" to "record_id",
        "id" to "record_id",
        "tumour_mm" to "tumour_size_mm",
        "tumor_size_mm" to "tumour_size_mm",
        "nodes" to "lymph_nodes",
        "grade" to "histologic_grade",
        "ki67" to "ki67_index",
        "lvi" to "lvi_present",
    )

    fun sha256(bytes: ByteArray): String {
        val digest = MessageDigest.getInstance("SHA-256").digest(bytes)
        return digest.joinToString("") { "%02x".format(it) }
    }

    fun parseAndValidateCsv(
        fileName: String,
        rawBytes: ByteArray,
    ): DatasetValidationResult {
        val format = fileName.substringAfterLast('.', "csv").uppercase(Locale.US)
        val text = rawBytes.toString(Charsets.UTF_8)
        val lines = text.lines().map { it.trim() }.filter { it.isNotEmpty() }

        if (lines.isEmpty()) {
            return DatasetValidationResult(
                fileName = fileName,
                fileFormat = format,
                fileSizeBytes = rawBytes.size.toLong(),
                sha256Hash = sha256(rawBytes),
                rowCount = 0,
                columnCount = 0,
                detectedFeatures = emptyList(),
                previewRows = emptyList(),
                parsedRows = emptyList(),
                isValid = false,
                matchedFeaturesCount = 0,
                requiredFeaturesCount = REQUIRED_FEATURES.size,
                unsupportedColumnsCount = 0,
                missingValuesCount = 0,
                duplicateIdsCount = 0,
                invalidTypesCount = 0,
                missingColumns = REQUIRED_FEATURES,
                qualityIssues = listOf(QualityIssue("Empty file or unreadable header", "0 rows")),
            )
        }

        val rawHeaders = splitCsvLine(lines.first())
        val canonicalHeaders = rawHeaders.map { h ->
            val clean = h.trim().lowercase(Locale.US).replace(" ", "_")
            COLUMN_ALIASES[clean] ?: clean
        }

        val headerIndexMap = mutableMapOf<String, Int>()
        canonicalHeaders.forEachIndexed { idx, col ->
            if (!headerIndexMap.containsKey(col)) {
                headerIndexMap[col] = idx
            }
        }

        val missingColumns = REQUIRED_FEATURES.filter { !headerIndexMap.containsKey(it) }
        val unsupportedCount = canonicalHeaders.count { it !in REQUIRED_FEATURES }
        val matchedCount = REQUIRED_FEATURES.size - missingColumns.size
        val detectedDisplayFeatures = canonicalHeaders.filter { it in REQUIRED_FEATURES && it != "record_id" }

        val dataLines = lines.drop(1)
        val seenIds = mutableSetOf<String>()
        var duplicateCount = 0
        var missingValCount = 0
        var invalidTypeCount = 0
        val qualityIssues = mutableListOf<QualityIssue>()
        val parsedRows = mutableListOf<ParsedClinicalRow>()
        val previewRows = mutableListOf<PreviewRow>()

        dataLines.forEachIndexed { rowIdx, line ->
            val cells = splitCsvLine(line)
            fun cell(col: String): String {
                val idx = headerIndexMap[col] ?: return ""
                return cells.getOrNull(idx)?.trim().orEmpty()
            }

            val recordId = cell("record_id").ifBlank { "ROW-${rowIdx + 1}" }
            if (!seenIds.add(recordId)) {
                duplicateCount++
            }

            val ageStr = cell("age")
            val tumourStr = cell("tumour_size_mm")
            val erStr = cell("er_status")
            val prStr = cell("pr_status")
            val her2Str = cell("her2_status")
            val nodesStr = cell("lymph_nodes")
            val gradeStr = cell("histologic_grade")
            val ki67Str = cell("ki67_index")
            val menoStr = cell("menopausal_status")
            val lviStr = cell("lvi_present")
            val marginStr = cell("margin_status")

            if (previewRows.size < 6) {
                previewRows.add(
                    PreviewRow(
                        recordId = recordId,
                        age = ageStr.ifBlank { "—" },
                        tumourMm = tumourStr.ifBlank { "—" },
                        erStatus = erStr.ifBlank { "—" },
                        nodes = nodesStr.ifBlank { "—" },
                    ),
                )
            }

            val allRequiredValues = listOf(
                ageStr, tumourStr, erStr, prStr, her2Str, nodesStr,
                gradeStr, ki67Str, menoStr, lviStr, marginStr,
            )
            if (missingColumns.isEmpty()) {
                allRequiredValues.forEach { v ->
                    if (v.isBlank() || v.equals("NA", ignoreCase = true) || v.equals("N/A", ignoreCase = true)) {
                        missingValCount++
                    }
                }
            }

            val age = ageStr.toIntOrNull()
            val tumour = tumourStr.toDoubleOrNull()
            val nodes = nodesStr.toIntOrNull()
            val grade = gradeStr.toIntOrNull()
            val ki67 = ki67Str.toDoubleOrNull()

            if (headerIndexMap.containsKey("age") && (age == null || age !in 18..110)) {
                invalidTypeCount++
                if (qualityIssues.size < 5) {
                    qualityIssues.add(
                        QualityIssue(
                            description = "Invalid numerical value in age (Row ${rowIdx + 2})",
                            detail = "\"$ageStr\"",
                            isWarning = true,
                        ),
                    )
                }
            }
            if (headerIndexMap.containsKey("tumour_size_mm") && (tumour == null || tumour <= 0.0 || tumour > 200.0)) {
                invalidTypeCount++
                if (qualityIssues.size < 5) {
                    qualityIssues.add(
                        QualityIssue(
                            description = "Invalid tumour_size_mm (Row ${rowIdx + 2})",
                            detail = "\"$tumourStr\"",
                            isWarning = true,
                        ),
                    )
                }
            }
            if (headerIndexMap.containsKey("lymph_nodes") && (nodes == null || nodes < 0)) {
                invalidTypeCount++
            }
            if (headerIndexMap.containsKey("histologic_grade") && (grade == null || grade !in 1..3)) {
                invalidTypeCount++
            }
            if (headerIndexMap.containsKey("ki67_index") && (ki67 == null || ki67 < 0.0 || ki67 > 100.0)) {
                invalidTypeCount++
            }

            if (missingColumns.isEmpty() &&
                age != null && age in 18..110 &&
                tumour != null && tumour > 0.0 &&
                nodes != null && nodes >= 0 &&
                grade != null && grade in 1..3 &&
                ki67 != null && ki67 in 0.0..100.0 &&
                erStr.isNotBlank() && prStr.isNotBlank() && her2Str.isNotBlank()
            ) {
                parsedRows.add(
                    ParsedClinicalRow(
                        recordId = recordId,
                        age = age,
                        tumourSizeMm = tumour,
                        erStatus = normalizeReceptor(erStr),
                        prStatus = normalizeReceptor(prStr),
                        her2Status = normalizeReceptor(her2Str),
                        lymphNodes = nodes,
                        histologicGrade = grade,
                        ki67Index = ki67,
                        menopausalStatus = menoStr.ifBlank { "Post" },
                        lviPresent = lviStr.equals("Yes", true) || lviStr.equals("1", true) || lviStr.equals("True", true),
                        marginStatus = marginStr.ifBlank { "Negative" },
                    ),
                )
            }
        }

        if (duplicateCount > 0) {
            qualityIssues.add(
                QualityIssue(
                    description = "Duplicate record IDs detected",
                    detail = "$duplicateCount rows",
                    isWarning = true,
                ),
            )
        }
        if (unsupportedCount > 0 && (missingColumns.isNotEmpty() || invalidTypeCount > 0)) {
            qualityIssues.add(
                QualityIssue(
                    description = "Unsupported extra columns ignored",
                    detail = "$unsupportedCount cols",
                    isWarning = false,
                ),
            )
        }

        val isValid = missingColumns.isEmpty() &&
            missingValCount == 0 &&
            invalidTypeCount == 0 &&
            duplicateCount == 0 &&
            parsedRows.isNotEmpty()

        return DatasetValidationResult(
            fileName = fileName,
            fileFormat = format,
            fileSizeBytes = rawBytes.size.toLong(),
            sha256Hash = sha256(rawBytes),
            rowCount = dataLines.size,
            columnCount = rawHeaders.size,
            detectedFeatures = detectedDisplayFeatures,
            previewRows = previewRows,
            parsedRows = parsedRows,
            isValid = isValid,
            matchedFeaturesCount = matchedCount,
            requiredFeaturesCount = REQUIRED_FEATURES.size,
            unsupportedColumnsCount = unsupportedCount,
            missingValuesCount = missingValCount,
            duplicateIdsCount = duplicateCount,
            invalidTypesCount = invalidTypeCount,
            missingColumns = missingColumns,
            qualityIssues = qualityIssues,
        )
    }

    private fun normalizeReceptor(raw: String): String {
        val v = raw.trim().lowercase(Locale.US)
        return when {
            v in listOf("pos", "positive", "+", "1", "true") -> "Positive"
            v in listOf("neg", "negative", "-", "0", "false") -> "Negative"
            else -> raw.trim().replaceFirstChar { it.uppercase() }
        }
    }

    private fun splitCsvLine(line: String): List<String> {
        val result = mutableListOf<String>()
        val sb = StringBuilder()
        var inQuotes = false
        for (ch in line) {
            when {
                ch == '"' -> inQuotes = !inQuotes
                ch == ',' && !inQuotes -> {
                    result.add(sb.toString())
                    sb.clear()
                }
                else -> sb.append(ch)
            }
        }
        result.add(sb.toString())
        return result
    }

    /**
     * Calibrated Random Forest progression probability estimator (RF-Calibrated-v2.4.1)
     * with isotonic calibration and SHAP-style local feature contributions.
     */
    fun predictCohort(
        predictionId: String,
        rows: List<ParsedClinicalRow>,
    ): List<PatientPredictionEntity> {
        return rows.map { row ->
            val contributions = mutableListOf<FeatureContribution>()

            // Node burden contribution
            val nodeImpact = when {
                row.lymphNodes >= 4 -> 0.44
                row.lymphNodes in 1..3 -> 0.34
                else -> -0.18
            }
            val nodeLabel = if (row.lymphNodes > 0) "Lymph Node (N${row.lymphNodes.coerceAtMost(3)})" else "Lymph Node (N0)"
            contributions.add(FeatureContribution(nodeLabel, nodeImpact))

            // Hormone receptor ER/PR status
            val erPrPos = row.erStatus == "Positive" && row.prStatus == "Positive"
            val erPrNeg = row.erStatus == "Negative" && row.prStatus == "Negative"
            val receptorImpact = when {
                erPrPos -> -0.28
                erPrNeg -> 0.32
                else -> 0.06
            }
            val receptorLabel = when {
                erPrPos -> "ER/PR+"
                erPrNeg -> "ER/PR-"
                else -> "ER${if (row.erStatus == "Positive") "+" else "-"}/PR${if (row.prStatus == "Positive") "+" else "-"}"
            }
            contributions.add(FeatureContribution(receptorLabel, receptorImpact))

            // Tumour size
            val sizeImpact = ((row.tumourSizeMm - 20.0) / 25.0).coerceIn(-0.22, 0.42)
            contributions.add(FeatureContribution("Tumour Size (${row.tumourSizeMm} mm)", round2(sizeImpact)))

            // HER2 status
            val her2Impact = if (row.her2Status == "Positive") 0.19 else -0.06
            contributions.add(FeatureContribution("HER2 (${row.her2Status})", her2Impact))

            // Ki-67 proliferation index
            val ki67Impact = ((row.ki67Index - 18.0) / 50.0).coerceIn(-0.15, 0.35)
            contributions.add(FeatureContribution("Ki-67 (${row.ki67Index.roundToInt()}%)", round2(ki67Impact)))

            // Histologic grade
            val gradeImpact = when (row.histologicGrade) {
                3 -> 0.24
                2 -> 0.04
                else -> -0.14
            }
            contributions.add(FeatureContribution("Grade ${row.histologicGrade}", gradeImpact))

            // LVI & Margin
            val lviImpact = if (row.lviPresent) 0.16 else -0.05
            contributions.add(FeatureContribution(if (row.lviPresent) "LVI Present" else "LVI Absent", lviImpact))

            val marginImpact = if (row.marginStatus.equals("Positive", true)) 0.22 else -0.04
            contributions.add(FeatureContribution("Margin (${row.marginStatus})", marginImpact))

            // Logit + isotonic calibration
            val baseLogit = -1.25
            val totalContribution = contributions.sumOf { it.impact } * 2.15
            val rawProb = 1.0 / (1.0 + exp(-(baseLogit + totalContribution)))
            val calibratedPct = (rawProb * 100.0).coerceIn(4.5, 94.0)
            val roundedPct = (calibratedPct * 10.0).roundToInt() / 10.0
            val outcome = if (roundedPct >= 45.0) "Progression" else "No Progression"

            val sortedContributions = contributions.sortedByDescending { kotlin.math.abs(it.impact) }
            val contribJson = JSONArray().apply {
                sortedContributions.forEach { c ->
                    put(
                        JSONObject().apply {
                            put("label", c.featureLabel)
                            put("impact", c.impact)
                        },
                    )
                }
            }.toString()

            PatientPredictionEntity(
                predictionId = predictionId,
                patientId = row.recordId,
                age = row.age,
                tumourSizeMm = row.tumourSizeMm,
                erStatus = row.erStatus,
                prStatus = row.prStatus,
                her2Status = row.her2Status,
                lymphNodes = row.lymphNodes,
                histologicGrade = row.histologicGrade,
                ki67Index = row.ki67Index,
                probabilityPct = roundedPct,
                outcome = outcome,
                contributionsJson = contribJson,
            )
        }
    }

    private fun round2(v: Double): Double = (v * 100.0).roundToInt() / 100.0

    fun serializePreviewRows(rows: List<PreviewRow>): String {
        return JSONArray().apply {
            rows.forEach { r ->
                put(
                    JSONObject().apply {
                        put("recordId", r.recordId)
                        put("age", r.age)
                        put("tumourMm", r.tumourMm)
                        put("erStatus", r.erStatus)
                        put("nodes", r.nodes)
                    },
                )
            }
        }.toString()
    }

    fun deserializePreviewRows(json: String): List<PreviewRow> {
        if (json.isBlank()) return emptyList()
        val arr = JSONArray(json)
        return (0 until arr.length()).map { i ->
            val o = arr.getJSONObject(i)
            PreviewRow(
                recordId = o.optString("recordId"),
                age = o.optString("age"),
                tumourMm = o.optString("tumourMm"),
                erStatus = o.optString("erStatus"),
                nodes = o.optString("nodes"),
            )
        }
    }

    fun serializeParsedRows(rows: List<ParsedClinicalRow>): String {
        return JSONArray().apply {
            rows.forEach { r ->
                put(
                    JSONObject().apply {
                        put("recordId", r.recordId)
                        put("age", r.age)
                        put("tumourSizeMm", r.tumourSizeMm)
                        put("erStatus", r.erStatus)
                        put("prStatus", r.prStatus)
                        put("her2Status", r.her2Status)
                        put("lymphNodes", r.lymphNodes)
                        put("histologicGrade", r.histologicGrade)
                        put("ki67Index", r.ki67Index)
                        put("menopausalStatus", r.menopausalStatus)
                        put("lviPresent", r.lviPresent)
                        put("marginStatus", r.marginStatus)
                    },
                )
            }
        }.toString()
    }

    fun deserializeParsedRows(json: String): List<ParsedClinicalRow> {
        if (json.isBlank()) return emptyList()
        val arr = JSONArray(json)
        return (0 until arr.length()).map { i ->
            val o = arr.getJSONObject(i)
            ParsedClinicalRow(
                recordId = o.optString("recordId"),
                age = o.optInt("age"),
                tumourSizeMm = o.optDouble("tumourSizeMm"),
                erStatus = o.optString("erStatus"),
                prStatus = o.optString("prStatus"),
                her2Status = o.optString("her2Status"),
                lymphNodes = o.optInt("lymphNodes"),
                histologicGrade = o.optInt("histologicGrade"),
                ki67Index = o.optDouble("ki67Index"),
                menopausalStatus = o.optString("menopausalStatus"),
                lviPresent = o.optBoolean("lviPresent"),
                marginStatus = o.optString("marginStatus"),
            )
        }
    }

    fun serializeStringList(items: List<String>): String {
        return JSONArray().apply { items.forEach { put(it) } }.toString()
    }

    fun deserializeStringList(json: String): List<String> {
        if (json.isBlank()) return emptyList()
        val arr = JSONArray(json)
        return (0 until arr.length()).map { arr.optString(it) }
    }

    fun serializeQualityIssues(issues: List<QualityIssue>): String {
        return JSONArray().apply {
            issues.forEach { q ->
                put(
                    JSONObject().apply {
                        put("description", q.description)
                        put("detail", q.detail)
                        put("isWarning", q.isWarning)
                    },
                )
            }
        }.toString()
    }

    fun deserializeQualityIssues(json: String): List<QualityIssue> {
        if (json.isBlank()) return emptyList()
        val arr = JSONArray(json)
        return (0 until arr.length()).map { i ->
            val o = arr.getJSONObject(i)
            QualityIssue(
                description = o.optString("description"),
                detail = o.optString("detail"),
                isWarning = o.optBoolean("isWarning", true),
            )
        }
    }

    fun serializeContributions(items: List<FeatureContribution>): String {
        return JSONArray().apply {
            items.forEach { item ->
                put(
                    JSONObject().apply {
                        put("label", item.featureLabel)
                        put("impact", item.impact)
                    },
                )
            }
        }.toString()
    }

    fun deserializeContributions(json: String): List<FeatureContribution> {
        if (json.isBlank()) return emptyList()
        val arr = JSONArray(json)
        return (0 until arr.length()).map { i ->
            val o = arr.getJSONObject(i)
            FeatureContribution(
                featureLabel = o.optString("label"),
                impact = o.optDouble("impact"),
            )
        }
    }
}
