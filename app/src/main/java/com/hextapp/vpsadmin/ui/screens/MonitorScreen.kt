package com.hextapp.vpsadmin.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CleaningServices
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.Layers
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Terminal
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.hextapp.vpsadmin.data.QbtTorrent
import com.hextapp.vpsadmin.data.VpsNode
import com.hextapp.vpsadmin.data.VpsStatusData
import com.hextapp.vpsadmin.ui.theme.AccentPurple
import com.hextapp.vpsadmin.ui.theme.DangerRed
import com.hextapp.vpsadmin.ui.theme.PrimaryCyan
import com.hextapp.vpsadmin.ui.theme.SecondaryEmerald
import com.hextapp.vpsadmin.ui.theme.SurfaceVariantDark
import com.hextapp.vpsadmin.ui.theme.WarningAmber

@Composable
fun MonitorScreen(
    status: VpsStatusData?,
    onCancelTorrent: (vpsId: String, hash: String) -> Unit,
    onPurgeStalled: (vpsId: String) -> Unit,
    onRunNow: (vpsId: String) -> Unit,
    onRunAll: () -> Unit,
    onPurgeAll: () -> Unit,
    onClearFailedDb: () -> Unit,
    onRepackNx6r: (vpsId: String) -> Unit = {},
    onOpenLogs: (vpsId: String) -> Unit = {},
) {
    val nodes = status?.nodes.orEmpty()
    val uploadedCount = status?.seenCounts?.get("uploaded") ?: 0
    val failedCount = status?.seenCounts?.get("failed") ?: 0
    val fleetDlKBs = nodes.sumOf { n -> n.torrents.sumOf { it.dlSpeedKBs } }
    val fleetDlLabel = if (fleetDlKBs >= 1024) "${"%.1f".format(fleetDlKBs / 1024f)} MB/s" else "$fleetDlKBs KB/s"
    val totalTorrents = nodes.sumOf { it.torrents.size }

    var torrentQuery by remember { mutableStateOf("") }
    var nodeFilter by remember { mutableStateOf("ALL") }
    var confirmAction by remember { mutableStateOf<Pair<String, () -> Unit>?>(null) }

    val filteredNodes = remember(nodes, nodeFilter) {
        when (nodeFilter) {
            "ONLINE" -> nodes.filter { it.status == "online" }
            "OFFLINE" -> nodes.filter { it.status != "online" }
            "ACTIVE" -> nodes.filter { it.torrents.isNotEmpty() }
            else -> nodes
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
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                SummaryChip("24h Subidos", "${status?.uploaded24h ?: 0}", SecondaryEmerald, Modifier.weight(1f))
                SummaryChip("Total OK", "$uploadedCount", PrimaryCyan, Modifier.weight(1f))
                SummaryChip("Fallos", "$failedCount", if (failedCount > 0) WarningAmber else PrimaryCyan, Modifier.weight(1f))
            }
        }

        item {
            Surface(
                color = MaterialTheme.colorScheme.surface.copy(alpha = 0.72f),
                shape = RoundedCornerShape(14.dp),
                border = BorderStroke(1.dp, PrimaryCyan.copy(alpha = 0.25f)),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = "Flota: $fleetDlLabel • $totalTorrents torrents activos",
                        style = MaterialTheme.typography.labelMedium,
                        color = PrimaryCyan,
                        fontWeight = FontWeight.SemiBold,
                    )
                    val avgCpu = if (nodes.isNotEmpty()) nodes.map { it.cpuPercent }.average() else 0.0
                    Text(
                        text = "CPU med ${"%.0f".format(avgCpu)}%",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        }

        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                FilledTonalButton(
                    onClick = onRunAll,
                    modifier = Modifier.weight(1f),
                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 6.dp),
                ) {
                    Text("Ejecutar todos", maxLines = 1, style = MaterialTheme.typography.labelSmall)
                }
                OutlinedButton(
                    onClick = {
                        confirmAction = "Purgar torrents parados en todos los VPS?" to onPurgeAll
                    },
                    modifier = Modifier.weight(1f),
                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 6.dp),
                ) {
                    Text("Purgar todos", maxLines = 1, style = MaterialTheme.typography.labelSmall)
                }
                OutlinedButton(
                    onClick = {
                        confirmAction = "Limpiar registros fallidos en pipeline_seen?" to onClearFailedDb
                    },
                    modifier = Modifier.weight(1f),
                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 6.dp),
                ) {
                    Text("Limpiar fallos", maxLines = 1, style = MaterialTheme.typography.labelSmall)
                }
            }
        }

        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                listOf(
                    "ALL" to "Todos (${nodes.size})",
                    "ONLINE" to "Online (${nodes.count { it.status == "online" }})",
                    "ACTIVE" to "Descargando (${nodes.count { it.torrents.isNotEmpty() }})",
                    "OFFLINE" to "Offline (${nodes.count { it.status != "online" }})",
                ).forEach { (key, label) ->
                    FilterChip(
                        selected = nodeFilter == key,
                        onClick = { nodeFilter = key },
                        label = { Text(label, style = MaterialTheme.typography.labelSmall) },
                    )
                }
            }
        }

        item {
            OutlinedTextField(
                value = torrentQuery,
                onValueChange = { torrentQuery = it },
                label = { Text("Filtrar torrents activos") },
                leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
                trailingIcon = {
                    if (torrentQuery.isNotBlank()) {
                        IconButton(onClick = { torrentQuery = "" }) {
                            Icon(Icons.Default.Close, contentDescription = "Limpiar")
                        }
                    }
                },
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
            )
        }

        if (filteredNodes.isEmpty()) {
            item {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface.copy(alpha = 0.7f)),
                    shape = RoundedCornerShape(16.dp),
                ) {
                    Text(
                        text = if (nodes.isEmpty()) {
                            "Esperando telemetría de los VPS en MongoDB (pipeline_nodes)..."
                        } else {
                            "Ningún VPS coincide con el filtro seleccionado."
                        },
                        modifier = Modifier.padding(20.dp),
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        } else {
            items(filteredNodes, key = { it.id }) { node ->
                val filteredTorrents = if (torrentQuery.isBlank()) {
                    node.torrents
                } else {
                    node.torrents.filter { it.name.contains(torrentQuery, ignoreCase = true) }
                }
                VpsNodeCard(
                    node = node.copy(torrents = filteredTorrents),
                    totalDlKBs = node.torrents.sumOf { it.dlSpeedKBs },
                    onCancelTorrent = { hash, name ->
                        confirmAction = "Cancelar torrent '$name' en ${node.id.uppercase()}?" to {
                            onCancelTorrent(node.id, hash)
                        }
                    },
                    onPurgeStalled = {
                        confirmAction = "Purgar torrents parados en ${node.id.uppercase()}?" to {
                            onPurgeStalled(node.id)
                        }
                    },
                    onRunNow = { onRunNow(node.id) },
                    onRepackNx6r = { onRepackNx6r(node.id) },
                    onOpenLogs = { onOpenLogs(node.id) },
                )
            }
        }
    }

    confirmAction?.let { (message, action) ->
        AlertDialog(
            onDismissRequest = { confirmAction = null },
            title = { Text("Confirmar acción") },
            text = { Text(message) },
            confirmButton = {
                Button(
                    onClick = {
                        confirmAction = null
                        action()
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = DangerRed, contentColor = Color.White),
                ) {
                    Text("Confirmar")
                }
            },
            dismissButton = {
                TextButton(onClick = { confirmAction = null }) {
                    Text("Cancelar")
                }
            },
        )
    }
}

