package com.evrx.gatsu.ui.screens

import android.content.Context
import android.graphics.Bitmap
import android.graphics.pdf.PdfRenderer
import android.net.Uri
import android.provider.OpenableColumns
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.compose.ui.viewinterop.AndroidView
import androidx.compose.ui.unit.dp
import me.saket.telephoto.zoomable.coil3.ZoomableAsyncImage
import com.evrx.gatsu.data.DocumentEntity
import com.evrx.gatsu.data.GatsuDatabase
import com.evrx.gatsu.data.PreferencesRepository
import com.evrx.gatsu.util.DocumentKind
import com.evrx.gatsu.util.detectKind
import kotlinx.coroutines.launch
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.coroutines.flow.first
import com.evrx.gatsu.reader.rar.RarNative
import app.opendocument.core.Html
import app.opendocument.core.HtmlConfig
import app.opendocument.core.Odr
import org.readium.r2.shared.util.asset.AssetRetriever
import org.readium.r2.shared.util.http.DefaultHttpClient
import org.readium.r2.shared.util.getOrElse
import org.readium.r2.shared.util.toUrl
import org.readium.r2.streamer.PublicationOpener
import org.readium.r2.streamer.parser.DefaultPublicationParser
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.FileOutputStream
import java.util.zip.ZipInputStream

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DocumentReaderScreen(uri: Uri, onClose: () -> Unit) {
    val context = LocalContext.current
    val db = remember { GatsuDatabase.get(context) }
    val prefsRepository = remember { PreferencesRepository(context) }
    val prefs by prefsRepository.preferences.collectAsState(initial = null)
    val name = remember(uri) { resolveName(context, uri) }
    val kind = remember(name) { detectKind(name, context.contentResolver.getType(uri)) }
    var pageCount by remember { mutableStateOf(0) }
    var currentPage by remember { mutableStateOf(0) }
    var showOptions by remember { mutableStateOf(false) }
    var resumeDialog by remember { mutableStateOf(false) }
    var pendingResumePage by remember { mutableStateOf(0) }
    var resetToken by remember { mutableIntStateOf(0) }
    val listState = rememberLazyListState()
    val readerScope = rememberCoroutineScope()
    fun onReaderPageChanged(page: Int) {
        currentPage = page
        if (
            pendingResumePage > 0 &&
            pageCount > 0 &&
            page == pendingResumePage.coerceAtMost(pageCount - 1)
        ) {
            pendingResumePage = 0
        }
    }

    LaunchedEffect(uri) {
        val readingPrefs = prefsRepository.preferences.first()
        val existing = db.documentDao().getByUri(uri.toString())
        if (existing != null && existing.lastPage > 0 && readingPrefs.resume) {
            pendingResumePage = existing.lastPage
            currentPage = existing.lastPage
            resumeDialog = true
        }
        db.documentDao().upsert(
            (existing ?: DocumentEntity(
                uri = uri.toString(),
                name = name,
                mimeType = context.contentResolver.getType(uri),
                extension = name.substringAfterLast('.', "")
            )).copy(name = name, lastOpenedAt = System.currentTimeMillis())
        )
    }

    LaunchedEffect(uri, currentPage, pageCount, resumeDialog) {
        if (!resumeDialog && pendingResumePage == 0 && prefs != null) {
            db.documentDao().upsert(
                (db.documentDao().getByUri(uri.toString()) ?: DocumentEntity(
                    uri = uri.toString(),
                    name = name,
                    mimeType = context.contentResolver.getType(uri),
                    extension = name.substringAfterLast('.', ""),
                )).copy(
                    lastPage = currentPage,
                    pageCount = maxOf(pageCount, db.documentDao().getByUri(uri.toString())?.pageCount ?: 0),
                    lastOpenedAt = System.currentTimeMillis()
                )
            )
        }
    }

    LaunchedEffect(pageCount, resumeDialog, pendingResumePage) {
        if (pageCount > 0 && !resumeDialog && pendingResumePage > 0 && kind == DocumentKind.PDF) {
            listState.scrollToItem(pendingResumePage.coerceAtMost(pageCount - 1))
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(name, maxLines = 1) },
                navigationIcon = {
                    IconButton(onClick = onClose) { Icon(Icons.Filled.ArrowBack, contentDescription = "Cerrar") }
                },
                actions = {
                    IconButton(onClick = { showOptions = true }) { Icon(Icons.Filled.MoreVert, contentDescription = "Opciones") }
                }
            )
        }
    ) { padding ->
        Box(Modifier.fillMaxSize().padding(padding)) {
            when (kind) {
                DocumentKind.PDF -> PdfReader(
                    context = context,
                    uri = uri,
                    listState = listState,
                    onCount = { pageCount = it },
                    onPage = { if (!resumeDialog) onReaderPageChanged(it) }
                )
                DocumentKind.CBZ -> ZipImageReader(
                    context = context,
                    uri = uri,
                    listState = listState,
                    orientation = prefs?.orientation ?: "vertical",
                    direction = prefs?.direction ?: "ltr",
                    spacing = prefs?.spacing ?: "normal",
                    continuous = prefs?.continuous ?: true,
                    initialPage = pendingResumePage,
                    resetToken = resetToken,
                    onCount = { count -> pageCount = count },
                    onPage = { if (!resumeDialog) onReaderPageChanged(it) }
                )
                DocumentKind.TXT -> TextReader(context, uri)
                DocumentKind.IMAGE -> ImageReader(context, uri)
                DocumentKind.EPUB -> EpubReader(
                    context = context,
                    uri = uri,
                    initialPage = pendingResumePage,
                    resetToken = resetToken,
                    onCount = { pageCount = it },
                    onPage = { if (!resumeDialog) onReaderPageChanged(it) }
                )
                DocumentKind.DOCX -> OfficeXmlReader(context, uri, "word")
                DocumentKind.XLSX -> OfficeXmlReader(context, uri, "excel")
                DocumentKind.PPTX -> OfficeXmlReader(context, uri, "powerpoint")
                DocumentKind.ODT -> OfficeXmlReader(context, uri, "odt")
                DocumentKind.ODS -> OfficeXmlReader(context, uri, "ods")
                DocumentKind.ODP -> OfficeXmlReader(context, uri, "odp")
                DocumentKind.XLS -> OfficeXmlReader(context, uri, "xls")
                DocumentKind.PPT -> OfficeXmlReader(context, uri, "ppt")
                DocumentKind.CBR -> RarReader(
                    context = context,
                    uri = uri,
                    listState = listState,
                    orientation = prefs?.orientation ?: "vertical",
                    direction = prefs?.direction ?: "ltr",
                    spacing = prefs?.spacing ?: "normal",
                    continuous = prefs?.continuous ?: true,
                    initialPage = pendingResumePage,
                    resetToken = resetToken,
                    onCount = { count -> pageCount = count },
                    onPage = { if (!resumeDialog) onReaderPageChanged(it) }
                )
                DocumentKind.DOC, DocumentKind.UNKNOWN -> UnsupportedReader(kind)
            }

            if (pageCount > 0) {
                Text(
                    "${(currentPage + 1).coerceAtMost(pageCount)} / $pageCount",
                    modifier = Modifier.align(Alignment.BottomCenter).padding(12.dp).background(
                        MaterialTheme.colorScheme.surface.copy(alpha = 0.92f),
                        MaterialTheme.shapes.small
                    ).padding(horizontal = 10.dp, vertical = 6.dp),
                    style = MaterialTheme.typography.bodySmall
                )
            }
        }
    }

    if (showOptions) {
        ModalBottomSheet(onDismissRequest = { showOptions = false }) {
            Column(Modifier.fillMaxWidth().padding(20.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text("Opciones de lectura", style = MaterialTheme.typography.titleMedium)
                Text("Formato: ${kind.label}")
                Text("Nombre: $name")
                if (kind == DocumentKind.CBZ || kind == DocumentKind.CBR) {
                    Text("Orientación")
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        FilterChip(
                            selected = prefs?.orientation == "vertical",
                            onClick = { readerScope.launch { prefsRepository.setOrientation("vertical") } },
                            label = { Text("Vertical") }
                        )
                        FilterChip(
                            selected = prefs?.orientation == "horizontal",
                            onClick = { readerScope.launch { prefsRepository.setOrientation("horizontal") } },
                            label = { Text("Horizontal") }
                        )
                    }
                }
                if (kind == DocumentKind.CBZ || kind == DocumentKind.CBR) {
                    Text("Dirección")
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        FilterChip(
                            selected = prefs?.direction == "ltr",
                            onClick = { readerScope.launch { prefsRepository.setDirection("ltr") } },
                            label = { Text("Izquierda a derecha") }
                        )
                        FilterChip(
                            selected = prefs?.direction == "rtl",
                            onClick = { readerScope.launch { prefsRepository.setDirection("rtl") } },
                            label = { Text("Derecha a izquierda") }
                        )
                    }
                    Text("Espaciado")
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        listOf("compact" to "Compacto", "normal" to "Normal", "none" to "Sin separación").forEach {
                            FilterChip(
                                selected = prefs?.spacing == it.first,
                                onClick = { readerScope.launch { prefsRepository.setSpacing(it.first) } },
                                label = { Text(it.second) }
                            )
                        }
                    }
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text("Modo continuo", modifier = Modifier.weight(1f))
                        Switch(
                            checked = prefs?.continuous ?: true,
                            onCheckedChange = { readerScope.launch { prefsRepository.setContinuous(it) } }
                        )
                    }
                }
                if (kind in setOf(DocumentKind.PDF, DocumentKind.EPUB, DocumentKind.CBZ, DocumentKind.CBR)) {
                    TextButton(onClick = {
                        currentPage = 0
                        pendingResumePage = 0
                        resetToken++
                        readerScope.launch { listState.animateScrollToItem(0) }
                        showOptions = false
                    }) { Text("Volver al inicio") }
                }
                Spacer(Modifier.height(16.dp))
            }
        }
    }

    if (resumeDialog) {
        AlertDialog(
            onDismissRequest = {
                val target = if (pageCount > 0) pendingResumePage.coerceAtMost(pageCount - 1) else pendingResumePage
                resumeDialog = false
                onReaderPageChanged(target)
                if (kind == DocumentKind.PDF && pageCount > 0) {
                    readerScope.launch { listState.animateScrollToItem(target) }
                }
            },
            title = { Text("¿Continuar leyendo?") },
            text = { Text(name) },
            confirmButton = { TextButton(onClick = {
                val target = if (pageCount > 0) pendingResumePage.coerceAtMost(pageCount - 1) else pendingResumePage
                resumeDialog = false
                onReaderPageChanged(target)
                readerScope.launch {
                    if (kind == DocumentKind.PDF && pageCount > 0) listState.animateScrollToItem(target)
                }
            }) { Text("Continuar") } },
            dismissButton = { TextButton(onClick = {
                currentPage = 0
                pendingResumePage = 0
                resetToken++
                resumeDialog = false
                readerScope.launch { listState.animateScrollToItem(0) }
            }) { Text("Empezar desde el principio") } }
        )
    }
}

