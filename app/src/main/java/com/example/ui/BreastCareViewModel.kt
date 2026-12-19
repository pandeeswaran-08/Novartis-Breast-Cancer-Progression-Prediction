package com.example.ui

import android.app.Application
import android.content.Context
import android.net.Uri
import android.provider.OpenableColumns
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.BuildConfig
import com.example.data.AppDatabase
import com.example.data.BreastCareRepository
import com.example.data.DatasetEntity
import com.example.data.PatientPredictionEntity
import com.example.data.PredictionRecordEntity
import com.example.data.RecentPdfDocument
import com.example.data.SampleDatasets
import com.example.data.SessionPreferences
import com.example.data.UserEntity
import com.example.network.BackendConnectionStatus
import com.example.pdf.PdfReportGenerator
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

enum class HistoryDateFilter(val label: String) {
    ALL("All Dates"),
    LAST_7_DAYS("Last 7 Days"),
    THIS_MONTH("This Month"),
}

enum class PredictionRunStatus {
    IDLE,
    PROCESSING,
    COMPLETED,
    FAILED,
}

data class UploadProgressUiState(
    val fileName: String = "",
    val fileSizeLabel: String = "",
    val progress: Float = 0f,
    val isUploading: Boolean = false,
    val isCompleted: Boolean = false,
)

@OptIn(ExperimentalCoroutinesApi::class)
class BreastCareViewModel(application: Application) : AndroidViewModel(application) {

    private val database = AppDatabase.getInstance(application)
    private val prefs = SessionPreferences(application)
    private val repository = BreastCareRepository(database.breastCareDao(), prefs)

