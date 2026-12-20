package com.evrx.gatsu.ui.screens

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.Description
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.navigation.NavController
import com.evrx.gatsu.data.GatsuDatabase
import com.evrx.gatsu.util.detectKind
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun RecentScreen(navController: NavController) {
    val context = LocalContext.current
    val recent by GatsuDatabase.get(context).documentDao().observeRecent()
        .collectAsState(initial = emptyList())

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Recientes") },
                navigationIcon = {
                    IconButton(onClick = { navController.popBackStack() }) {
                        Icon(Icons.Filled.ArrowBack, contentDescription = "Volver")
                    }
                }
            )
        }
    ) { padding ->
        if (recent.isEmpty()) {
            Box(Modifier.fillMaxSize().padding(padding), contentAlignment = Alignment.Center) {
                Text("Todavía no has abierto documentos.")
            }
        } else {
            LazyColumn(
                modifier = Modifier.fillMaxSize().padding(padding),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(recent, key = { it.uri }) { document ->
                    Surface(
                        modifier = Modifier.fillMaxWidth().clickable {
                            navController.navigate("reader/${android.net.Uri.encode(document.uri)}")
                        },
                        shape = MaterialTheme.shapes.large,
                        tonalElevation = 1.dp
                    ) {
                        Row(Modifier.padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Filled.Description, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                            Spacer(Modifier.width(12.dp))
                            Column(Modifier.weight(1f)) {
                                Text(document.name, maxLines = 1)
                                Text(
                                    "${detectKind(document.name, document.mimeType).label} · " +
                                        SimpleDateFormat("dd MMM yyyy, HH:mm", Locale.getDefault())
                                            .format(Date(document.lastOpenedAt)),
                                    style = MaterialTheme.typography.bodySmall
                                )
                            }
                            if (document.pageCount > 0) {
                                Text("${(document.lastPage + 1).coerceAtMost(document.pageCount)}/${document.pageCount}")
                            }
                        }
                    }
                }
            }
        }
    }
}