@Composable
private fun PdfReader(
    context: Context,
    uri: Uri,
    listState: androidx.compose.foundation.lazy.LazyListState,
    onCount: (Int) -> Unit,
    onPage: (Int) -> Unit
) {
    var count by remember(uri) { mutableIntStateOf(0) }
    var failed by remember(uri) { mutableStateOf(false) }
    LaunchedEffect(uri) {
        val result = withContext(Dispatchers.IO) {
            runCatching {
                context.contentResolver.openFileDescriptor(uri, "r")?.use { pfd ->
                    PdfRenderer(pfd).use { it.pageCount }
                } ?: 0
            }
        }
        count = result.getOrDefault(0)
        failed = result.isFailure || count == 0
        onCount(count)
    }
    LaunchedEffect(listState.firstVisibleItemIndex) {
        onPage(listState.firstVisibleItemIndex)
    }
    if (failed) {
        CenterMessage("No se pudo renderizar el PDF.")
    } else if (count == 0) {
        Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            CircularProgressIndicator()
        }
    } else {
        LazyColumn(state = listState, modifier = Modifier.fillMaxSize(), contentPadding = PaddingValues(12.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            items(count) { pageIndex ->
                PdfPage(context, uri, pageIndex)
            }
        }
    }
}

@Composable
private fun PdfPage(context: Context, uri: Uri, pageIndex: Int) {
    val bitmap by produceState<Bitmap?>(null, uri, pageIndex) {
        value = withContext(Dispatchers.IO) {
            runCatching {
                context.contentResolver.openFileDescriptor(uri, "r")?.use { pfd ->
                    PdfRenderer(pfd).use { renderer ->
                        renderer.openPage(pageIndex).use { page ->
                            val density = context.resources.displayMetrics.density
                            val width = (720 * density).toInt().coerceIn(240, 1200)
                            val ratio = page.height.toFloat() / page.width
                            Bitmap.createBitmap(
                                width,
                                (width * ratio).toInt().coerceIn(1, 8192),
                                Bitmap.Config.ARGB_8888
                            ).also { bitmap ->
                                page.render(bitmap, null, null, PdfRenderer.Page.RENDER_MODE_FOR_DISPLAY)
                            }
                        }
                    }
                }
            }.getOrNull()
        }
    }
    if (bitmap == null) {
        Box(Modifier.fillMaxWidth().height(240.dp), contentAlignment = Alignment.Center) { CircularProgressIndicator() }
    } else {
        ZoomableAsyncImage(
            model = bitmap,
            contentDescription = "Página ${pageIndex + 1}",
            modifier = Modifier.fillMaxWidth(),
            contentScale = ContentScale.FillWidth
        )
    }
}

