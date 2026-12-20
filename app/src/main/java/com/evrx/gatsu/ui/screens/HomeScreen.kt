package com.evrx.gatsu.ui.screens

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.FolderOpen
import androidx.compose.material.icons.filled.MenuBook
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.core.net.toUri
import androidx.navigation.NavController
import com.evrx.gatsu.data.GatsuDatabase
import com.evrx.gatsu.util.DocumentKind
import com.evrx.gatsu.util.detectKind
import java.text.SimpleDateFormat
import java.util.*

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HomeScreen(navController: NavController) {
    val context = LocalContext.current
    val recent by GatsuDatabase.get(context).documentDao().observeRecent()
        .collectAsState(initial = emptyList())

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(20.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        Icon(Icons.Filled.MenuBook, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(38.dp))
                        Text("Gatsu", style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.SemiBold)
                    }
                    Text("Lee. Explora. Organiza.", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                IconButton(onClick = { navController.navigate("settings") }) {
                    Icon(Icons.Filled.Settings, contentDescription = "Configuración")
                }
            }
        }

        if (recent.isNotEmpty()) {
            val first = recent.first()
            item {
                Text("Continuar leyendo", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Medium)
                Spacer(Modifier.height(8.dp))
                ElevatedCard(
                    onClick = { navController.navigate("reader/${android.net.Uri.encode(first.uri)}") },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(first.name, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Medium)
                        if (first.pageCount > 0) {
                            val progress = (first.lastPage + 1).coerceAtMost(first.pageCount).toFloat() / first.pageCount
                            LinearProgressIndicator(progress = { progress }, modifier = Modifier.fillMaxWidth())
                            Text("Página ${first.lastPage + 1} de ${first.pageCount}", style = MaterialTheme.typography.bodySmall)
                        } else {
                            Text(detectKind(first.name, first.mimeType).label, style = MaterialTheme.typography.bodySmall)
                        }
                    }
                }
            }
        }

        item {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text("Recientes", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Medium)
                if (recent.isNotEmpty()) TextButton(onClick = { navController.navigate("recent") }) { Text("Ver todos") }
            }
        }

        if (recent.isEmpty()) {
            item {
                Card(modifier = Modifier.fillMaxWidth()) {
                    Column(Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        Icon(Icons.Filled.FolderOpen, contentDescription = null)
                        Text("Aún no hay documentos recientes")
                        Text("Selecciona un archivo para comenzar.", style = MaterialTheme.typography.bodySmall)
                        Button(onClick = { navController.navigate("explore") }) { Text("Abrir explorador") }
                    }
                }
            }
        } else {
            items(recent.take(8), key = { it.uri }) { document ->
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { navController.navigate("reader/${android.net.Uri.encode(document.uri)}") },
                    shape = MaterialTheme.shapes.large,
                    tonalElevation = 1.dp
                ) {
                    Row(Modifier.padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Filled.Description, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                        Spacer(Modifier.width(12.dp))
                        Column(Modifier.weight(1f)) {
                            Text(document.name, maxLines = 1)
                            val date = SimpleDateFormat("dd MMM · HH:mm", Locale.getDefault()).format(Date(document.lastOpenedAt))
                            Text("${detectKind(document.name, document.mimeType).label} · $date", style = MaterialTheme.typography.bodySmall)
                        }
                    }
                }
            }
        }
    }
}
