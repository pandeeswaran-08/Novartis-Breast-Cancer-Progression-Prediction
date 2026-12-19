package com.example.ui.screens

import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Color as AndroidColor
import android.graphics.pdf.PdfRenderer
import android.net.Uri
import android.os.ParcelFileDescriptor
import android.provider.OpenableColumns
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material.icons.filled.Fullscreen
import androidx.compose.material.icons.filled.FullscreenExit
import androidx.compose.material.icons.filled.PictureAsPdf
import androidx.compose.material.icons.filled.TextSnippet
import androidx.compose.material.icons.filled.UploadFile
import androidx.compose.material.icons.filled.ZoomIn
import androidx.compose.material.icons.filled.ZoomOut
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.RecentPdfDocument
import com.example.pdf.PdfTextExtractionResult
import com.example.pdf.PdfTextExtractor
import com.example.ui.BreastCareViewModel
import com.example.ui.components.BreastCareTopBar
import com.example.ui.components.ClinicalCard
import com.example.ui.theme.LocalClinicalColors
import com.example.ui.theme.MonoSmallStyle
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

@Composable
fun PdfReaderScreen(
    recentPdfs: List<RecentPdfDocument>,
    isDarkMode: Boolean,
    onToggleDarkMode: () -> Unit,
    onBack: () -> Unit,
    onDocumentOpened: (RecentPdfDocument) -> Unit,
    onRemoveRecent: (String) -> Unit,
) {
    BackHandler(onBack = onBack)
    val context = LocalContext.current
    val clinical = LocalClinicalColors.current

    var activeUri by remember { mutableStateOf<Uri?>(null) }
    var activeName by remember { mutableStateOf("") }
    var activeSize by remember { mutableStateOf(0L) }
    var isFullScreen by remember { mutableStateOf(false) }
    var showTextView by remember { mutableStateOf(false) }

    var currentPage by remember { mutableIntStateOf(0) }
    var pageCount by remember { mutableIntStateOf(0) }
    var zoomScale by remember { mutableFloatStateOf(1.0f) }

    var isLoading by remember { mutableStateOf(false) }
    var errorMessage by remember { mutableStateOf<String?>(null) }
    var renderedBitmap by remember { mutableStateOf<Bitmap?>(null) }
    var textResult by remember { mutableStateOf<PdfTextExtractionResult?>(null) }

    var fileDescriptor by remember { mutableStateOf<ParcelFileDescriptor?>(null) }
    var pdfRenderer by remember { mutableStateOf<PdfRenderer?>(null) }

    fun closeRendererResources() {
        runCatching { pdfRenderer?.close() }
        runCatching { fileDescriptor?.close() }
        pdfRenderer = null
        fileDescriptor = null
        renderedBitmap = null
        pageCount = 0
        currentPage = 0
    }

    DisposableEffect(Unit) {
        onDispose {
            closeRendererResources()
        }
    }

    fun openPdfUri(uri: Uri) {
        runCatching {
            context.contentResolver.takePersistableUriPermission(
                uri,
                Intent.FLAG_GRANT_READ_URI_PERMISSION,
            )
        }
        val (name, size) = queryPdfMeta(context, uri)
        activeUri = uri
        activeName = name
        activeSize = size
        currentPage = 0
        zoomScale = 1.0f
        showTextView = false
        errorMessage = null
        textResult = null
        onDocumentOpened(
            RecentPdfDocument(
                uriString = uri.toString(),
                fileName = name,
                fileSizeBytes = size,
                openedAt = System.currentTimeMillis(),
            ),
        )
    }

    val pdfPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument(),
    ) { uri ->
        if (uri != null) {
            openPdfUri(uri)
        }
    }

    // Open PdfRenderer and extract text when activeUri changes
    LaunchedEffect(activeUri) {
        val uri = activeUri ?: return@LaunchedEffect
        closeRendererResources()
        isLoading = true
        errorMessage = null

        val openResult = withContext(Dispatchers.IO) {
            runCatching {
                val pfd = context.contentResolver.openFileDescriptor(uri, "r")
                    ?: error("Unable to open PDF document.")
                val renderer = PdfRenderer(pfd)
                val bytes = context.contentResolver.openInputStream(uri)?.use { it.readBytes() }
                val extracted = if (bytes != null) PdfTextExtractor.extractText(bytes) else null
                Triple(pfd, renderer, extracted)
            }
        }

        openResult.onSuccess { (pfd, renderer, extracted) ->
            fileDescriptor = pfd
            pdfRenderer = renderer
            pageCount = renderer.pageCount
            currentPage = 0
            textResult = extracted
            if (renderer.pageCount <= 0) {
                errorMessage = "This PDF document contains no readable pages."
            }
        }.onFailure { err ->
            errorMessage = when (err) {
                is SecurityException -> "This PDF is password-protected or access was denied."
                else -> "Unable to open this PDF. It may be corrupted or unsupported."
            }
            textResult = null
        }
        isLoading = false
    }

    // Render active page on background thread with zoom
    LaunchedEffect(pdfRenderer, currentPage, zoomScale) {
        val renderer = pdfRenderer ?: return@LaunchedEffect
        if (pageCount <= 0 || currentPage !in 0 until pageCount) return@LaunchedEffect
        isLoading = true
        val bitmap = withContext(Dispatchers.IO) {
            runCatching {
                val page = renderer.openPage(currentPage)
                try {
                    val baseWidth = 1080
                    val scaledW = (baseWidth * zoomScale).toInt().coerceIn(540, 2200)
                    val scaledH = ((page.height.toFloat() / page.width.toFloat()) * scaledW).toInt()
                        .coerceIn(540, 3200)
                    val bmp = Bitmap.createBitmap(scaledW, scaledH, Bitmap.Config.ARGB_8888)
                    bmp.eraseColor(AndroidColor.WHITE)
                    page.render(bmp, null, null, PdfRenderer.Page.RENDER_MODE_FOR_DISPLAY)
                    bmp
                } finally {
                    page.close()
                }
            }.getOrNull()
        }
        renderedBitmap = bitmap
        isLoading = false
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
    ) {
        if (!isFullScreen) {
            BreastCareTopBar(
                title = "PDF Document Reader",
                subtitle = if (activeUri != null) activeName else "View & Extract Medical PDFs",
                isDarkMode = isDarkMode,
                onToggleDarkMode = onToggleDarkMode,
                onBackClick = onBack,
            )
        } else {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .windowInsetsPadding(WindowInsets.statusBars)
                    .padding(horizontal = 12.dp, vertical = 6.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = activeName,
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f),
                )
                IconButton(onClick = { isFullScreen = false }) {
                    Icon(Icons.Filled.FullscreenExit, contentDescription = "Exit full screen")
                }
            }
        }

        if (activeUri == null) {
            // Document Picker + Recent PDFs
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .windowInsetsPadding(WindowInsets.navigationBars)
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp),
            ) {
                ClinicalCard {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        Surface(
                            color = MaterialTheme.colorScheme.primaryContainer,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.size(44.dp),
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.Filled.PictureAsPdf,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                )
                            }
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Open Medical PDF",
                                style = MaterialTheme.typography.headlineSmall,
                                color = MaterialTheme.colorScheme.onSurface,
                            )
                            Text(
                                text = "Browse device storage or Downloads to view multi-page PDFs and extract text.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }

                    Button(
                        onClick = { pdfPickerLauncher.launch(arrayOf("application/pdf")) },
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp),
                    ) {
                        Icon(Icons.Filled.UploadFile, contentDescription = null, modifier = Modifier.size(18.dp))
                        Text("Select PDF Document", modifier = Modifier.padding(start = 8.dp))
                    }
                }

                // Recent PDFs
                if (recentPdfs.isNotEmpty()) {
                    ClinicalCard {
                        Text(
                            text = "Recent Documents",
                            style = MaterialTheme.typography.headlineSmall,
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                        recentPdfs.forEachIndexed { idx, doc ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable { openPdfUri(Uri.parse(doc.uriString)) }
                                    .padding(vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.Description,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(20.dp),
                                )
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = doc.fileName,
                                        style = MaterialTheme.typography.titleSmall,
                                        color = MaterialTheme.colorScheme.onSurface,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                    Text(
                                        text = BreastCareViewModel.formatBytes(doc.fileSizeBytes),
                                        style = MonoSmallStyle,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }
                                IconButton(onClick = { onRemoveRecent(doc.uriString) }) {
                                    Icon(
                                        imageVector = Icons.Filled.DeleteOutline,
                                        contentDescription = "Remove from recent",
                                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }
                            }
                            if (idx < recentPdfs.lastIndex) {
                                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                            }
                        }
                    }
                }
            }
            return@Column
        }

        // Toolbar: File info + Mode toggle + Zoom + Full Screen
        if (!isFullScreen) {
            Surface(
                color = MaterialTheme.colorScheme.surfaceContainer,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        OutlinedButton(
                            onClick = { showTextView = false },
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier.height(36.dp),
                        ) {
                            Icon(Icons.Filled.PictureAsPdf, contentDescription = null, modifier = Modifier.size(16.dp))
                            Text("Pages", style = MaterialTheme.typography.labelSmall, modifier = Modifier.padding(start = 4.dp))
                        }
                        OutlinedButton(
                            onClick = { showTextView = true },
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier.height(36.dp),
                        ) {
                            Icon(Icons.Filled.TextSnippet, contentDescription = null, modifier = Modifier.size(16.dp))
                            Text("Text", style = MaterialTheme.typography.labelSmall, modifier = Modifier.padding(start = 4.dp))
                        }
                    }

                    Row(verticalAlignment = Alignment.CenterVertically) {
                        IconButton(onClick = { zoomScale = (zoomScale - 0.25f).coerceAtLeast(0.75f) }) {
                            Icon(Icons.Filled.ZoomOut, contentDescription = "Zoom out", modifier = Modifier.size(20.dp))
                        }
                        IconButton(onClick = { zoomScale = (zoomScale + 0.25f).coerceAtMost(2.5f) }) {
                            Icon(Icons.Filled.ZoomIn, contentDescription = "Zoom in", modifier = Modifier.size(20.dp))
                        }
                        IconButton(onClick = { isFullScreen = true }) {
                            Icon(Icons.Filled.Fullscreen, contentDescription = "Full screen", modifier = Modifier.size(20.dp))
                        }
                        IconButton(
                            onClick = {
                                closeRendererResources()
                                activeUri = null
                                textResult = null
                                errorMessage = null
                            },
                        ) {
                            Icon(Icons.Filled.Close, contentDescription = "Close document", modifier = Modifier.size(20.dp))
                        }
                    }
                }
            }
        }

        // Main Content Area
        Box(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth(),
            contentAlignment = Alignment.Center,
        ) {
            when {
                isLoading && renderedBitmap == null -> {
                    CircularProgressIndicator()
                }
                errorMessage != null -> {
                    ClinicalCard(modifier = Modifier.padding(16.dp).widthIn(max = 480.dp)) {
                        Icon(
                            imageVector = Icons.Filled.ErrorOutline,
                            contentDescription = null,
                            tint = clinical.onCriticalContainer,
                            modifier = Modifier.size(28.dp),
                        )
                        Text(
                            text = "Cannot Open PDF",
                            style = MaterialTheme.typography.headlineSmall,
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                        Text(
                            text = errorMessage.orEmpty(),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        OutlinedButton(
                            onClick = { pdfPickerLauncher.launch(arrayOf("application/pdf")) },
                            shape = RoundedCornerShape(10.dp),
                        ) {
                            Text("Choose Another PDF")
                        }
                    }
                }
                showTextView -> {
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .verticalScroll(rememberScrollState())
                            .padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        when (val res = textResult) {
                            is PdfTextExtractionResult.Success -> {
                                ClinicalCard {
                                    Text(
                                        text = "Extracted Text (${res.estimatedPages} page(s))",
                                        style = MaterialTheme.typography.titleMedium,
                                        color = MaterialTheme.colorScheme.onSurface,
                                    )
                                    Text(
                                        text = res.text,
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.onSurface,
                                    )
                                }
                            }
                            is PdfTextExtractionResult.ScannedPdfDetected -> {
                                ClinicalCard(containerColor = clinical.warningContainer) {
                                    Text(
                                        text = "OCR Required",
                                        style = MaterialTheme.typography.titleMedium,
                                        color = clinical.onWarningContainer,
                                    )
                                    Text(
                                        text = res.reason,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = clinical.onWarningContainer,
                                    )
                                }
                            }
                            is PdfTextExtractionResult.Error -> {
                                ClinicalCard(containerColor = clinical.criticalContainer) {
                                    Text(
                                        text = res.message,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = clinical.onCriticalContainer,
                                    )
                                }
                            }
                            null -> CircularProgressIndicator()
                        }
                    }
                }
                renderedBitmap != null -> {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .verticalScroll(rememberScrollState())
                            .horizontalScroll(rememberScrollState())
                            .padding(12.dp),
                        contentAlignment = Alignment.TopCenter,
                    ) {
                        Image(
                            bitmap = renderedBitmap!!.asImageBitmap(),
                            contentDescription = "PDF Page ${currentPage + 1}",
                            contentScale = ContentScale.Fit,
                            modifier = Modifier.background(Color.White),
                        )
                    }
                }
            }
        }

        // Bottom page navigation bar
        if (!showTextView && pageCount > 0 && errorMessage == null) {
            Surface(
                color = MaterialTheme.colorScheme.surfaceContainer,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                modifier = Modifier
                    .fillMaxWidth()
                    .windowInsetsPadding(WindowInsets.navigationBars),
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 8.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    OutlinedButton(
                        onClick = { if (currentPage > 0) currentPage-- },
                        enabled = currentPage > 0,
                        shape = RoundedCornerShape(10.dp),
                    ) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = null, modifier = Modifier.size(16.dp))
                        Text("Prev", modifier = Modifier.padding(start = 4.dp))
                    }
                    Text(
                        text = "Page ${currentPage + 1} / $pageCount",
                        style = MonoSmallStyle,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                    OutlinedButton(
                        onClick = { if (currentPage < pageCount - 1) currentPage++ },
                        enabled = currentPage < pageCount - 1,
                        shape = RoundedCornerShape(10.dp),
                    ) {
                        Text("Next", modifier = Modifier.padding(end = 4.dp))
                        Icon(Icons.AutoMirrored.Filled.ArrowForward, contentDescription = null, modifier = Modifier.size(16.dp))
                    }
                }
            }
        }
    }
}

private fun queryPdfMeta(context: android.content.Context, uri: Uri): Pair<String, Long> {
    var name = "document.pdf"
    var size = 0L
    context.contentResolver.query(uri, null, null, null, null)?.use { cursor ->
        if (cursor.moveToFirst()) {
            val nameIdx = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
            val sizeIdx = cursor.getColumnIndex(OpenableColumns.SIZE)
            if (nameIdx >= 0) name = cursor.getString(nameIdx) ?: name
            if (sizeIdx >= 0) size = cursor.getLong(sizeIdx)
        }
    }
    return name to size
}