@Composable
private fun ZipImageReader(
    context: Context,
    uri: Uri,
    listState: androidx.compose.foundation.lazy.LazyListState,
    orientation: String,
    direction: String,
    spacing: String,
    continuous: Boolean,
    initialPage: Int,
    resetToken: Int,
    onCount: (Int) -> Unit,
    onPage: (Int) -> Unit
) {
    var extractedPages by remember(uri) { mutableStateOf(emptyList<File>()) }
    val pages = if (direction == "rtl") extractedPages.asReversed() else extractedPages
    val horizontalState = androidx.compose.foundation.lazy.rememberLazyListState()
    val gap = when (spacing) {
        "compact" -> 2.dp
        "none" -> 0.dp
        else -> 8.dp
    }
    val horizontal = !continuous && orientation == "horizontal"
    LaunchedEffect(uri) {
        extractedPages = withContext(Dispatchers.IO) { extractZipImages(context, uri) }
        onCount(pages.size)
    }
    LaunchedEffect(extractedPages.size, direction) { onCount(pages.size) }
    LaunchedEffect(horizontal, listState.firstVisibleItemIndex, horizontalState.firstVisibleItemIndex) {
        onPage(if (horizontal) horizontalState.firstVisibleItemIndex else listState.firstVisibleItemIndex)
    }
    LaunchedEffect(pages.size, horizontal, initialPage) {
        if (pages.isNotEmpty() && initialPage > 0) {
            val index = initialPage.coerceAtMost(pages.lastIndex)
            if (horizontal) horizontalState.scrollToItem(index) else listState.scrollToItem(index)
        }
    }
    LaunchedEffect(resetToken) {
        if (resetToken > 0) {
            if (horizontal) horizontalState.scrollToItem(0) else listState.scrollToItem(0)
            onPage(0)
        }
    }
    if (pages.isEmpty()) {
        CenterMessage("No se encontraron imágenes dentro del archivo.")
    } else if (horizontal) {
        androidx.compose.foundation.lazy.LazyRow(
            state = horizontalState,
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(gap),
            horizontalArrangement = Arrangement.spacedBy(gap),
            verticalAlignment = Alignment.CenterVertically
        ) {
            itemsIndexed(pages) { index, file ->
                ZoomableAsyncImage(
                    model = file,
                    contentDescription = "Página ${index + 1}",
                    modifier = Modifier.fillParentMaxWidth().fillMaxHeight(),
                    contentScale = ContentScale.Fit
                )
            }
        }
    } else {
        LazyColumn(
            state = listState,
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(gap),
            verticalArrangement = Arrangement.spacedBy(gap)
        ) {
            itemsIndexed(pages) { index, file ->
                ZoomableAsyncImage(
                    model = file,
                    contentDescription = "Página ${index + 1}",
                    modifier = Modifier.fillMaxWidth(),
                    contentScale = ContentScale.FillWidth
                )
            }
        }
    }
}

