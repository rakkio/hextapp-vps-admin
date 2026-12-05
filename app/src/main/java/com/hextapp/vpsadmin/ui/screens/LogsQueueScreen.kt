package com.hextapp.vpsadmin.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.hextapp.vpsadmin.data.VpsStatusData
import com.hextapp.vpsadmin.ui.theme.DangerRed
import com.hextapp.vpsadmin.ui.theme.PrimaryCyan
import com.hextapp.vpsadmin.ui.theme.SecondaryEmerald
import com.hextapp.vpsadmin.ui.theme.SurfaceVariantDark
import com.hextapp.vpsadmin.ui.theme.WarningAmber

@Composable
fun LogsQueueScreen(
    status: VpsStatusData?,
    selectedVps: String,
    onSelectVps: (String) -> Unit,
    onRetrySeen: (String) -> Unit,
    onRetryJob: (String) -> Unit,
    onClearAllFailed: () -> Unit,
) {
    val clipboard = LocalClipboardManager.current
    val nodes = status?.nodes.orEmpty()
    val currentNode = nodes.firstOrNull { it.id == selectedVps }
    val currentLogs = currentNode?.logs.orEmpty()
    val jobs = status?.jobs.orEmpty()
    val failedItems = status?.recentFailed.orEmpty()
    var logLevel by remember { mutableStateOf("ALL") }
    var logQuery by remember { mutableStateOf("") }
    var copiedFeedback by remember { mutableStateOf(false) }
    var confirmClearFailed by remember { mutableStateOf(false) }

    val filteredLogs = currentLogs.takeLast(120).filter { line ->
        val levelMatch = when (logLevel) {
            "ERROR" -> line.contains("ERROR", ignoreCase = true) || line.contains("Traceback", ignoreCase = true) || line.contains("failed", ignoreCase = true) || line.contains("✖")
            "WARN" -> line.contains("WARN", ignoreCase = true) || line.contains("stalled", ignoreCase = true)
            "OK" -> line.contains("CREATED", ignoreCase = true) || line.contains("UPDATED", ignoreCase = true) || line.contains("Uploading", ignoreCase = true)
            "INFO" -> line.contains("INFO", ignoreCase = true)
            else -> true
        }
        val queryMatch = logQuery.isBlank() || line.contains(logQuery, ignoreCase = true)
        levelMatch && queryMatch
    }

    LaunchedEffect(copiedFeedback) {
        if (copiedFeedback) {
            kotlinx.coroutines.delay(2000)
            copiedFeedback = false
        }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column {
                    Text("Logs en vivo", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    Text(
                        text = "Mostrando ${filteredLogs.size} de ${currentLogs.size} líneas",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                FilledTonalButton(
                    onClick = {
                        clipboard.setText(AnnotatedString(filteredLogs.joinToString("\n")))
                        copiedFeedback = true
                    },
                    enabled = filteredLogs.isNotEmpty(),
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                ) {
                    Icon(Icons.Default.ContentCopy, contentDescription = null, modifier = Modifier.size(15.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(if (copiedFeedback) "Copiado" else "Copiar", style = MaterialTheme.typography.labelSmall)
                }
            }
            Spacer(modifier = Modifier.height(8.dp))
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                (nodes.map { it.id }.ifEmpty { listOf("vps1", "vps2", "vps3", "vps4", "vps5") }).forEach { vpsId ->
                    FilterChip(
                        selected = selectedVps == vpsId,
                        onClick = { onSelectVps(vpsId) },
                        label = { Text(vpsId.uppercase()) },
                    )
                }
            }
            Spacer(modifier = Modifier.height(6.dp))
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                listOf("ALL", "OK", "ERROR", "WARN", "INFO").forEach { lvl ->
                    FilterChip(
                        selected = logLevel == lvl,
                        onClick = { logLevel = lvl },
                        label = { Text(lvl) },
                    )
                }
            }
            Spacer(modifier = Modifier.height(6.dp))
            OutlinedTextField(
                value = logQuery,
                onValueChange = { logQuery = it },
                label = { Text("Buscar en logs") },
                leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
                trailingIcon = {
                    if (logQuery.isNotBlank()) {
                        IconButton(onClick = { logQuery = "" }) {
                            Icon(Icons.Default.Close, contentDescription = "Limpiar")
                        }
                    }
                },
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
            )
        }

        item {
            Surface(
                color = MaterialTheme.colorScheme.surface.copy(alpha = 0.80f),
                shape = RoundedCornerShape(14.dp),
                border = BorderStroke(1.dp, PrimaryCyan.copy(alpha = 0.22f)),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    if (filteredLogs.isEmpty()) {
                        Text(
                            "Sin líneas coincidentes en scheduler.log",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    } else {
                        filteredLogs.forEach { line ->
                            val lineColor = when {
                                line.contains("ERROR", ignoreCase = true) || line.contains("failed", ignoreCase = true) || line.contains("✖") -> DangerRed
                                line.contains("WARN", ignoreCase = true) -> WarningAmber
                                line.contains("CREATED", ignoreCase = true) || line.contains("UPDATED", ignoreCase = true) -> SecondaryEmerald
                                line.contains("Uploading", ignoreCase = true) || line.contains("Downloading", ignoreCase = true) -> PrimaryCyan
                                else -> MaterialTheme.colorScheme.onSurfaceVariant
                            }
                            Text(
                                text = line,
                                fontFamily = FontFamily.Monospace,
                                fontSize = 11.sp,
                                lineHeight = 14.sp,
                                color = lineColor,
                            )
                        }
                    }
                }
            }
        }

        val nx6rHistory = currentNode?.nx6rTelemetry.orEmpty().reversed()
        if (nx6rHistory.isNotEmpty()) {
            item {
                Text("Telemetría NX6R (${selectedVps.uppercase()})", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
            }
            items(nx6rHistory) { tel ->
                val rawMb = tel.rawBytes / (1024.0 * 1024.0)
                val outMb = tel.outBytes / (1024.0 * 1024.0)
                val saved = if (tel.rawBytes > 0) ((tel.rawBytes - tel.outBytes) * 100.0 / tel.rawBytes) else 0.0
                Surface(color = SurfaceVariantDark, shape = RoundedCornerShape(10.dp), modifier = Modifier.fillMaxWidth()) {
                    Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(tel.file, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        Text(
                            text = "${"%.1f".format(rawMb)} MiB → ${"%.1f".format(outMb)} MiB (${"%.1f".format(saved)}% ahorro) • ${tel.profile} • ${tel.chunks} chunks",
                            style = MaterialTheme.typography.labelSmall,
                            color = SecondaryEmerald,
                        )
                    }
                }
            }
        }

        item {
            Text("Trabajos manuales recientes (${jobs.size})", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
        }

        items(jobs, key = { it.id }) { job ->
            val label = job.title ?: job.url ?: job.magnet?.take(48) ?: job.id
            val statusColor = when (job.status) {
                "done" -> SecondaryEmerald
                "failed" -> DangerRed
                "processing" -> PrimaryCyan
                else -> WarningAmber
            }
            Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface.copy(alpha = 0.78f))) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(label, maxLines = 1, overflow = TextOverflow.Ellipsis, fontWeight = FontWeight.Medium)
                        Text(
                            text = "${job.targetVps.uppercase()} • ${job.platform} • ${job.status}",
                            style = MaterialTheme.typography.labelSmall,
                            color = statusColor,
                        )
                        if (!job.error.isNullOrBlank()) {
                            Text(job.error, style = MaterialTheme.typography.labelSmall, color = DangerRed, maxLines = 2)
                        }
                    }
                    if (job.status == "failed") {
                        IconButton(onClick = { onRetryJob(job.id) }) {
                            Icon(Icons.Default.Refresh, contentDescription = "Reintentar job", tint = PrimaryCyan)
                        }
                    }
                }
            }
        }

        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text("Fallos en pipeline_seen (${failedItems.size})", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                if (failedItems.isNotEmpty()) {
                    TextButton(onClick = { confirmClearFailed = true }) {
                        Text("Limpiar todos", color = WarningAmber)
                    }
                }
            }
        }

        items(failedItems, key = { it.id }) { item ->
            Surface(color = SurfaceVariantDark, shape = RoundedCornerShape(10.dp), modifier = Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier.padding(12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(item.title ?: item.id, maxLines = 1, overflow = TextOverflow.Ellipsis, fontWeight = FontWeight.Medium)
                        if (!item.error.isNullOrBlank()) {
                            Text(item.error, style = MaterialTheme.typography.labelSmall, color = DangerRed, maxLines = 2)
                        }
                    }
                    IconButton(onClick = { onRetrySeen(item.id) }) {
                        Icon(Icons.Default.Refresh, contentDescription = "Reintentar", tint = PrimaryCyan)
                    }
                }
            }
        }
    }

    if (confirmClearFailed) {
        AlertDialog(
            onDismissRequest = { confirmClearFailed = false },
            title = { Text("Limpiar fallos") },
            text = { Text("¿Eliminar todos los registros fallidos en pipeline_seen para reintentarlos en el próximo ciclo?") },
            confirmButton = {
                Button(
                    onClick = {
                        confirmClearFailed = false
                        onClearAllFailed()
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = WarningAmber, contentColor = Color.Black),
                ) {
                    Text("Limpiar")
                }
            },
            dismissButton = {
                TextButton(onClick = { confirmClearFailed = false }) {
                    Text("Cancelar")
                }
            },
        )
    }
}