    val isDarkMode: StateFlow<Boolean> = repository.darkModeFlow.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = false,
    )

    val activeUserId: StateFlow<Long?> = repository.activeUserIdFlow.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = null,
    )

    val recentPdfs: StateFlow<List<RecentPdfDocument>> = prefs.recentPdfsFlow.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = emptyList(),
    )

    fun addRecentPdf(doc: RecentPdfDocument) {
        viewModelScope.launch {
            prefs.addRecentPdf(doc)
        }
    }

    fun removeRecentPdf(uriString: String) {
        viewModelScope.launch {
            prefs.removeRecentPdf(uriString)
        }
    }

    fun clearSelectedDataset() {
        _selectedDatasetId.value = null
        _uploadProgress.value = null
    }

    private val _backendStatus = MutableStateFlow(
        BackendConnectionStatus(isChecking = true),
    )
    val backendStatus: StateFlow<BackendConnectionStatus> = _backendStatus.asStateFlow()

    private val _predictionRunStatus = MutableStateFlow(PredictionRunStatus.IDLE)
    val predictionRunStatus: StateFlow<PredictionRunStatus> = _predictionRunStatus.asStateFlow()

    val currentUser: StateFlow<UserEntity?> = activeUserId.flatMapLatest { uid ->
        if (uid == null) flowOf(null) else repository.observeUser(uid)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

    val datasets: StateFlow<List<DatasetEntity>> = activeUserId.flatMapLatest { uid ->
        if (uid == null) flowOf(emptyList()) else repository.observeDatasets(uid)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val predictions: StateFlow<List<PredictionRecordEntity>> = activeUserId.flatMapLatest { uid ->
        if (uid == null) flowOf(emptyList()) else repository.observePredictions(uid)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    private val _historySearch = MutableStateFlow("")
    val historySearch: StateFlow<String> = _historySearch.asStateFlow()

    private val _historyDateFilter = MutableStateFlow(HistoryDateFilter.ALL)
    val historyDateFilter: StateFlow<HistoryDateFilter> = _historyDateFilter.asStateFlow()

    val filteredPredictions: StateFlow<List<PredictionRecordEntity>> = combine(
        predictions,
        _historySearch,
        _historyDateFilter,
    ) { list, query, filter ->
        val now = System.currentTimeMillis()
        val q = query.trim().lowercase()
        list.filter { item ->
            val matchesQuery = q.isBlank() ||
                item.id.lowercase().contains(q) ||
                item.datasetName.lowercase().contains(q) ||
                item.overallOutcome.lowercase().contains(q)
            val matchesDate = when (filter) {
                HistoryDateFilter.ALL -> true
                HistoryDateFilter.LAST_7_DAYS -> (now - item.createdAt) <= 7L * 86_400_000L
                HistoryDateFilter.THIS_MONTH -> (now - item.createdAt) <= 30L * 86_400_000L
            }
            matchesQuery && matchesDate
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    private val _selectedDatasetId = MutableStateFlow<String?>(null)
    val selectedDataset: StateFlow<DatasetEntity?> = combine(
        _selectedDatasetId,
        datasets,
    ) { selectedId, list ->
        if (selectedId != null) {
            list.firstOrNull { it.id == selectedId } ?: list.firstOrNull()
        } else {
            list.firstOrNull()
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

    private val _selectedPredictionId = MutableStateFlow<String?>(null)
    val activePrediction: StateFlow<PredictionRecordEntity?> = combine(
        _selectedPredictionId,
        predictions,
    ) { selectedId, list ->
        if (selectedId != null) {
            list.firstOrNull { it.id == selectedId } ?: list.firstOrNull()
        } else {
            list.firstOrNull()
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

    val activePredictionPatients: StateFlow<List<PatientPredictionEntity>> = activePrediction.flatMapLatest { pred ->
        if (pred == null) flowOf(emptyList()) else repository.observePatients(pred.id)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    private val _uploadProgress = MutableStateFlow<UploadProgressUiState?>(null)
    val uploadProgress: StateFlow<UploadProgressUiState?> = _uploadProgress.asStateFlow()

    private val _statusMessage = MutableStateFlow<String?>(null)
    val statusMessage: StateFlow<String?> = _statusMessage.asStateFlow()

    private val _isRunningInference = MutableStateFlow(false)
    val isRunningInference: StateFlow<Boolean> = _isRunningInference.asStateFlow()

    private val _isSeedCheckComplete = MutableStateFlow(false)
    val isSeedCheckComplete: StateFlow<Boolean> = _isSeedCheckComplete.asStateFlow()

    init {
        viewModelScope.launch {
            repository.ensureSeeded()
            _isSeedCheckComplete.value = true
        }
        refreshBackendStatus()
    }

    fun refreshBackendStatus() {
        if (_backendStatus.value.isChecking && _backendStatus.value.isConnected) return
        viewModelScope.launch {
            _backendStatus.value = _backendStatus.value.copy(isChecking = true, errorMessage = null)
            val status = withContext(Dispatchers.IO) {
                repository.checkBackendStatus()
            }
            _backendStatus.value = status
        }
    }

    fun observeDatasetById(datasetId: String): Flow<DatasetEntity?> = repository.observeDataset(datasetId)
    fun observePredictionById(predictionId: String): Flow<PredictionRecordEntity?> = repository.observePrediction(predictionId)
    fun observePatientsByPredictionId(predictionId: String): Flow<List<PatientPredictionEntity>> =
        repository.observePatients(predictionId)

    fun toggleDarkMode() {
        viewModelScope.launch {
            repository.setDarkMode(!isDarkMode.value)
        }
    }

    fun setDarkMode(enabled: Boolean) {
        viewModelScope.launch {
            repository.setDarkMode(enabled)
        }
    }

    fun updateHistorySearch(query: String) {
        _historySearch.value = query
    }

    fun updateHistoryFilter(filter: HistoryDateFilter) {
        _historyDateFilter.value = filter
    }

    fun selectPrediction(predictionId: String) {
        _selectedPredictionId.value = predictionId
    }

    fun selectDataset(datasetId: String) {
        _selectedDatasetId.value = datasetId
    }

    fun clearStatusMessage() {
        _statusMessage.value = null
    }

    fun cancelUpload() {
        _uploadProgress.value = null
    }

    fun ingestSampleDataset(useInvalidSample: Boolean, onDone: (DatasetEntity) -> Unit) {
        val uid = activeUserId.value ?: return
        val fileName = if (useInvalidSample) "wdbc_invalid_sample.csv" else "wdbc_sample_dataset.csv"
        val rawBytes = if (useInvalidSample) {
            SampleDatasets.WDBC_INVALID_CSV.toByteArray()
        } else {
            SampleDatasets.WDBC_SAMPLE_CSV.toByteArray()
        }
        ingestBytes(uid, fileName, rawBytes, onDone)
    }

    fun ingestFromUri(context: Context, uri: Uri, onDone: (DatasetEntity) -> Unit) {
        if (_uploadProgress.value?.isUploading == true) return
        val uid = activeUserId.value ?: return
        viewModelScope.launch {
            val rawName = resolveFileName(context, uri) ?: "clinical_dataset"
            val mimeType = context.contentResolver.getType(uri).orEmpty().lowercase()
            val fileName = ensureSupportedExtension(rawName, mimeType)
            val bytesResult = withContext(Dispatchers.IO) {
                runCatching {
                    context.contentResolver.openInputStream(uri)?.use { it.readBytes() }
                        ?: error("Unable to read selected file.")
                }
            }
            bytesResult.onSuccess { bytes ->
                if (bytes.size > 10 * 1024 * 1024) {
                    _statusMessage.value = "File exceeds the 10 MB limit."
                    return@onSuccess
                }
                if (bytes.isEmpty()) {
                    _statusMessage.value = "Selected file is empty."
                    return@onSuccess
                }
                ingestBytes(uid, fileName, bytes, onDone)
            }.onFailure { err ->
                _statusMessage.value = err.message ?: "Failed to read file."
            }
        }
    }

    private fun ensureSupportedExtension(name: String, mimeType: String): String {
        val lower = name.lowercase()
        if (lower.endsWith(".csv") || lower.endsWith(".xlsx") || lower.endsWith(".xls") || lower.endsWith(".json")) {
            return name
        }
        val inferredExt = when {
            mimeType.contains("json") -> ".json"
            mimeType.contains("spreadsheetml") -> ".xlsx"
            mimeType.contains("ms-excel") -> ".xls"
            mimeType.contains("csv") || mimeType.contains("text/plain") -> ".csv"
            else -> ".csv"
        }
        return "$name$inferredExt"
    }

    private fun ingestBytes(
        userId: Long,
        fileName: String,
        bytes: ByteArray,
        onDone: (DatasetEntity) -> Unit,
    ) {
        viewModelScope.launch {
            val sizeLabel = formatBytes(bytes.size.toLong())
            _uploadProgress.value = UploadProgressUiState(
                fileName = fileName,
                fileSizeLabel = sizeLabel,
                progress = 0.05f,
                isUploading = true,
                isCompleted = false,
            )
            val entity = withContext(Dispatchers.IO) {
                repository.ingestDataset(userId, fileName, bytes) { ratio ->
                    _uploadProgress.value = _uploadProgress.value?.copy(
                        progress = ratio.coerceIn(0.05f, 0.95f),
                    )
                }
            }
            if (_uploadProgress.value == null) return@launch
            _uploadProgress.value = UploadProgressUiState(
                fileName = fileName,
                fileSizeLabel = sizeLabel,
                progress = 1.0f,
                isUploading = false,
                isCompleted = true,
            )
            _selectedDatasetId.value = entity.id
            onDone(entity)
        }
    }

    fun runPrediction(datasetId: String, onSuccess: (PredictionRecordEntity) -> Unit) {
        if (_isRunningInference.value) return
        val uid = activeUserId.value ?: return
        viewModelScope.launch {
            _isRunningInference.value = true
            _predictionRunStatus.value = PredictionRunStatus.PROCESSING
            val result = withContext(Dispatchers.IO) {
                repository.runPredictionForDataset(uid, datasetId)
            }
            _isRunningInference.value = false
            result.onSuccess { pred ->
                _predictionRunStatus.value = PredictionRunStatus.COMPLETED
                _selectedPredictionId.value = pred.id
                onSuccess(pred)
            }.onFailure { err ->
                _predictionRunStatus.value = PredictionRunStatus.FAILED
                _statusMessage.value = err.message ?: "Assessment could not be completed."
            }
        }
    }

    fun deletePrediction(predictionId: String) {
        viewModelScope.launch {
            repository.deletePrediction(predictionId)
            _statusMessage.value = "Prediction $predictionId deleted."
        }
    }

    fun deleteAllDatasets() {
        val uid = activeUserId.value ?: return
        viewModelScope.launch {
            repository.deleteAllDatasetsForUser(uid)
            _selectedDatasetId.value = null
            _uploadProgress.value = null
            _statusMessage.value = "All uploaded datasets removed."
        }
    }

    fun deleteAllPredictions() {
        val uid = activeUserId.value ?: return
        viewModelScope.launch {
            repository.deleteAllPredictionsForUser(uid)
            _selectedPredictionId.value = null
            _statusMessage.value = "Prediction history cleared."
        }
    }

    fun login(email: String, password: String, onResult: (Result<UserEntity>) -> Unit) {
        viewModelScope.launch {
            val res = repository.login(email, password)
            onResult(res)
        }
    }

    fun register(
        fullName: String,
        email: String,
        password: String,
        consentAccepted: Boolean,
        onResult: (Result<UserEntity>) -> Unit,
    ) {
        viewModelScope.launch {
            val res = repository.register(fullName, email, password, consentAccepted)
            onResult(res)
        }
    }

    fun requestPasswordRecovery(email: String, onResult: (Boolean) -> Unit) {
        viewModelScope.launch {
            val ok = repository.requestPasswordRecovery(email)
            onResult(ok)
        }
    }

    fun updateProfile(fullName: String, email: String, onResult: (Result<Unit>) -> Unit) {
        val uid = activeUserId.value ?: return
        viewModelScope.launch {
            val res = repository.updateProfile(uid, fullName, email)
            onResult(res)
        }
    }

    fun changePassword(currentPassword: String, newPassword: String, onResult: (Result<Unit>) -> Unit) {
        val uid = activeUserId.value ?: return
        viewModelScope.launch {
            val res = repository.changePassword(uid, currentPassword, newPassword)
            onResult(res)
        }
    }

    fun logout() {
        viewModelScope.launch {
            repository.logout()
        }
    }

    fun deleteAccount() {
        val uid = activeUserId.value ?: return
        viewModelScope.launch {
            repository.deleteAccount(uid)
            _statusMessage.value = "Account and all local records permanently deleted."
        }
    }

    fun exportPdfToUri(
        context: Context,
        targetUri: Uri,
        prediction: PredictionRecordEntity,
        patients: List<PatientPredictionEntity>,
    ) {
        viewModelScope.launch {
            val res = withContext(Dispatchers.IO) {
                PdfReportGenerator.writePdfToUri(context, targetUri, prediction, patients)
            }
            res.onSuccess {
                _statusMessage.value = "PDF saved: ${prediction.id}.pdf"
            }.onFailure { err ->
                _statusMessage.value = err.message ?: "Failed to save PDF."
            }
        }
    }

    fun prepareSharePdfUri(
        context: Context,
        prediction: PredictionRecordEntity,
        patients: List<PatientPredictionEntity>,
        onReady: (Uri) -> Unit,
    ) {
        viewModelScope.launch {
            val uri = withContext(Dispatchers.IO) {
                val file = PdfReportGenerator.generateReportPdfFile(context, prediction, patients)
                PdfReportGenerator.getShareUri(context, file)
            }
            onReady(uri)
        }
    }

    private fun resolveFileName(context: Context, uri: Uri): String? {
        return context.contentResolver.query(uri, null, null, null, null)?.use { cursor ->
            val idx = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
            if (idx >= 0 && cursor.moveToFirst()) cursor.getString(idx) else null
        }
    }

    companion object {
        fun formatBytes(bytes: Long): String {
            return when {
                bytes >= 1024 * 1024 -> String.format("%.1f MB", bytes / (1024.0 * 1024.0))
                bytes >= 1024 -> String.format("%.1f KB", bytes / 1024.0)
                else -> "$bytes B"
            }
        }
    }
}