@Composable
private fun RarReader(
    context: Context,
    uri: Uri,
    listState: androidx.compose.foundation.lazy.LazyListState,
    orientation: String,
    direction: String,
    spacing: String,
    continuous: Boolean,
    initialPage: Int,
    resetToken: Int,
    onCount: (Int) -> Unit,
    onPage: (Int) -> Unit
) {
    var extractedPages by remember(uri) { mutableStateOf(emptyList<File>()) }
    val pages = if (direction == "rtl") extractedPages.asReversed() else extractedPages
    var status by remember(uri) { mutableStateOf("No se encontraron imágenes dentro del archivo.") }
    val horizontalState = androidx.compose.foundation.lazy.rememberLazyListState()
    val gap = when (spacing) {
        "compact" -> 2.dp
        "none" -> 0.dp
        else -> 8.dp
    }
    val horizontal = !continuous && orientation == "horizontal"
    LaunchedEffect(uri) {
        try {
            val extracted = withContext(Dispatchers.IO) {
                val temp = File(context.cacheDir, "gatsu-rar-${uri.hashCode()}.rar")
                context.contentResolver.openInputStream(uri)?.use {
                    copyBounded(it, temp, 1024L * 1024 * 1024)
                } ?: error("No se pudo abrir el archivo RAR")
                val outputDir = File(context.cacheDir, "gatsu-cbr-${uri.hashCode()}").apply { mkdirs() }
                val count = RarNative.extract(temp.absolutePath, outputDir.absolutePath)
                if (count == -2) status = "El archivo RAR supera el límite local de extracción (1 GB)."
                else if (count < 0) status = "No se pudo leer este archivo RAR/RAR5."
                val files = if (count > 0) {
                    outputDir.listFiles()?.filter { it.isFile }?.sortedBy { it.name }.orEmpty()
                } else emptyList()
                files
            }
            extractedPages = extracted
            onCount(extractedPages.size)
        } catch (_: Exception) {
            extractedPages = emptyList()
            status = "No se pudo abrir este archivo RAR/RAR5."
            onCount(0)
        }
    }
    LaunchedEffect(extractedPages.size, direction) { onCount(pages.size) }
    LaunchedEffect(horizontal, listState.firstVisibleItemIndex, horizontalState.firstVisibleItemIndex) {
        onPage(if (horizontal) horizontalState.firstVisibleItemIndex else listState.firstVisibleItemIndex)
    }
    LaunchedEffect(pages.size, horizontal, initialPage) {
        if (pages.isNotEmpty() && initialPage > 0) {
            val index = initialPage.coerceAtMost(pages.lastIndex)
            if (horizontal) horizontalState.scrollToItem(index) else listState.scrollToItem(index)
        }
    }
    LaunchedEffect(resetToken) {
        if (resetToken > 0) {
            if (horizontal) horizontalState.scrollToItem(0) else listState.scrollToItem(0)
            onPage(0)
        }
    }
    if (pages.isEmpty()) {
        CenterMessage(status)
    } else if (horizontal) {
        androidx.compose.foundation.lazy.LazyRow(
            state = horizontalState,
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(gap),
            horizontalArrangement = Arrangement.spacedBy(gap),
            verticalAlignment = Alignment.CenterVertically
        ) {
            itemsIndexed(pages) { index, file ->
                ZoomableAsyncImage(
                    model = file,
                    contentDescription = "Página ${index + 1}",
                    modifier = Modifier.fillParentMaxWidth().fillMaxHeight(),
                    contentScale = ContentScale.Fit
                )
            }
        }
    } else {
        LazyColumn(
            state = listState,
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(gap),
            verticalArrangement = Arrangement.spacedBy(gap)
        ) {
            itemsIndexed(pages) { index, file ->
                ZoomableAsyncImage(
                    model = file,
                    contentDescription = "Página ${index + 1}",
                    modifier = Modifier.fillMaxWidth(),
                    contentScale = ContentScale.FillWidth
                )
            }
        }
    }
}