@Composable
private fun SummaryChip(
    label: String,
    value: String,
    accent: Color,
    modifier: Modifier = Modifier,
) {
    Card(
        modifier = modifier,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface.copy(alpha = 0.78f)),
        shape = RoundedCornerShape(14.dp),
        border = BorderStroke(1.dp, accent.copy(alpha = 0.25f)),
    ) {
        Column(modifier = Modifier.padding(12.dp)) {
            Text(text = label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Spacer(modifier = Modifier.height(4.dp))
            Text(text = value, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold, color = accent)
        }
    }
}

@Composable
private fun VpsNodeCard(
    node: VpsNode,
    totalDlKBs: Int = 0,
    onCancelTorrent: (hash: String, name: String) -> Unit,
    onPurgeStalled: () -> Unit,
    onRunNow: () -> Unit,
    onRepackNx6r: () -> Unit,
    onOpenLogs: () -> Unit,
) {
    val isOnline = node.status == "online"
    val ramFrac = if (node.memTotalMB > 0) (node.memUsedMB.toFloat() / node.memTotalMB).coerceIn(0f, 1f) else 0f
    val diskFrac = if (node.diskTotalGB > 0) (node.diskUsedGB / node.diskTotalGB).toFloat().coerceIn(0f, 1f) else 0f
    val cpuFrac = (node.cpuPercent / 100.0).toFloat().coerceIn(0f, 1f)
    var torrentsExpanded by remember(node.id) { mutableStateOf(true) }

    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface.copy(alpha = 0.66f)),
        shape = RoundedCornerShape(22.dp),
        border = BorderStroke(
            1.dp,
            Brush.verticalGradient(
                listOf(
                    Color.White.copy(alpha = 0.22f),
                    if (isOnline) PrimaryCyan.copy(alpha = 0.42f) else DangerRed.copy(alpha = 0.5f),
                    AccentPurple.copy(alpha = 0.25f),
                )
            )
        ),
    ) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.weight(1f),
                ) {
                    Box(
                        modifier = Modifier
                            .size(10.dp)
                            .clip(CircleShape)
                            .background(if (isOnline) SecondaryEmerald else DangerRed),
                    )
                    Text(
                        text = node.id.uppercase(),
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                    )
                    if (node.bucketOrder.isNotBlank()) {
                        Surface(color = SurfaceVariantDark, shape = RoundedCornerShape(6.dp)) {
                            Text(
                                text = node.bucketOrder,
                                style = MaterialTheme.typography.labelSmall,
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                                color = PrimaryCyan,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                    IconButton(onClick = onOpenLogs, modifier = Modifier.size(34.dp)) {
                        Icon(Icons.Default.Terminal, contentDescription = "Ver logs", tint = AccentPurple)
                    }
                    IconButton(onClick = onRunNow, modifier = Modifier.size(34.dp)) {
                        Icon(Icons.Default.PlayArrow, contentDescription = "Ejecutar ciclo", tint = SecondaryEmerald)
                    }
                    IconButton(onClick = onRepackNx6r, modifier = Modifier.size(34.dp)) {
                        Icon(Icons.Default.Layers, contentDescription = "Repack NX6R", tint = PrimaryCyan)
                    }
                    IconButton(onClick = onPurgeStalled, modifier = Modifier.size(34.dp)) {
                        Icon(Icons.Default.CleaningServices, contentDescription = "Purgar parados", tint = WarningAmber)
                    }
                }
            }

            MetricBar("CPU", "${"%.1f".format(node.cpuPercent)}%", cpuFrac)
            MetricBar("RAM", "${node.memUsedMB} / ${node.memTotalMB} MB", ramFrac)
            MetricBar("Disco", "${"%.1f".format(node.diskUsedGB)} / ${"%.1f".format(node.diskTotalGB)} GB", diskFrac)
            val dlLabel = if (totalDlKBs >= 1024) "${"%.1f".format(totalDlKBs / 1024f)} MB/s" else "$totalDlKBs KB/s"
            Text(
                text = "IA: ${node.ollamaModel.ifBlank { node.ollamaHost.ifBlank { "local" } }} • NX6R: ${node.nx6rProfile} • DL: $dlLabel",
                style = MaterialTheme.typography.labelSmall,
                color = PrimaryCyan,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            node.nx6rTelemetry.lastOrNull()?.let { tel ->
                val savedPct = if (tel.rawBytes > 0) ((tel.rawBytes - tel.outBytes) * 100.0 / tel.rawBytes) else 0.0
                Text(
                    text = "Último NX6R: ${tel.file} (${"%.1f".format(savedPct)}% ahorro, ${tel.chunks} chunks)",
                    style = MaterialTheme.typography.labelSmall,
                    color = SecondaryEmerald,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }

            HorizontalDivider(color = SurfaceVariantDark)

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Text(
                    text = "Torrents activos (${node.torrents.size})",
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.SemiBold,
                )
                if (node.torrents.isNotEmpty()) {
                    IconButton(
                        onClick = { torrentsExpanded = !torrentsExpanded },
                        modifier = Modifier.size(28.dp),
                    ) {
                        Icon(
                            imageVector = if (torrentsExpanded) Icons.Default.ExpandLess else Icons.Default.ExpandMore,
                            contentDescription = "Expandir/colapsar",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }

            if (node.torrents.isEmpty()) {
                Text(
                    text = "Sin descargas activas en qBittorrent",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            } else {
                AnimatedVisibility(visible = torrentsExpanded) {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        node.torrents.forEach { t ->
                            TorrentRow(
                                torrent = t,
                                onCancel = { onCancelTorrent(t.hash, t.name.ifBlank { t.hash.take(12) }) },
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun MetricBar(label: String, valueText: String, fraction: Float) {
    Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text(text = label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Text(text = valueText, style = MaterialTheme.typography.labelSmall)
        }
        LinearProgressIndicator(
            progress = { fraction },
            modifier = Modifier
                .fillMaxWidth()
                .height(6.dp)
                .clip(RoundedCornerShape(4.dp)),
            color = when {
                fraction > 0.85f -> DangerRed
                fraction > 0.70f -> WarningAmber
                else -> PrimaryCyan
            },
            trackColor = SurfaceVariantDark,
        )
    }
}

@Composable
private fun TorrentRow(torrent: QbtTorrent, onCancel: () -> Unit) {
    val pctFrac = (torrent.progress / 100.0).toFloat().coerceIn(0f, 1f)
    val stateColor = when {
        torrent.state.contains("downloading", ignoreCase = true) -> SecondaryEmerald
        torrent.state.contains("stalled", ignoreCase = true) -> WarningAmber
        torrent.state.contains("error", ignoreCase = true) -> DangerRed
        else -> PrimaryCyan
    }
    Surface(
        color = SurfaceVariantDark,
        shape = RoundedCornerShape(12.dp),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(
                        text = torrent.name.ifBlank { torrent.hash.take(12) },
                        style = MaterialTheme.typography.bodySmall,
                        fontWeight = FontWeight.Medium,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = "${"%.1f".format(torrent.progress)}%",
                            style = MaterialTheme.typography.labelSmall,
                            color = SecondaryEmerald,
                            fontWeight = FontWeight.Bold,
                        )
                        val spd = if (torrent.dlSpeedKBs >= 1024) "${"%.1f".format(torrent.dlSpeedKBs / 1024f)} MB/s" else "${torrent.dlSpeedKBs} KB/s"
                        Text(
                            text = spd,
                            style = MaterialTheme.typography.labelSmall,
                            color = PrimaryCyan,
                        )
                        Surface(
                            color = stateColor.copy(alpha = 0.16f),
                            shape = RoundedCornerShape(4.dp),
                        ) {
                            Text(
                                text = torrent.state,
                                style = MaterialTheme.typography.labelSmall,
                                color = stateColor,
                                modifier = Modifier.padding(horizontal = 5.dp, vertical = 1.dp),
                            )
                        }
                    }
                }
                IconButton(onClick = onCancel, modifier = Modifier.size(32.dp)) {
                    Icon(Icons.Default.DeleteOutline, contentDescription = "Cancelar torrent", tint = DangerRed)
                }
            }
            LinearProgressIndicator(
                progress = { pctFrac },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(4.dp)
                    .clip(RoundedCornerShape(3.dp)),
                color = stateColor,
                trackColor = Color.White.copy(alpha = 0.08f),
            )
        }
    }
}
