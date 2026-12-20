package com.evrx.gatsu.ui.screens

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.evrx.gatsu.data.PreferencesRepository
import kotlinx.coroutines.launch

@Composable
fun SettingsScreen(repository: PreferencesRepository) {
    val prefs by repository.preferences.collectAsState(initial = null)
    val scope = rememberCoroutineScope()
    var themeExpanded by remember { mutableStateOf(false) }

    Column(
        Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(20.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Text("Configuración", style = MaterialTheme.typography.headlineMedium)

        Text("Apariencia", style = MaterialTheme.typography.titleMedium)
        Card(Modifier.fillMaxWidth()) {
            Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                RowSetting("Tema") {
                    val theme = prefs?.theme ?: "system"
                    Box {
                        OutlinedButton(onClick = { themeExpanded = true }) {
                            Text(themeLabel(theme))
                        }
                        DropdownMenu(expanded = themeExpanded, onDismissRequest = { themeExpanded = false }) {
                            listOf("system" to "Automático", "light" to "Claro", "dark" to "Oscuro").forEach {
                                DropdownMenuItem(text = { Text(it.second) }, onClick = {
                                    scope.launch { repository.setTheme(it.first) }
                                    themeExpanded = false
                                })
                            }
                        }
                    }
                }
            }
        }

        Text("Lectura", style = MaterialTheme.typography.titleMedium)
        Card(Modifier.fillMaxWidth()) {
            Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                RowSetting("Orientación") {
                    Segmented(prefs?.orientation ?: "vertical", listOf("vertical" to "Vertical", "horizontal" to "Horizontal")) {
                        scope.launch { repository.setOrientation(it) }
                    }
                }
                RowSetting("Dirección") {
                    Segmented(prefs?.direction ?: "ltr", listOf("ltr" to "LTR", "rtl" to "RTL")) {
                        scope.launch { repository.setDirection(it) }
                    }
                }
                RowSetting("Espaciado") {
                    Segmented(prefs?.spacing ?: "normal", listOf("compact" to "Compacto", "normal" to "Normal", "none" to "Sin separación")) {
                        scope.launch { repository.setSpacing(it) }
                    }
                }
                RowSetting("Modo continuo") {
                    Switch(
                        checked = prefs?.continuous ?: false,
                        onCheckedChange = { scope.launch { repository.setContinuous(it) } }
                    )
                }
            }
        }

        Text("Archivos", style = MaterialTheme.typography.titleMedium)
        Card(Modifier.fillMaxWidth()) {
            Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                RowSetting("Preguntar para reanudar") {
                    Switch(
                        checked = prefs?.resume ?: true,
                        onCheckedChange = { scope.launch { repository.setResume(it) } }
                    )
                }
                RowSetting("Recordar última carpeta") {
                    Switch(
                        checked = prefs?.rememberFolder ?: true,
                        onCheckedChange = { scope.launch { repository.setRememberFolder(it) } }
                    )
                }
            }
        }

        Text("Acerca de", style = MaterialTheme.typography.titleMedium)
        Card(Modifier.fillMaxWidth()) {
            Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text("Gatsu 1.0.0")
                Text("Lee, explora y organiza documentos localmente.", style = MaterialTheme.typography.bodyMedium)
                Text("Licencias compatibles, sin publicidad ni cuentas.", style = MaterialTheme.typography.bodySmall)
            }
        }
    }
}

@Composable
private fun RowSetting(label: String, control: @Composable () -> Unit) {
    Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Text(label)
        Box(Modifier.fillMaxWidth(), contentAlignment = androidx.compose.ui.Alignment.CenterEnd) {
            control()
        }
    }
}

@Composable
private fun Segmented(selected: String, options: List<Pair<String, String>>, onSelected: (String) -> Unit) {
    Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
        options.forEach { option ->
            FilterChip(
                selected = selected == option.first,
                onClick = { onSelected(option.first) },
                label = { Text(option.second) }
            )
        }
    }
}

private fun themeLabel(value: String) = when (value) {
    "light" -> "Claro"
    "dark" -> "Oscuro"
    else -> "Automático"
}