@Composable
private fun TextReader(context: Context, uri: Uri) {
    var text by remember(uri) { mutableStateOf("") }
    LaunchedEffect(uri) {
        text = withContext(Dispatchers.IO) {
            try {
                val output = ByteArrayOutputStream()
                val buffer = ByteArray(16 * 1024)
                var total = 0
                val maxBytes = 4 * 1024 * 1024
                val truncated = context.contentResolver.openInputStream(uri)?.use { input ->
                    while (total < maxBytes) {
                        val count = input.read(buffer, 0, minOf(buffer.size, maxBytes - total))
                        if (count < 0) break
                        output.write(buffer, 0, count)
                        total += count
                    }
                    input.read() >= 0
                } ?: false
                output.toString(Charsets.UTF_8.name()) + if (truncated) "\n\n[El archivo es demasiado grande; se muestra el inicio.]" else ""
            } catch (_: Exception) {
                "No se pudo leer el archivo."
            }
        }
    }
    Text(text, modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(20.dp), style = MaterialTheme.typography.bodyLarge)
}

@Composable
private fun ImageReader(context: Context, uri: Uri) {
    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        ZoomableAsyncImage(
            model = uri,
            contentDescription = "Imagen",
            modifier = Modifier.fillMaxSize(),
            contentScale = ContentScale.Fit
        )
    }
}

