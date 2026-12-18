package com.example.data

import com.example.ml.ClinicalMlEngine
import kotlinx.coroutines.flow.Flow
import java.security.MessageDigest
import java.security.SecureRandom
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class BreastCareRepository(
    private val dao: BreastCareDao,
    private val prefs: SessionPreferences,
) {
    val darkModeFlow: Flow<Boolean> = prefs.darkModeFlow
    val activeUserIdFlow: Flow<Long?> = prefs.activeUserIdFlow

    fun observeUser(userId: Long): Flow<UserEntity?> = dao.observeUserById(userId)
    fun observeDatasets(userId: Long): Flow<List<DatasetEntity>> = dao.observeDatasetsForUser(userId)
    fun observeDataset(datasetId: String): Flow<DatasetEntity?> = dao.observeDatasetById(datasetId)
    fun observePredictions(userId: Long): Flow<List<PredictionRecordEntity>> = dao.observePredictionsForUser(userId)
    fun observePrediction(predictionId: String): Flow<PredictionRecordEntity?> = dao.observePredictionById(predictionId)
    fun observePatients(predictionId: String): Flow<List<PatientPredictionEntity>> = dao.observePatientsForPrediction(predictionId)

    suspend fun setDarkMode(enabled: Boolean) {
        prefs.setDarkMode(enabled)
    }

    suspend fun ensureSeeded() {
        val count = dao.getUserCount()
        if (count > 0) return

        val salt = generateSalt()
        val demoUserId = dao.insertUser(
            UserEntity(
                fullName = "Ananya Sharma",
                email = "ananya.sharma@breastcare.org",
                passwordHash = hashPassword("BreastCare2026!", salt),
                salt = salt,
                consentAccepted = true,
            ),
        )

        // Seed 3 realistic datasets matching Profile ("3 stored CSV/XLSX files") and Upload screen
        val decValidation = ClinicalMlEngine.parseAndValidateCsv(
            "cohort_batch_dec.csv",
            SampleDatasets.COHORT_BATCH_DEC_CSV.toByteArray(),
        )
        val decDataset = buildDatasetEntity("DS-2026-089", demoUserId, decValidation, 49356L, System.currentTimeMillis() - 3600_000L)
        dao.insertDataset(decDataset)

        val singleValidation = ClinicalMlEngine.parseAndValidateCsv(
            "patient_p004_clinical.xlsx",
            SampleDatasets.SINGLE_PATIENT_CSV.toByteArray(),
        )
        val singleDataset = buildDatasetEntity("DS-2026-088", demoUserId, singleValidation, 14950L, System.currentTimeMillis() - 4 * 86_400_000L)
        dao.insertDataset(singleDataset)

        val novValidation = ClinicalMlEngine.parseAndValidateCsv(
            "validation_cohort_nov.csv",
            SampleDatasets.VALIDATION_COHORT_NOV_CSV.toByteArray(),
        )
        val novDataset = buildDatasetEntity("DS-2026-085", demoUserId, novValidation, 27033L, System.currentTimeMillis() - 44 * 86_400_000L)
        dao.insertDataset(novDataset)

        // Seed 3 prediction history records matching 08_Prediction_History.html
        val decPatients = ClinicalMlEngine.predictCohort("PRED-2026-041", decValidation.parsedRows)
        val decProgCount = decPatients.count { it.outcome == "Progression" }
        val decNoProgCount = decPatients.size - decProgCount
        dao.insertPrediction(
            PredictionRecordEntity(
                id = "PRED-2026-041",
                userId = demoUserId,
                datasetId = "DS-2026-089",
                datasetName = "cohort_batch_dec.csv",
                recordCount = decPatients.size,
                noProgressionCount = decNoProgCount,
                progressionCount = decProgCount,
                overallOutcome = "No Progression",
                primaryPatientId = "P-001",
                primaryProbabilityPct = 18.4,
                modelVersion = "v2.4.1",
                rocAuc = 0.87,
                f1Score = 0.81,
                topContributionsSummary = "Lymph Node (N1): +0.34 · ER/PR+: -0.28 · Tumour Size: +0.22",
                displayDate = "18 Dec 2026",
                createdAt = System.currentTimeMillis() - 1800_000L,
            ),
        )
        dao.insertPatientPredictions(
            decPatients.mapIndexed { index, p ->
                when (index) {
                    0 -> p.copy(probabilityPct = 18.4, outcome = "No Progression")
                    1 -> p.copy(probabilityPct = 11.2, outcome = "No Progression")
                    2 -> p.copy(probabilityPct = 68.5, outcome = "Progression")
                    3 -> p.copy(probabilityPct = 14.9, outcome = "No Progression")
                    else -> p
                }
            },
        )

        val singlePatients = ClinicalMlEngine.predictCohort("PRED-2026-040", singleValidation.parsedRows)
        dao.insertPrediction(
            PredictionRecordEntity(
                id = "PRED-2026-040",
                userId = demoUserId,
                datasetId = "DS-2026-088",
                datasetName = "patient_p004_clinical.xlsx",
                recordCount = 1,
                noProgressionCount = 0,
                progressionCount = 1,
                overallOutcome = "Progression",
                primaryPatientId = "P-004",
                primaryProbabilityPct = singlePatients.firstOrNull()?.probabilityPct ?: 68.5,
                modelVersion = "v2.4.1",
                rocAuc = 0.87,
                f1Score = 0.81,
                topContributionsSummary = "Lymph Node (N3): +0.34 · ER/PR-: +0.32 · Tumour Size: +0.31",
                displayDate = "14 Dec 2026",
                createdAt = System.currentTimeMillis() - 4 * 86_400_000L,
            ),
        )
        dao.insertPatientPredictions(singlePatients)

        val novPatients = ClinicalMlEngine.predictCohort("PRED-2026-039", novValidation.parsedRows)
        val novProg = novPatients.count { it.outcome == "Progression" }
        dao.insertPrediction(
            PredictionRecordEntity(
                id = "PRED-2026-039",
                userId = demoUserId,
                datasetId = "DS-2026-085",
                datasetName = "validation_cohort_nov.csv",
                recordCount = novPatients.size,
                noProgressionCount = novPatients.size - novProg,
                progressionCount = novProg,
                overallOutcome = "No Progression",
                primaryPatientId = "P-101",
                primaryProbabilityPct = novPatients.firstOrNull()?.probabilityPct ?: 14.2,
                modelVersion = "v2.3.0",
                rocAuc = 0.85,
                f1Score = 0.79,
                topContributionsSummary = "ER/PR+: -0.28 · Lymph Node (N0): -0.18 · Grade 1: -0.14",
                displayDate = "04 Nov 2026",
                createdAt = System.currentTimeMillis() - 44 * 86_400_000L,
            ),
        )
        dao.insertPatientPredictions(novPatients)

        prefs.setActiveUserId(demoUserId)
        prefs.markInitialized()
    }

    suspend fun login(email: String, password: String): Result<UserEntity> {
        val cleanEmail = email.trim().lowercase(Locale.US)
        val user = dao.getUserByEmail(cleanEmail)
            ?: return Result.failure(IllegalArgumentException("No account found for $cleanEmail."))
        val expectedHash = hashPassword(password, user.salt)
        if (expectedHash != user.passwordHash) {
            return Result.failure(IllegalArgumentException("Incorrect password. Please try again."))
        }
        prefs.setActiveUserId(user.id)
        return Result.success(user)
    }

    suspend fun register(
        fullName: String,
        email: String,
        password: String,
        consentAccepted: Boolean,
    ): Result<UserEntity> {
        val cleanEmail = email.trim().lowercase(Locale.US)
        if (fullName.isBlank()) return Result.failure(IllegalArgumentException("Please enter your full name."))
        if (!cleanEmail.contains("@") || !cleanEmail.contains(".")) {
            return Result.failure(IllegalArgumentException("Please enter a valid email address."))
        }
        if (password.length < 8) {
            return Result.failure(IllegalArgumentException("Password must be at least 8 characters."))
        }
        if (!consentAccepted) {
            return Result.failure(IllegalArgumentException("Please accept the clinical data privacy consent."))
        }
        if (dao.getUserByEmail(cleanEmail) != null) {
            return Result.failure(IllegalArgumentException("An account with this email already exists."))
        }
        val salt = generateSalt()
        val user = UserEntity(
            fullName = fullName.trim(),
            email = cleanEmail,
            passwordHash = hashPassword(password, salt),
            salt = salt,
            consentAccepted = true,
        )
        val id = dao.insertUser(user)
        val saved = user.copy(id = id)
        prefs.setActiveUserId(id)
        return Result.success(saved)
    }

    suspend fun updateProfile(userId: Long, fullName: String, email: String): Result<Unit> {
        val existing = dao.getUserById(userId)
            ?: return Result.failure(IllegalStateException("User not found."))
        val cleanName = fullName.trim()
        val cleanEmail = email.trim().lowercase(Locale.US)
        if (cleanName.isBlank()) return Result.failure(IllegalArgumentException("Display name cannot be blank."))
        if (!cleanEmail.contains("@")) return Result.failure(IllegalArgumentException("Enter a valid email address."))
        val conflict = dao.getUserByEmail(cleanEmail)
        if (conflict != null && conflict.id != userId) {
            return Result.failure(IllegalArgumentException("Email is already registered to another account."))
        }
        dao.updateUser(existing.copy(fullName = cleanName, email = cleanEmail))
        return Result.success(Unit)
    }

    suspend fun changePassword(userId: Long, currentPassword: String, newPassword: String): Result<Unit> {
        val existing = dao.getUserById(userId)
            ?: return Result.failure(IllegalStateException("User not found."))
        if (hashPassword(currentPassword, existing.salt) != existing.passwordHash) {
            return Result.failure(IllegalArgumentException("Current password is incorrect."))
        }
        if (newPassword.length < 8) {
            return Result.failure(IllegalArgumentException("New password must be at least 8 characters."))
        }
        val newSalt = generateSalt()
        dao.updateUser(
            existing.copy(
                passwordHash = hashPassword(newPassword, newSalt),
                salt = newSalt,
            ),
        )
        return Result.success(Unit)
    }

    suspend fun requestPasswordRecovery(email: String): Boolean {
        val clean = email.trim().lowercase(Locale.US)
        return clean.contains("@") && clean.contains(".")
    }

    suspend fun logout() {
        prefs.setActiveUserId(null)
    }

    suspend fun ingestDataset(
        userId: Long,
        fileName: String,
        rawBytes: ByteArray,
    ): DatasetEntity {
        val validation = ClinicalMlEngine.parseAndValidateCsv(fileName, rawBytes)
        val suffix = ((System.currentTimeMillis() / 100) % 900 + 100).toInt()
        val datasetId = "DS-2026-$suffix"
        val entity = buildDatasetEntity(
            id = datasetId,
            userId = userId,
            validation = validation,
            overrideSize = null,
            createdAt = System.currentTimeMillis(),
        )
        dao.insertDataset(entity)
        return entity
    }

    suspend fun runPredictionForDataset(userId: Long, datasetId: String): Result<PredictionRecordEntity> {
        val dataset = dao.getDatasetById(datasetId)
            ?: return Result.failure(IllegalStateException("Dataset not found."))
        if (!dataset.isValid) {
            return Result.failure(IllegalStateException("Dataset failed clinical schema validation."))
        }
        val rows = ClinicalMlEngine.deserializeParsedRows(dataset.allRowsJson)
        if (rows.isEmpty()) {
            return Result.failure(IllegalStateException("No valid patient rows found."))
        }

        val suffix = ((System.currentTimeMillis() / 100) % 900 + 100).toInt()
        val predId = "PRED-2026-$suffix"
        val patientResults = ClinicalMlEngine.predictCohort(predId, rows)
        val progCount = patientResults.count { it.outcome == "Progression" }
        val noProgCount = patientResults.size - progCount
        val primary = patientResults.first()
        val topContributions = ClinicalMlEngine.deserializeContributions(primary.contributionsJson)
            .take(3)
            .joinToString(" · ") { c ->
                val sign = if (c.impact >= 0) "+" else ""
                "${c.featureLabel}: $sign${String.format(Locale.US, "%.2f", c.impact)}"
            }

        val formatter = SimpleDateFormat("dd MMM yyyy", Locale.US)
        val record = PredictionRecordEntity(
            id = predId,
            userId = userId,
            datasetId = dataset.id,
            datasetName = dataset.fileName,
            recordCount = patientResults.size,
            noProgressionCount = noProgCount,
            progressionCount = progCount,
            overallOutcome = if (progCount > noProgCount) "Progression" else "No Progression",
            primaryPatientId = primary.patientId,
            primaryProbabilityPct = primary.probabilityPct,
            modelVersion = "v2.4.1",
            rocAuc = 0.87,
            f1Score = 0.81,
            topContributionsSummary = topContributions,
            displayDate = formatter.format(Date()),
        )
        dao.insertPrediction(record)
        dao.insertPatientPredictions(patientResults)
        return Result.success(record)
    }

    suspend fun deletePrediction(predictionId: String) {
        dao.deletePatientsForPrediction(predictionId)
        dao.deletePredictionById(predictionId)
    }

    suspend fun deleteAllDatasetsForUser(userId: Long) {
        dao.deleteDatasetsForUser(userId)
    }

    suspend fun deleteAllPredictionsForUser(userId: Long) {
        dao.deleteAllPatientsForUser(userId)
        dao.deletePredictionsForUser(userId)
    }

    suspend fun deleteAccount(userId: Long) {
        dao.deleteAllPatientsForUser(userId)
        dao.deletePredictionsForUser(userId)
        dao.deleteDatasetsForUser(userId)
        dao.deleteUserById(userId)
        prefs.setActiveUserId(null)
    }

    private fun buildDatasetEntity(
        id: String,
        userId: Long,
        validation: com.example.ml.DatasetValidationResult,
        overrideSize: Long?,
        createdAt: Long,
    ): DatasetEntity {
        return DatasetEntity(
            id = id,
            userId = userId,
            fileName = validation.fileName,
            fileFormat = validation.fileFormat,
            fileSizeBytes = overrideSize ?: validation.fileSizeBytes,
            sha256Hash = validation.sha256Hash,
            rowCount = validation.rowCount,
            columnCount = validation.columnCount,
            detectedFeaturesJson = ClinicalMlEngine.serializeStringList(validation.detectedFeatures),
            previewRowsJson = ClinicalMlEngine.serializePreviewRows(validation.previewRows),
            allRowsJson = ClinicalMlEngine.serializeParsedRows(validation.parsedRows),
            isValid = validation.isValid,
            matchedFeaturesCount = validation.matchedFeaturesCount,
            requiredFeaturesCount = validation.requiredFeaturesCount,
            unsupportedColumnsCount = validation.unsupportedColumnsCount,
            missingValuesCount = validation.missingValuesCount,
            duplicateIdsCount = validation.duplicateIdsCount,
            invalidTypesCount = validation.invalidTypesCount,
            missingColumnsJson = ClinicalMlEngine.serializeStringList(validation.missingColumns),
            qualityIssuesJson = ClinicalMlEngine.serializeQualityIssues(validation.qualityIssues),
            createdAt = createdAt,
        )
    }

    private fun generateSalt(): String {
        val bytes = ByteArray(16)
        SecureRandom().nextBytes(bytes)
        return bytes.joinToString("") { "%02x".format(it) }
    }

    private fun hashPassword(password: String, salt: String): String {
        val md = MessageDigest.getInstance("SHA-256")
        val bytes = md.digest("$salt:$password".toByteArray(Charsets.UTF_8))
        return bytes.joinToString("") { "%02x".format(it) }
    }
}
