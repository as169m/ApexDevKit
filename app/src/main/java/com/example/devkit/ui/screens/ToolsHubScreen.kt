package com.example.devkit.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.outlined.StarBorder
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.devkit.core.database.ToolFavoriteEntity
import com.example.devkit.core.registry.DevToolDescriptor
import com.example.devkit.core.registry.SecurityClassification
import com.example.devkit.core.registry.ToolCategory
import com.example.devkit.core.registry.ToolRegistry
import com.example.devkit.ui.components.StatusPill
import com.example.ui.theme.LocalDevKitTheme

@Composable
fun ToolsHubScreen(
    favorites: List<ToolFavoriteEntity>,
    onOpenTool: (DevToolDescriptor) -> Unit,
    onToggleFavorite: (String) -> Unit
) {
    val theme = LocalDevKitTheme.current
    var query by remember { mutableStateOf("") }
    var selectedCategory by remember { mutableStateOf<ToolCategory?>(null) }

    val favoriteIds = remember(favorites) { favorites.map { it.toolId }.toSet() }
    val filteredTools = remember(query, selectedCategory) {
        ToolRegistry.search(query).filter { selectedCategory == null || it.category == selectedCategory }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(theme.background)
            .padding(horizontal = 16.dp)
    ) {
        Spacer(Modifier.height(12.dp))
        Text("Developer Tool Registry", style = MaterialTheme.typography.headlineSmall, color = theme.textPrimary)
        Text(
            "${ToolRegistry.allTools.size} native engines · zero external WebView wrappers",
            style = MaterialTheme.typography.bodySmall,
            color = theme.textSecondary
        )
        Spacer(Modifier.height(12.dp))

        OutlinedTextField(
            value = query,
            onValueChange = { query = it },
            placeholder = { Text("Filter tools by name, format, or keyword…") },
            leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null) },
            singleLine = true,
            modifier = Modifier
                .fillMaxWidth()
                .testTag("tools_search_input")
        )

        Spacer(Modifier.height(10.dp))
        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            item {
                FilterChip(
                    selected = selectedCategory == null,
                    onClick = { selectedCategory = null },
                    label = { Text("All (${ToolRegistry.allTools.size})") }
                )
            }
            items(ToolCategory.entries) { cat ->
                FilterChip(
                    selected = selectedCategory == cat,
                    onClick = { selectedCategory = if (selectedCategory == cat) null else cat },
                    label = { Text(cat.label) }
                )
            }
        }

        Spacer(Modifier.height(10.dp))
        LazyColumn(
            contentPadding = PaddingValues(bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
            modifier = Modifier.weight(1f)
        ) {
            items(filteredTools, key = { it.id }) { tool ->
                val isFav = tool.id in favoriteIds
                val secColor = when (tool.securityClassification) {
                    SecurityClassification.OFFLINE_SAFE -> theme.success
                    SecurityClassification.SENSITIVE_LOCAL -> theme.warning
                    SecurityClassification.NETWORK_OUTBOUND -> theme.primaryAccent
                    SecurityClassification.ISOLATED_SANDBOX -> theme.secondaryAccent
                }
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = theme.surface,
                    border = BorderStroke(1.dp, theme.border),
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { onOpenTool(tool) }
                        .testTag("tool_card_${tool.id}")
                ) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(tool.name, style = MaterialTheme.typography.titleMedium, color = theme.textPrimary)
                                Text(tool.category.label, style = MaterialTheme.typography.labelSmall, color = theme.textSecondary)
                            }
                            IconButton(
                                onClick = { onToggleFavorite(tool.id) },
                                modifier = Modifier.testTag("star_${tool.id}")
                            ) {
                                Icon(
                                    imageVector = if (isFav) Icons.Filled.Star else Icons.Outlined.StarBorder,
                                    contentDescription = if (isFav) "Unpin tool" else "Pin tool",
                                    tint = if (isFav) theme.warning else theme.textSecondary
                                )
                            }
                        }
                        Text(tool.description, style = MaterialTheme.typography.bodySmall, color = theme.textSecondary)
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            StatusPill(tool.securityClassification.badge, secColor)
                            StatusPill(tool.executionMode.label, theme.textSecondary)
                        }
                    }
                }
            }
        }
    }
}