@Composable
private fun EpubReader(
    context: Context,
    uri: Uri,
    initialPage: Int,
    resetToken: Int,
    onCount: (Int) -> Unit,
    onPage: (Int) -> Unit
) {
    var chapters by remember(uri) { mutableStateOf(emptyList<File>()) }
    var chapterIndex by remember(uri) { mutableIntStateOf(0) }
    var failed by remember(uri) { mutableStateOf(false) }
    LaunchedEffect(uri) {
        try {
            val extracted = withContext(Dispatchers.IO) {
                val source = File(context.cacheDir, "gatsu-${uri.hashCode()}.epub")
                context.contentResolver.openInputStream(uri)?.use {
                    copyBounded(it, source, 1024L * 1024 * 1024)
                } ?: error("No se pudo abrir el EPUB")
                val root = File(context.cacheDir, "gatsu-epub-${uri.hashCode()}").apply {
                    deleteRecursively()
                    mkdirs()
                }
                extractZipSafely(source, root)
                val httpClient = DefaultHttpClient()
                val assetRetriever = AssetRetriever(context.contentResolver, httpClient)
                val parser = DefaultPublicationParser(context, httpClient, assetRetriever, null)
                val opener = PublicationOpener(parser)
                val asset = assetRetriever.retrieve(source.toUrl(isDirectory = false)).getOrElse { null }
                val publication = asset?.let { opener.open(it, allowUserInteraction = false).getOrElse { null } }
                val fromReadium = publication?.readingOrder.orEmpty().mapNotNull { link ->
                    val relativePath = Uri.decode(
                        link.href.toString().substringBefore('#').substringBefore('?')
                    )
                    val candidate = File(root, relativePath).canonicalFile
                    candidate.takeIf { it.toPath().startsWith(root.canonicalFile.toPath()) && it.isFile }
                }
                val ordered = fromReadium.ifEmpty {
                    root.walkTopDown().filter {
                        it.isFile && it.extension.lowercase() in setOf("xhtml", "html", "htm")
                    }.sortedBy { it.relativeTo(root).path.lowercase() }.toList()
                }
                publication?.close()
                ordered
            }
            chapters = extracted
            chapterIndex = initialPage.coerceIn(0, (extracted.size - 1).coerceAtLeast(0))
            failed = chapters.isEmpty()
            onCount(chapters.size)
            onPage(chapterIndex)
        } catch (_: Exception) {
            failed = true
            onCount(0)
        }
    }
    LaunchedEffect(initialPage, chapters.size) {
        if (chapters.isNotEmpty() && initialPage in chapters.indices) {
            chapterIndex = initialPage
            onPage(chapterIndex)
        }
    }
    LaunchedEffect(resetToken) {
        if (resetToken > 0 && chapters.isNotEmpty()) {
            chapterIndex = 0
            onPage(0)
        }
    }
    if (failed) {
        CenterMessage("No se pudo abrir este EPUB. Comprueba que el archivo no esté dañado o protegido.")
    } else if (chapters.isEmpty()) {
        Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            CircularProgressIndicator()
        }
    } else {
        Column(Modifier.fillMaxSize()) {
            Row(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 8.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                TextButton(
                    enabled = chapterIndex > 0,
                    onClick = {
                        chapterIndex--
                        onPage(chapterIndex)
                    }
                ) { Text("Anterior") }
                Text("${chapterIndex + 1} / ${chapters.size}", style = MaterialTheme.typography.labelMedium)
                TextButton(
                    enabled = chapterIndex < chapters.lastIndex,
                    onClick = {
                        chapterIndex++
                        onPage(chapterIndex)
                    }
                ) { Text("Siguiente") }
            }
            AndroidView(
                factory = { viewContext ->
                    WebView(viewContext).apply {
                        settings.javaScriptEnabled = false
                        settings.domStorageEnabled = false
                        settings.allowFileAccess = true
                        settings.allowContentAccess = false
                        settings.allowFileAccessFromFileURLs = true
                        settings.allowUniversalAccessFromFileURLs = false
                        val epubRoot = File(context.cacheDir, "gatsu-epub-${uri.hashCode()}").canonicalFile.toPath()
                        webViewClient = object : WebViewClient() {
                            override fun shouldOverrideUrlLoading(
                                view: WebView,
                                request: android.webkit.WebResourceRequest
                            ): Boolean {
                                val target = request.url
                                val localPath = target.path ?: return true
                                return target.scheme != "file" ||
                                    !runCatching { File(localPath).canonicalFile.toPath().startsWith(epubRoot) }
                                        .getOrDefault(false)
                            }
                        }
                    }
                },
                update = { it.loadUrl(chapters[chapterIndex].toURI().toString()) },
                modifier = Modifier.weight(1f)
            )
        }
    }
}

