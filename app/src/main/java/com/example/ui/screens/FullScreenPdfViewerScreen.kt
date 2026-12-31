package com.example.ui.screens

import android.annotation.SuppressLint
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Color as AndroidColor
import android.graphics.pdf.PdfRenderer
import android.net.Uri
import android.os.ParcelFileDescriptor
import android.view.View
import android.webkit.WebChromeClient
import android.webkit.WebResourceRequest
import android.webkit.WebSettings
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.BorderColor
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.OpenInNew
import androidx.compose.material.icons.filled.PictureAsPdf
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material.icons.filled.TouchApp
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.snapshots.SnapshotStateList
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import com.example.ui.components.InkDrawingCanvas
import com.example.ui.components.InkOverlayToolbar
import com.example.ui.components.InkStroke
import com.example.ui.components.InkTool
import com.example.util.GoogleDriveUtils
import com.example.util.InkNotesStore
import com.example.util.PdfFileCache
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import java.io.File

/**
 * Player 3: Dedicated Full-Screen Watermark-Free PDF Viewer with **Page-Anchored** Highlights!
 * - Renders each PDF page natively via Android PdfRenderer inside a LazyColumn.
 * - Highlights/Pen/Duster strokes belong strictly to that specific PDF page using normalized (0..1)
 *   coordinates, so scrolling Page 1 upward moves Page 1's highlights upward right WITH the page!
 * - Auto-saves & manually saves all per-page highlights permanently via InkNotesStore.
 * - Falls back smoothly to clean WebView preview if a remote Drive PDF blocks direct download.
 */
