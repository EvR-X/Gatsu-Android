package com.evrx.gatsu.ui.screens

import android.content.Intent
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.documentfile.provider.DocumentFile
import androidx.navigation.NavController
import com.evrx.gatsu.util.detectKind
import com.evrx.gatsu.data.PreferencesRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

data class ExplorerItem(
    val file: DocumentFile,
    val uri: Uri,
    val name: String,
    val isDirectory: Boolean,
    val size: Long
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ExploreScreen(navController: NavController) {
    val context = LocalContext.current
    val preferencesRepository = remember { PreferencesRepository(context) }
    val preferences by preferencesRepository.preferences.collectAsState(initial = null)
    val scope = rememberCoroutineScope()
    var rootUri by remember { mutableStateOf<Uri?>(null) }
    val folderStack = remember { mutableStateListOf<DocumentFile>() }
    var entries by remember { mutableStateOf(emptyList<ExplorerItem>()) }
    var search by remember { mutableStateOf("") }
    var sortBy by remember { mutableStateOf("Nombre") }
    var filter by remember { mutableStateOf("Todos") }

    LaunchedEffect(preferences?.lastFolder, preferences?.rememberFolder) {
        val saved = preferences?.lastFolder
        if (rootUri == null && saved != null && preferences?.rememberFolder == true) {
            runCatching { Uri.parse(saved) }.getOrNull()?.let { uri ->
                val folder = DocumentFile.fromTreeUri(context, uri)
                if (folder?.canRead() == true) {
                    rootUri = uri
                    folderStack.clear()
                    folderStack.add(folder)
                }
            }
        }
    }

    val treeLauncher = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocumentTree()) { uri ->
        uri?.let {
            try {
                context.contentResolver.takePersistableUriPermission(it, Intent.FLAG_GRANT_READ_URI_PERMISSION)
            } catch (_: SecurityException) { }
            rootUri = it
            DocumentFile.fromTreeUri(context, it)?.let { folder ->
                folderStack.clear()
                folderStack.add(folder)
            }
            scope.launch { preferencesRepository.setLastFolder(it.toString()) }
        }
    }
    val fileLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocument()
    ) { uri ->
        uri?.let {
            try {
                context.contentResolver.takePersistableUriPermission(it, Intent.FLAG_GRANT_READ_URI_PERMISSION)
            } catch (_: SecurityException) { }
            navController.navigate("reader/${Uri.encode(it.toString())}")
        }
    }

    LaunchedEffect(folderStack.lastOrNull(), sortBy) {
        folderStack.lastOrNull()?.let { folder ->
            entries = withContext(Dispatchers.IO) {
                val loaded = folder.listFiles().mapNotNull { file ->
                    file.uri?.let { ExplorerItem(file, it, file.name ?: "Sin nombre", file.isDirectory, file.length()) }
                }
                val directories = loaded.filter { it.isDirectory }
                val documents = loaded.filterNot { it.isDirectory }
                directories.sortedBy { it.name.lowercase() } + when (sortBy) {
                    "Fecha" -> documents.sortedByDescending { it.file.lastModified() }
                    "Tamaño" -> documents.sortedByDescending { it.size }
                    else -> documents.sortedBy { it.name.lowercase() }
                }
            }
        }
    }

    fun openFolder(uri: Uri) {
        entries.firstOrNull { it.uri == uri }?.file?.let { folderStack.add(it) }
    }

    val filtered = entries.filter { item ->
        val matchesSearch = item.name.contains(search, ignoreCase = true)
        val matchesFilter = when (filter) {
            "Todos" -> true
            "PDF" -> item.name.endsWith(".pdf", true)
            "EPUB" -> item.name.endsWith(".epub", true)
            "CBZ/CBR" -> item.name.endsWith(".cbz", true) || item.name.endsWith(".cbr", true)
            "Office" -> item.name.lowercase().let {
                it.endsWith(".doc") || it.endsWith(".docx") ||
                it.endsWith(".xls") || it.endsWith(".xlsx") ||
                it.endsWith(".ppt") || it.endsWith(".pptx") ||
                it.endsWith(".odt") || it.endsWith(".ods") || it.endsWith(".odp")
            }
            "TXT" -> item.name.endsWith(".txt", true)
            "Imágenes" -> detectKind(item.name, null).name == "IMAGE"
            else -> true
        }
        matchesSearch && (item.isDirectory || matchesFilter)
    }

    Column(Modifier.fillMaxSize().padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Text("Explorar", style = MaterialTheme.typography.headlineMedium)
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Button(onClick = { treeLauncher.launch(null) }) {
                Icon(Icons.Filled.CreateNewFolder, contentDescription = null)
                Spacer(Modifier.width(8.dp))
                Text("Elegir carpeta")
            }
            OutlinedButton(onClick = {
                fileLauncher.launch(arrayOf(
                        "*/*"
                ))
            }) {
                Icon(Icons.Filled.InsertDriveFile, contentDescription = null)
                Spacer(Modifier.width(8.dp))
                Text("Archivo")
            }
        }

        if (rootUri == null || folderStack.isEmpty()) {
            Card(Modifier.fillMaxWidth()) {
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Selecciona una ubicación")
                    Text(
                        "Usa la carpeta de Android para autorizar Gatsu a leer únicamente la ubicación que elijas.",
                        style = MaterialTheme.typography.bodyMedium
                    )
                }
            }
        } else {
            OutlinedTextField(
                value = search,
                onValueChange = { search = it },
                leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null) },
                placeholder = { Text("Buscar") },
                modifier = Modifier.fillMaxWidth(),
                singleLine = true
            )
            Row(
                modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                var sortExpanded by remember { mutableStateOf(false) }
                Box {
                    FilterChip(selected = true, onClick = { sortExpanded = true }, label = { Text("Orden: $sortBy") })
                    DropdownMenu(expanded = sortExpanded, onDismissRequest = { sortExpanded = false }) {
                        listOf("Nombre", "Fecha", "Tamaño").forEach { sort ->
                            DropdownMenuItem(text = { Text(sort) }, onClick = {
                                sortBy = sort
                                sortExpanded = false
                            })
                        }
                    }
                }
                if (folderStack.size > 1) {
                    TextButton(onClick = { folderStack.removeAt(folderStack.lastIndex) }) { Text("Atrás") }
                }
                var expanded by remember { mutableStateOf(false) }
                Box {
                    FilterChip(selected = filter != "Todos", onClick = { expanded = true }, label = { Text(filter) })
                    DropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
                        listOf("Todos", "PDF", "EPUB", "CBZ/CBR", "Office", "TXT", "Imágenes").forEach {
                            DropdownMenuItem(text = { Text(it) }, onClick = { filter = it; expanded = false })
                        }
                    }
                }
            }

            LazyColumn(verticalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.weight(1f)) {
                items(filtered, key = { it.uri.toString() }) { item ->
                    Surface(
                        modifier = Modifier.fillMaxWidth().clickable {
                            if (item.isDirectory) openFolder(item.uri)
                            else navController.navigate("reader/${Uri.encode(item.uri.toString())}")
                        },
                        shape = MaterialTheme.shapes.large,
                        tonalElevation = 1.dp
                    ) {
                        Row(Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                if (item.isDirectory) Icons.Filled.Folder else Icons.Filled.Description,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary
                            )
                            Spacer(Modifier.width(12.dp))
                            Column(Modifier.weight(1f)) {
                                Text(item.name, maxLines = 1)
                                if (!item.isDirectory) {
                                    val kind = detectKind(item.name, null)
                                    Text(
                                        "${kind.label} · ${formatSize(item.size)} · ${item.file.lastModified().let { java.text.SimpleDateFormat("dd MMM yyyy", java.util.Locale.getDefault()).format(java.util.Date(it)) }}",
                                        style = MaterialTheme.typography.bodySmall
                                    )
                                }
                            }
                        }
                    }
                }
                if (filtered.isEmpty()) {
                    item { Text("No hay archivos que coincidan.", modifier = Modifier.padding(16.dp)) }
                }
            }
        }
    }
}

private fun formatSize(size: Long): String =
    when {
        size < 1024 -> "$size B"
        size < 1024 * 1024 -> "${size / 1024} KB"
        else -> "${size / (1024 * 1024)} MB"
    }