@Composable
private fun OfficeXmlReader(context: Context, uri: Uri, kind: String) {
    var pages by remember(uri) { mutableStateOf(emptyList<File>()) }
    var pageIndex by remember(uri) { mutableIntStateOf(0) }
    var error by remember(uri) { mutableStateOf(false) }
    LaunchedEffect(uri) {
        try {
            pages = withContext(Dispatchers.IO) {
                val extension = nameForOfficeKind(kind)
                val source = File(context.cacheDir, "gatsu-office-${uri.hashCode()}.$extension")
                context.contentResolver.openInputStream(uri)?.use {
                    copyBounded(it, source, 512L * 1024 * 1024)
                } ?: error("No se pudo abrir el documento")
                val output = File(context.cacheDir, "gatsu-office-output-${uri.hashCode()}").apply {
                    deleteRecursively()
                    mkdirs()
                }
                val rendered = Odr.open(source.absolutePath).use { decoded ->
                    Html.translate(decoded, HtmlConfig()).use { service ->
                        service.bringOffline(output.absolutePath)
                            .pages()
                            .map { File(it.path).canonicalFile }
                    }
                }
                val outputRoot = output.canonicalFile.toPath()
                check(rendered.isNotEmpty() && rendered.all {
                    it.toPath().startsWith(outputRoot) && it.isFile
                }) { "No se pudieron generar páginas locales" }
                rendered
            }
            pageIndex = 0
        } catch (_: Exception) {
            error = true
        }
    }
    if (pages.isNotEmpty()) {
        Column(Modifier.fillMaxSize()) {
            Row(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 8.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                TextButton(enabled = pageIndex > 0, onClick = { pageIndex-- }) {
                    Text("Anterior")
                }
                Text("${pageIndex + 1} / ${pages.size}", style = MaterialTheme.typography.labelMedium)
                TextButton(enabled = pageIndex < pages.lastIndex, onClick = { pageIndex++ }) {
                    Text("Siguiente")
                }
            }
            AndroidView(
                factory = { viewContext ->
                    WebView(viewContext).apply {
                        settings.javaScriptEnabled = false
                        settings.domStorageEnabled = false
                        settings.allowFileAccess = true
                        settings.allowContentAccess = false
                        settings.allowFileAccessFromFileURLs = true
                        settings.allowUniversalAccessFromFileURLs = false
                        settings.builtInZoomControls = true
                        settings.displayZoomControls = false
                        settings.useWideViewPort = true
                        val officeRoot = File(context.cacheDir, "gatsu-office-output-${uri.hashCode()}").canonicalFile.toPath()
                        webViewClient = object : WebViewClient() {
                            override fun shouldOverrideUrlLoading(
                                view: WebView,
                                request: android.webkit.WebResourceRequest
                            ): Boolean {
                                val target = request.url
                                val localPath = target.path ?: return true
                                return target.scheme != "file" ||
                                    !runCatching { File(localPath).canonicalFile.toPath().startsWith(officeRoot) }
                                        .getOrDefault(false)
                            }
                        }
                    }
                },
                update = { it.loadUrl(pages[pageIndex].toURI().toString()) },
                modifier = Modifier.weight(1f)
            )
        }
    } else if (error) {
        CenterMessage("No se pudo renderizar el documento Office.")
    } else {
        Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            CircularProgressIndicator()
        }
    }
}

@Composable
private fun UnsupportedReader(kind: DocumentKind) {
    val message = when (kind) {
        DocumentKind.DOC -> "El formato DOC binario no está soportado. Convierte el documento a DOCX."
        else -> "Este formato no está implementado todavía."
    }
    CenterMessage(message)
}