@SuppressLint("SetJavaScriptEnabled")
@Composable
fun FullScreenPdfViewerScreen(
    title: String,
    pdfUrl: String,
    onBack: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val pdfKey = remember(pdfUrl) { pdfUrl.trim().ifBlank { title } }
    val embedUrl = remember(pdfUrl) { GoogleDriveUtils.toEmbedPdfUrl(pdfUrl) }

    var isDownloading by remember(pdfUrl) { mutableStateOf(true) }
    var useWebFallback by remember(pdfUrl) { mutableStateOf(false) }
    var pdfFile by remember(pdfUrl) { mutableStateOf<File?>(null) }
    var pageCount by remember(pdfUrl) { mutableIntStateOf(0) }
    var pageAspects by remember(pdfUrl) { mutableStateOf<Map<Int, Float>>(emptyMap()) }
    var pdfRendererRef by remember(pdfUrl) { mutableStateOf<PdfRenderer?>(null) }
    var pfdRef by remember(pdfUrl) { mutableStateOf<ParcelFileDescriptor?>(null) }
    val renderMutex = remember(pdfUrl) { Mutex() }
    val bitmapCache = remember(pdfUrl) { mutableStateMapOf<Int, Bitmap>() }

    // Per-page anchored stroke lists (restored from local persistent store!)
    val pageStrokes = remember(pdfKey) { mutableStateMapOf<Int, SnapshotStateList<InkStroke>>() }
    var activeTool by remember { mutableStateOf(InkTool.SCROLL) }
    var lastDrawTool by remember { mutableStateOf(InkTool.HIGHLIGHTER) }
    var activeColor by remember { mutableStateOf(Color(0xFFFDE047)) }
    var zoomFactor by remember { mutableFloatStateOf(1.0f) }
    var saveFeedback by remember { mutableStateOf<String?>(null) }
    val listState = rememberLazyListState()

    val currentVisiblePage by remember {
        derivedStateOf {
            (listState.firstVisibleItemIndex + 1).coerceIn(1, pageCount.coerceAtLeast(1))
        }
    }

    val palette = remember {
        listOf(
            Color(0xFFFDE047) to "Yellow",
            Color(0xFF4ADE80) to "Green",
            Color(0xFFF472B6) to "Pink",
            Color(0xFF38BDF8) to "Blue",
            Color(0xFFEF4444) to "Red Pen",
            Color(0xFF111827) to "Black Pen"
        )
    }

    fun getOrCreatePageList(pageIndex: Int): SnapshotStateList<InkStroke> {
        return pageStrokes.getOrPut(pageIndex) { mutableStateListOf() }
    }

    fun persistAllPages(showToastBadge: Boolean = false) {
        val snapshot = pageStrokes.mapValues { it.value.toList() }
        scope.launch(Dispatchers.IO) {
            InkNotesStore.savePdfPages(context, pdfKey, snapshot)
            if (showToastBadge) {
                withContext(Dispatchers.Main) {
                    saveFeedback = "Saved ✓"
                }
            }
        }
    }

    LaunchedEffect(saveFeedback) {
        if (saveFeedback != null) {
            delay(1800)
            saveFeedback = null
        }
    }

    // Load saved highlights from persistent local store
    LaunchedEffect(pdfKey) {
        val loaded = withContext(Dispatchers.IO) { InkNotesStore.loadPdfPages(context, pdfKey) }
        pageStrokes.clear()
        loaded.forEach { (idx, list) ->
            val stateList = mutableStateListOf<InkStroke>()
            stateList.addAll(list)
            pageStrokes[idx] = stateList
        }
    }

    // Fetch & open PDF natively with PdfRenderer
    LaunchedEffect(pdfUrl) {
        isDownloading = true
        useWebFallback = false
        val file = PdfFileCache.fetchPdfFile(context, pdfUrl)
        if (file != null) {
            val opened = withContext(Dispatchers.IO) {
                runCatching {
                    val fd = ParcelFileDescriptor.open(file, ParcelFileDescriptor.MODE_READ_ONLY)
                    val renderer = PdfRenderer(fd)
                    val aspects = mutableMapOf<Int, Float>()
                    for (i in 0 until renderer.pageCount) {
                        renderer.openPage(i).use { p ->
                            aspects[i] = (p.width.toFloat() / p.height.toFloat().coerceAtLeast(1f)).coerceIn(0.45f, 2.2f)
                        }
                    }
                    Triple(fd, renderer, aspects)
                }.getOrNull()
            }
            if (opened != null) {
                pfdRef = opened.first
                pdfRendererRef = opened.second
                pageAspects = opened.third
                pageCount = opened.second.pageCount
                pdfFile = file
            } else {
                useWebFallback = true
            }
        } else {
            useWebFallback = true
        }
        isDownloading = false
    }

    // Release PdfRenderer & cached bitmaps cleanly on exit
    DisposableEffect(pdfUrl) {
        onDispose {
            val snapshot = pageStrokes.mapValues { it.value.toList() }
            InkNotesStore.savePdfPages(context, pdfKey, snapshot)
            runCatching { pdfRendererRef?.close() }
            runCatching { pfdRef?.close() }
            bitmapCache.clear()
        }
    }

    // Fallback WebView single stroke list (used only when remote Drive link forbids download)
    val webFallbackStrokes = remember(pdfKey) { mutableStateListOf<InkStroke>() }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xFF0B1020))
            .windowInsetsPadding(WindowInsets.systemBars)
    ) {
        // Slim clean top header
        Surface(
            color = Color(0xFF11172D),
            tonalElevation = 4.dp,
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 6.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(onClick = {
                    persistAllPages(showToastBadge = false)
                    onBack()
                }, modifier = Modifier.testTag("pdf_back_btn")) {
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back", tint = Color.White)
                }
                Icon(
                    Icons.Default.PictureAsPdf,
                    contentDescription = null,
                    tint = Color(0xFFFB7185),
                    modifier = Modifier.size(20.dp)
                )
                Spacer(Modifier.width(6.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = title.ifBlank { "PDF Document" },
                        color = Color.White,
                        fontSize = 13.5.sp,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    val subtitle = when {
                        useWebFallback -> "Preview Mode (Download Restricted by Host)"
                        activeTool == InkTool.ERASER -> "Duster Active • Touch highlight/ink to remove"
                        activeTool == InkTool.HIGHLIGHTER -> "Highlighter Anchored to Page $currentVisiblePage/$pageCount"
                        activeTool == InkTool.PEN -> "Pen Anchored to Page $currentVisiblePage/$pageCount"
                        pageCount > 0 -> "Page $currentVisiblePage / $pageCount • Scroll Mode • Auto-Saved"
                        else -> "Clean Full-Page PDF"
                    }
                    Text(
                        text = subtitle,
                        color = when (activeTool) {
                            InkTool.ERASER -> Color(0xFFFB7185)
                            InkTool.HIGHLIGHTER -> Color(0xFFFDE047)
                            InkTool.PEN -> Color(0xFF60A5FA)
                            else -> Color(0xFF94A3B8)
                        },
                        fontSize = 10.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                // Scroll vs Annotate quick toggle
                IconButton(
                    onClick = {
                        activeTool = if (activeTool == InkTool.SCROLL) lastDrawTool else InkTool.SCROLL
                    },
                    modifier = Modifier
                        .testTag("pdf_highlight_toggle")
                        .border(
                            width = 1.dp,
                            color = if (activeTool != InkTool.SCROLL) Color(0xFFFDE047) else Color.White.copy(alpha = 0.22f),
                            shape = RoundedCornerShape(12.dp)
                        )
                ) {
                    Icon(
                        if (activeTool != InkTool.SCROLL) Icons.Default.TouchApp else Icons.Default.BorderColor,
                        contentDescription = if (activeTool != InkTool.SCROLL) "Switch to Scroll" else "Highlight PDF",
                        tint = if (activeTool != InkTool.SCROLL) Color(0xFFFDE047) else Color.White
                    )
                }

                IconButton(
                    onClick = {
                        val openUrl = GoogleDriveUtils.toCleanOpenUrl(pdfUrl) ?: pdfUrl
                        runCatching {
                            context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(openUrl)))
                        }
                    }
                ) {
                    Icon(Icons.Default.OpenInNew, contentDescription = "Open externally", tint = Color(0xFF94A3B8))
                }
            }
        }

        // Always-accessible Annotation & Save Toolbar (visible whenever user switches to Annotate, or compact Save/Zoom bar)
        val activePageIdx = (currentVisiblePage - 1).coerceAtLeast(0)
        val activeList = if (useWebFallback) webFallbackStrokes else getOrCreatePageList(activePageIdx)
        val anyHighlightsSaved = pageStrokes.values.any { it.isNotEmpty() } || webFallbackStrokes.isNotEmpty()

        InkOverlayToolbar(
            activeColor = activeColor,
            isHighlighter = activeTool == InkTool.HIGHLIGHTER,
            colors = palette,
            strokeWidth = if (activeTool == InkTool.HIGHLIGHTER) 30f else 7f,
            canUndo = activeList.isNotEmpty() || anyHighlightsSaved,
            activeTool = activeTool,
            showScrollTool = true,
            onToolChange = { tool ->
                activeTool = tool
                if (tool == InkTool.PEN || tool == InkTool.HIGHLIGHTER) {
                    lastDrawTool = tool
                }
            },
            onColorChange = { activeColor = it },
            onToggleHighlighter = { hl ->
                val t = if (hl) InkTool.HIGHLIGHTER else InkTool.PEN
                activeTool = t
                lastDrawTool = t
            },
            onUndo = {
                if (activeList.isNotEmpty()) {
                    activeList.removeAt(activeList.lastIndex)
                    persistAllPages(showToastBadge = false)
                }
            },
            onClear = {
                if (useWebFallback) {
                    webFallbackStrokes.clear()
                } else {
                    getOrCreatePageList(activePageIdx).clear()
                    persistAllPages(showToastBadge = false)
                }
            },
            onSave = { persistAllPages(showToastBadge = true) },
            saveStatusLabel = saveFeedback,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp)
        )

        // Zoom strip for native PDF mode
        AnimatedVisibility(visible = !useWebFallback && pageCount > 0) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(Color(0xFF0E1428))
                    .padding(horizontal = 12.dp, vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = if (activeTool == InkTool.SCROLL) "Tip: Scroll freely • Highlights stay locked to each page" else "Drawing locked to each PDF page",
                    fontSize = 10.5.sp,
                    color = Color(0xFF94A3B8),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                    IconButton(
                        onClick = { zoomFactor = (zoomFactor - 0.25f).coerceAtLeast(1.0f) },
                        enabled = zoomFactor > 1.0f,
                        modifier = Modifier.testTag("pdf_zoom_out_btn")
                    ) {
                        Icon(Icons.Default.Remove, contentDescription = "Zoom out", tint = if (zoomFactor > 1.0f) Color.White else Color.White.copy(alpha = 0.3f))
                    }
                    Text("${(zoomFactor * 100).toInt()}%", color = Color.White, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                    IconButton(
                        onClick = { zoomFactor = (zoomFactor + 0.25f).coerceAtMost(2.5f) },
                        enabled = zoomFactor < 2.5f,
                        modifier = Modifier.testTag("pdf_zoom_in_btn")
                    ) {
                        Icon(Icons.Default.Add, contentDescription = "Zoom in", tint = if (zoomFactor < 2.5f) Color.White else Color.White.copy(alpha = 0.3f))
                    }
                }
            }
        }

        // Main PDF Area
        Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
            when {
                isDownloading -> {
                    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            CircularProgressIndicator(color = Color(0xFF38BDF8))
                            Text("Loading page-anchored PDF...", color = Color.White, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                            Text("Highlights will stay locked to each page", color = Color(0xFF94A3B8), fontSize = 11.sp)
                        }
                    }
                }

                !useWebFallback && pdfRendererRef != null && pageCount > 0 -> {
                    val hScrollState = rememberScrollState()
                    BoxWithConstraints(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(Color(0xFF141B30))
                    ) {
                        val pageWidthDp = maxWidth * zoomFactor
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .then(
                                    if (zoomFactor > 1.01f && activeTool == InkTool.SCROLL) {
                                        Modifier.horizontalScroll(hScrollState)
                                    } else {
                                        Modifier.horizontalScroll(hScrollState, enabled = false)
                                    }
                                )
                        ) {
                            LazyColumn(
                                state = listState,
                                userScrollEnabled = activeTool == InkTool.SCROLL,
                                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 10.dp),
                                verticalArrangement = Arrangement.spacedBy(14.dp),
                                modifier = Modifier.width(pageWidthDp)
                            ) {
                                items(count = pageCount, key = { it }) { pageIdx ->
                                    val aspect = pageAspects[pageIdx] ?: 0.707f
                                    val strokesForPage = getOrCreatePageList(pageIdx)

                                    LaunchedEffect(pageIdx, pdfRendererRef) {
                                        if (bitmapCache[pageIdx] == null) {
                                            val renderer = pdfRendererRef ?: return@LaunchedEffect
                                            val bmp = withContext(Dispatchers.IO) {
                                                renderMutex.withLock {
                                                    runCatching {
                                                        renderer.openPage(pageIdx).use { page ->
                                                            val targetW = 1280
                                                            val targetH = ((targetW.toFloat() / page.width.toFloat()) * page.height).toInt().coerceIn(300, 2600)
                                                            val bitmap = Bitmap.createBitmap(targetW, targetH, Bitmap.Config.ARGB_8888)
                                                            bitmap.eraseColor(AndroidColor.WHITE)
                                                            page.render(bitmap, null, null, PdfRenderer.Page.RENDER_MODE_FOR_DISPLAY)
                                                            bitmap
                                                        }
                                                    }.getOrNull()
                                                }
                                            }
                                            if (bmp != null) {
                                                bitmapCache[pageIdx] = bmp
                                            }
                                        }
                                    }

                                    Column(
                                        modifier = Modifier.fillMaxWidth(),
                                        verticalArrangement = Arrangement.spacedBy(4.dp)
                                    ) {
                                        // Per-page header pill
                                        Row(
                                            modifier = Modifier.fillMaxWidth().padding(horizontal = 4.dp),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Text(
                                                "Page ${pageIdx + 1} of $pageCount",
                                                color = Color(0xFF94A3B8),
                                                fontSize = 10.5.sp,
                                                fontWeight = FontWeight.Bold
                                            )
                                            if (strokesForPage.isNotEmpty()) {
                                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                                    Icon(Icons.Default.CheckCircle, contentDescription = null, tint = Color(0xFF4ADE80), modifier = Modifier.size(12.dp))
                                                    Text(
                                                        "${strokesForPage.size} saved marks",
                                                        color = Color(0xFF4ADE80),
                                                        fontSize = 10.sp,
                                                        fontWeight = FontWeight.SemiBold
                                                    )
                                                }
                                            }
                                        }

                                        // Page Bitmap + **Page-Anchored** InkDrawingCanvas inside SAME Box!
                                        Box(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .aspectRatio(aspect)
                                                .clip(RoundedCornerShape(8.dp))
                                                .background(Color.White)
                                                .border(
                                                    width = if (activeTool != InkTool.SCROLL) 1.5.dp else 1.dp,
                                                    color = if (activeTool != InkTool.SCROLL) Color(0xFFFDE047).copy(alpha = 0.55f) else Color.White.copy(alpha = 0.14f),
                                                    shape = RoundedCornerShape(8.dp)
                                                )
                                        ) {
                                            val bmp = bitmapCache[pageIdx]
                                            if (bmp != null) {
                                                Image(
                                                    bitmap = bmp.asImageBitmap(),
                                                    contentDescription = "PDF Page ${pageIdx + 1}",
                                                    contentScale = ContentScale.FillBounds,
                                                    modifier = Modifier.fillMaxSize()
                                                )
                                            } else {
                                                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                                                    CircularProgressIndicator(color = Color(0xFF38BDF8), modifier = Modifier.size(28.dp))
                                                }
                                            }

                                            // ANCHORED TO THIS EXACT PAGE — scrolls up/down WITH this page!
                                            InkDrawingCanvas(
                                                strokes = strokesForPage,
                                                activeColor = activeColor,
                                                strokeWidth = if (activeTool == InkTool.HIGHLIGHTER) 32f else 6f,
                                                alpha = if (activeTool == InkTool.HIGHLIGHTER) 0.36f else 0.95f,
                                                enabled = activeTool != InkTool.SCROLL,
                                                isEraserMode = activeTool == InkTool.ERASER,
                                                eraserRadiusPx = 46f,
                                                normalizeCoordinates = true,
                                                showNotebookLines = false,
                                                onStrokesChanged = { persistAllPages(showToastBadge = false) },
                                                modifier = Modifier.fillMaxSize()
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                embedUrl != null -> {
                    // Fallback WebView (only when remote Drive file has Download disabled)
                    Column(modifier = Modifier.fillMaxSize()) {
                        Surface(
                            color = Color(0xFF78350F).copy(alpha = 0.85f),
                            border = BorderStroke(1.dp, Color(0xFFFBBF24).copy(alpha = 0.5f)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                "Note: Is Google Drive PDF ka direct download band hai, isliye preview mode khula hai. Page-locked highlighting ke liye Drive me Download permission ON karein.",
                                color = Color(0xFFFEF3C7),
                                fontSize = 10.5.sp,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                            )
                        }
                        Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
                            AndroidView(
                                factory = { ctx ->
                                    WebView(ctx).apply {
                                        setLayerType(View.LAYER_TYPE_HARDWARE, null)
                                        setBackgroundColor(android.graphics.Color.WHITE)
                                        settings.javaScriptEnabled = true
                                        settings.domStorageEnabled = true
                                        settings.useWideViewPort = true
                                        settings.loadWithOverviewMode = true
                                        settings.builtInZoomControls = true
                                        settings.displayZoomControls = false
                                        settings.mixedContentMode = WebSettings.MIXED_CONTENT_COMPATIBILITY_MODE
                                        settings.userAgentString = settings.userAgentString.replace("; wv", "")
                                        webChromeClient = WebChromeClient()
                                        webViewClient = object : WebViewClient() {
                                            override fun shouldOverrideUrlLoading(view: WebView?, request: WebResourceRequest?): Boolean {
                                                val u = request?.url?.toString().orEmpty()
                                                return u.contains("drive.google.com/file") && u.contains("/view")
                                            }
                                            override fun onPageFinished(view: WebView?, url: String?) {
                                                view?.evaluateJavascript(
                                                    """
                                                    (function() {
                                                        var style = document.createElement('style');
                                                        style.innerHTML = '.ndfHFb-c4YZDc-Wrql6b, .ndfHFb-c4YZDc-to915-LgbsSe, [aria-label*="Pop-out"], [aria-label*="Open in new"], .drive-viewer-toolstrip, .ndfHFb-c4YZDc-q77w5e { display: none !important; opacity: 0 !important; }';
                                                        document.head && document.head.appendChild(style);
                                                    })();
                                                    """.trimIndent(),
                                                    null
                                                )
                                            }
                                        }
                                        loadUrl(embedUrl)
                                    }
                                },
                                modifier = Modifier.fillMaxSize()
                            )
                            InkDrawingCanvas(
                                strokes = webFallbackStrokes,
                                activeColor = activeColor,
                                strokeWidth = if (activeTool == InkTool.HIGHLIGHTER) 30f else 6f,
                                alpha = if (activeTool == InkTool.HIGHLIGHTER) 0.36f else 0.95f,
                                enabled = activeTool != InkTool.SCROLL,
                                isEraserMode = activeTool == InkTool.ERASER,
                                normalizeCoordinates = true,
                                modifier = Modifier.fillMaxSize()
                            )
                        }
                    }
                }

                else -> {
                    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        Text("Invalid or missing PDF link.", color = Color(0xFF94A3B8), fontSize = 14.sp)
                    }
                }
            }
        }
    }
}
