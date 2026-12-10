package com.example.devkit.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Api
import androidx.compose.material.icons.filled.Code
import androidx.compose.material.icons.filled.DataObject
import androidx.compose.material.icons.filled.Key
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Memory
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.Terminal
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material.icons.filled.VerifiedUser
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Checkbox
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.devkit.core.database.ProjectWorkspaceEntity
import com.example.devkit.core.database.ToolFavoriteEntity
import com.example.devkit.core.database.ToolHistoryEntity
import com.example.devkit.core.datastore.DevKitUserSettings
import com.example.devkit.core.registry.DevToolDescriptor
import com.example.devkit.core.registry.ToolRegistry
import com.example.devkit.core.sdk.ApexCoreRegistry
import com.example.devkit.core.sdk.DeviceDevInfo
import com.example.devkit.core.sdk.SdkModuleStatus
import com.example.devkit.ui.components.DevCard
import com.example.devkit.ui.components.SectionHeader
import com.example.devkit.ui.components.StatusPill
import com.example.ui.theme.LocalDevKitTheme

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun DashboardScreen(
    settings: DevKitUserSettings,
    favorites: List<ToolFavoriteEntity>,
    history: List<ToolHistoryEntity>,
    projects: List<ProjectWorkspaceEntity>,
    vaultCount: Int,
    snippetCount: Int,
    deviceInfo: DeviceDevInfo,
    onOpenCommandPalette: () -> Unit,
    onOpenTool: (DevToolDescriptor) -> Unit,
    onOpenTab: (String) -> Unit,
    onUpdateVisibility: (Boolean, Boolean, Boolean, Boolean) -> Unit
) {
    val theme = LocalDevKitTheme.current
    var showCustomizeDialog by remember { mutableStateOf(false) }

    val favoriteTools = remember(favorites) {
        val ids = favorites.map { it.toolId }
        val resolved = ids.mapNotNull { ToolRegistry.findById(it) }
        resolved.ifEmpty { ToolRegistry.allTools.filter { it.defaultFavorite } }
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(theme.background)
            .testTag("dashboard_list"),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // Hero Workstation Header
        item {
            Surface(
                shape = RoundedCornerShape(18.dp),
                color = theme.surface,
                border = BorderStroke(1.dp, theme.border),
                modifier = Modifier.fillMaxWidth()
            ) {
                Box(
                    modifier = Modifier
                        .background(
                            Brush.horizontalGradient(
                                listOf(
                                    theme.primaryAccent.copy(alpha = 0.14f),
                                    theme.secondaryAccent.copy(alpha = 0.12f),
                                    theme.surface
                                )
                            )
                        )
                        .padding(16.dp)
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                                    Text("Apex DevKit", style = MaterialTheme.typography.headlineSmall, color = theme.textPrimary)
                                    StatusPill("OFFLINE-FIRST", theme.success)
                                }
                                Text(
                                    text = settings.developerProfile,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = theme.primaryAccent
                                )
                            }
                            IconButton(
                                onClick = { showCustomizeDialog = true },
                                modifier = Modifier.testTag("dashboard_customize_button")
                            ) {
                                Icon(Icons.Filled.Tune, contentDescription = "Customize dashboard", tint = theme.textSecondary)
                            }
                        }

                        // Command Palette Trigger Bar
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = theme.background.copy(alpha = 0.85f),
                            border = BorderStroke(1.dp, theme.border),
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable(onClick = onOpenCommandPalette)
                                .testTag("dashboard_command_palette_bar")
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                    Icon(Icons.Filled.Search, contentDescription = null, tint = theme.primaryAccent, modifier = Modifier.size(18.dp))
                                    Text(
                                        "Command palette — tools, themes, console…",
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = theme.textSecondary,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                                StatusPill("⌘P", theme.primaryAccent)
                            }
                        }

                        // Compact KPI Metrics Row
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            MiniMetricChip("Tools", "${ToolRegistry.allTools.size}", Modifier.weight(1f))
                            MiniMetricChip("Snippets", "$snippetCount", Modifier.weight(1f))
                            MiniMetricChip("Projects", "${projects.size}", Modifier.weight(1f))
                            MiniMetricChip("Vault", "$vaultCount", Modifier.weight(1f))
                        }
                    }
                }
            }
        }

        // Quick Actions Deck
        if (settings.showQuickActions) {
            item {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    SectionHeader("Quick Actions", "Jump directly into core engines")
                    val quickActions = listOf(
                        Triple("Format JSON", Icons.Filled.DataObject) { ToolRegistry.findById("json_studio")?.let(onOpenTool) },
                        Triple("REST API", Icons.Filled.Api) { ToolRegistry.findById("rest_api_client")?.let(onOpenTool) },
                        Triple("JWT Verify", Icons.Filled.Key) { ToolRegistry.findById("jwt_debugger")?.let(onOpenTool) },
                        Triple("Console", Icons.Filled.Terminal) { onOpenTab("terminal") },
                        Triple("Web Sandbox", Icons.Filled.Code) { ToolRegistry.findById("web_playground")?.let(onOpenTool) },
                        Triple("Secret Vault", Icons.Filled.Lock) { ToolRegistry.findById("credential_vault")?.let(onOpenTool) }
                    )
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        items(quickActions) { (label, icon, action) ->
                            QuickActionTile(label = label, icon = icon, onClick = { action() })
                        }
                    }
                }
            }
        }

        // Pinned Favorite Tools
        if (settings.showFavorites) {
            item {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    SectionHeader(
                        title = "Pinned Tools",
                        subtitle = "Star any tool to customize this workstation grid",
                        trailing = {
                            TextButton(onClick = { onOpenTab("tools") }) {
                                Text("All ${ToolRegistry.allTools.size}")
                            }
                        }
                    )
                    FlowRow(
                        maxItemsInEachRow = 2,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        favoriteTools.forEach { tool ->
                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = theme.surface,
                                border = BorderStroke(1.dp, theme.border),
                                modifier = Modifier
                                    .weight(1f)
                                    .clickable { onOpenTool(tool) }
                                    .testTag("fav_tool_${tool.id}")
                            ) {
                                Column(
                                    modifier = Modifier.padding(12.dp),
                                    verticalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            tool.shortName,
                                            style = MaterialTheme.typography.titleSmall,
                                            color = theme.textPrimary,
                                            fontWeight = FontWeight.SemiBold,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        StatusPill(
                                            text = if (tool.offlineAvailable) "Offline" else "TLS",
                                            color = if (tool.offlineAvailable) theme.success else theme.primaryAccent
                                        )
                                    }
                                    Text(
                                        tool.description,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = theme.textSecondary,
                                        maxLines = 2,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        // Recent Execution History (Sanitized)
        if (settings.showRecentHistory) {
            item {
                DevCard {
                    SectionHeader("Recent Activity", "Sanitized local log · secrets automatically redacted")
                    Spacer(Modifier.height(10.dp))
                    if (history.isEmpty()) {
                        Text(
                            "No tool runs yet. Format a JSON payload, decode a JWT, or test a Regex pattern to build your session history.",
                            style = MaterialTheme.typography.bodySmall,
                            color = theme.textSecondary
                        )
                    } else {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            history.take(5).forEach { entry ->
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(8.dp))
                                        .background(theme.elevatedSurface)
                                        .clickable {
                                            ToolRegistry.findById(entry.toolId)?.let(onOpenTool)
                                        }
                                        .padding(10.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(entry.toolName, style = MaterialTheme.typography.labelLarge, color = theme.primaryAccent)
                                        Text(
                                            entry.actionSummary,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = theme.textSecondary,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        // Device Telemetry & Apex SDK Adapter Status
        if (settings.showDeviceStatus) {
            item {
                DevCard(elevated = true) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(Icons.Filled.Memory, contentDescription = null, tint = theme.primaryAccent, modifier = Modifier.size(18.dp))
                        Text("Device & Apex Ecosystem Status", style = MaterialTheme.typography.titleSmall, color = theme.textPrimary)
                    }
                    Spacer(Modifier.height(8.dp))
                    Text(
                        "${deviceInfo.manufacturer} ${deviceInfo.model} · Android ${deviceInfo.androidVersion} (API ${deviceInfo.sdkInt})",
                        style = MaterialTheme.typography.labelMedium,
                        color = theme.textPrimary
                    )
                    Text(
                        "ABI: ${deviceInfo.primaryAbi} · ${deviceInfo.cpuCores} cores · RAM: ${deviceInfo.availableMemoryMb}/${deviceInfo.totalMemoryMb} MB avail",
                        style = MaterialTheme.typography.bodySmall,
                        color = theme.textSecondary
                    )
                    Spacer(Modifier.height(10.dp))
                    val activeAdapters = ApexCoreRegistry.sdkModules.count { it.status == SdkModuleStatus.ADAPTER_ACTIVE }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Filled.VerifiedUser, contentDescription = null, tint = theme.success, modifier = Modifier.size(16.dp))
                        Text(
                            "Apex Core SDK: $activeAdapters compatibility adapters active · TLS verification enforced",
                            style = MaterialTheme.typography.bodySmall,
                            color = theme.success
                        )
                    }
                }
            }
        }
    }

    if (showCustomizeDialog) {
        var qActions by remember { mutableStateOf(settings.showQuickActions) }
        var favs by remember { mutableStateOf(settings.showFavorites) }
        var hist by remember { mutableStateOf(settings.showRecentHistory) }
        var dev by remember { mutableStateOf(settings.showDeviceStatus) }

        AlertDialog(
            onDismissRequest = { showCustomizeDialog = false },
            title = { Text("Customize Dashboard") },
            text = {
                Column {
                    DashboardToggleRow("Quick Actions Deck", qActions) { qActions = it }
                    DashboardToggleRow("Pinned Favorite Tools", favs) { favs = it }
                    DashboardToggleRow("Recent Activity Log", hist) { hist = it }
                    DashboardToggleRow("Device & SDK Telemetry", dev) { dev = it }
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    onUpdateVisibility(qActions, favs, hist, dev)
                    showCustomizeDialog = false
                }) { Text("Save") }
            },
            dismissButton = {
                TextButton(onClick = { showCustomizeDialog = false }) { Text("Cancel") }
            }
        )
    }
}

@Composable
private fun DashboardToggleRow(label: String, checked: Boolean, onToggle: (Boolean) -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onToggle(!checked) }
            .padding(vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Checkbox(checked = checked, onCheckedChange = onToggle)
        Spacer(Modifier.width(8.dp))
        Text(label, style = MaterialTheme.typography.bodyMedium)
    }
}

@Composable
private fun MiniMetricChip(label: String, value: String, modifier: Modifier = Modifier) {
    val theme = LocalDevKitTheme.current
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(10.dp))
            .background(theme.elevatedSurface)
            .padding(horizontal = 10.dp, vertical = 8.dp),
        horizontalAlignment = Alignment.Start
    ) {
        Text(value, style = MaterialTheme.typography.titleMedium, color = theme.primaryAccent, fontWeight = FontWeight.Bold)
        Text(label, style = MaterialTheme.typography.labelSmall, color = theme.textSecondary)
    }
}

@Composable
private fun QuickActionTile(label: String, icon: ImageVector, onClick: () -> Unit) {
    val theme = LocalDevKitTheme.current
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = theme.surface,
        border = BorderStroke(1.dp, theme.border),
        modifier = Modifier.clickable(onClick = onClick)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Icon(icon, contentDescription = null, tint = theme.primaryAccent, modifier = Modifier.size(18.dp))
            Text(label, style = MaterialTheme.typography.labelLarge, color = theme.textPrimary)
        }
    }
}