@Composable
private fun CenterMessage(message: String) {
    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        Text(message, modifier = Modifier.padding(24.dp))
    }
}

private fun nameForOfficeKind(kind: String): String =
    when (kind) {
        "word" -> "docx"
        "excel" -> "xlsx"
        "powerpoint" -> "pptx"
        "odt" -> "odt"
        "ods" -> "ods"
        "odp" -> "odp"
        "xls" -> "xls"
        "ppt" -> "ppt"
        else -> "office"
    }

private fun resolveName(context: Context, uri: Uri): String {
    return try {
        context.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use { cursor ->
            if (cursor.moveToFirst()) cursor.getString(0) else uri.lastPathSegment ?: "Documento"
        } ?: uri.lastPathSegment ?: "Documento"
    } catch (_: Exception) { uri.lastPathSegment ?: "Documento" }
}

private fun extractZipImages(context: Context, uri: Uri): List<File> {
    val result = mutableListOf<File>()
    val directory = File(context.cacheDir, "gatsu-cbz-${uri.hashCode()}").apply { mkdirs() }
    directory.listFiles()?.forEach { it.delete() }
    try {
        context.contentResolver.openInputStream(uri)?.use { input ->
            ZipInputStream(input).use { zip ->
                var totalBytes = 0L
                while (true) {
                    val entry = zip.nextEntry ?: break
                    if (result.size >= 20_000 || totalBytes >= 1024L * 1024 * 1024) {
                        error("Comic archive exceeds extraction limits")
                    }
                    if (!entry.isDirectory && entry.name.lowercase().let {
                            it.endsWith(".jpg") || it.endsWith(".jpeg") || it.endsWith(".png") ||
                                it.endsWith(".webp") || it.endsWith(".gif") || it.endsWith(".svg")
                        }) {
                        val fileName = entry.name.substringAfterLast('/').ifBlank { "page-${result.size}.jpg" }
                        val file = File(directory, "${result.size.toString().padStart(5, '0')}-$fileName")
                        var entryBytes = 0L
                        FileOutputStream(file).use { output ->
                            val buffer = ByteArray(64 * 1024)
                            while (true) {
                                val count = zip.read(buffer)
                                if (count < 0) break
                                entryBytes += count
                                totalBytes += count
                                if (entryBytes > 128L * 1024 * 1024 || totalBytes > 1024L * 1024 * 1024) {
                                    error("Comic archive exceeds extraction limits")
                                }
                                output.write(buffer, 0, count)
                            }
                        }
                        result += file
                    }
                }
            }
        }
    } catch (_: Exception) {
        directory.deleteRecursively()
        return emptyList()
    }
    return result.sortedBy { it.name }
}

private fun extractZipSafely(source: File, outputDirectory: File) {
    val canonicalRoot = outputDirectory.canonicalFile.toPath()
    var entryCount = 0
    var totalBytes = 0L
    ZipInputStream(source.inputStream().buffered()).use { zip ->
        while (true) {
            val entry = zip.nextEntry ?: break
            entryCount++
            check(entryCount <= 20_000) { "EPUB contains too many entries" }
            val destination = File(outputDirectory, entry.name).canonicalFile
            check(destination.toPath().startsWith(canonicalRoot)) { "EPUB contains an invalid entry path" }
            if (entry.isDirectory) {
                destination.mkdirs()
                continue
            }
            destination.parentFile?.mkdirs()
            var entryBytes = 0L
            destination.outputStream().buffered().use { output ->
                val buffer = ByteArray(64 * 1024)
                while (true) {
                    val count = zip.read(buffer)
                    if (count < 0) break
                    entryBytes += count
                    totalBytes += count
                    check(entryBytes <= 128L * 1024 * 1024 && totalBytes <= 1024L * 1024 * 1024) {
                        "EPUB exceeds extraction limits"
                    }
                    output.write(buffer, 0, count)
                }
            }
        }
    }
}

private fun copyBounded(input: java.io.InputStream, destination: File, maxBytes: Long) {
    var totalBytes = 0L
    destination.outputStream().buffered().use { output ->
        val buffer = ByteArray(64 * 1024)
        while (true) {
            val count = input.read(buffer)
            if (count < 0) break
            totalBytes += count
            check(totalBytes <= maxBytes) { "Document exceeds the local processing limit" }
            output.write(buffer, 0, count)
        }
    }
}
