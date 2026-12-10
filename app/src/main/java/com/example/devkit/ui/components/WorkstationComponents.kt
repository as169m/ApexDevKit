package com.example.devkit.ui.components

import android.widget.Toast
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Code
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.Terminal
import androidx.compose.material.icons.outlined.StarBorder
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.devkit.core.registry.DevToolDescriptor
import com.example.devkit.core.registry.ToolRegistry
import com.example.devkit.engine.SyntaxHighlighter
import com.example.ui.theme.DevKitThemes
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.LocalDevKitTheme

@Composable
fun DevCard(
    modifier: Modifier = Modifier,
    elevated: Boolean = false,
    onClick: (() -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit
) {
    val theme = LocalDevKitTheme.current
    val container = if (elevated) theme.elevatedSurface else theme.surface
    val baseMod = modifier
        .fillMaxWidth()
        .clip(RoundedCornerShape(14.dp))
        .then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier)

    Surface(
        modifier = baseMod,
        shape = RoundedCornerShape(14.dp),
        color = container,
        border = BorderStroke(1.dp, theme.border)
    ) {
        Column(modifier = Modifier.padding(14.dp), content = content)
    }
}

@Composable
fun StatusPill(
    text: String,
    color: Color,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(6.dp))
            .background(color.copy(alpha = 0.14f))
            .padding(horizontal = 8.dp, vertical = 3.dp)
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.labelSmall,
            color = color,
            fontWeight = FontWeight.SemiBold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
fun SectionHeader(
    title: String,
    subtitle: String? = null,
    trailing: (@Composable () -> Unit)? = null
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onBackground
            )
            if (subtitle != null) {
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
        if (trailing != null) {
            trailing()
        }
    }
}

@Composable
fun CodeOutputBlock(
    title: String,
    content: String,
    language: String = "JSON",
    modifier: Modifier = Modifier,
    metaBadge: String? = null,
    fontSizeSp: Int = 12,
    wrapLines: Boolean = true
) {
    val theme = LocalDevKitTheme.current
    val clipboard = LocalClipboardManager.current
    val context = LocalContext.current
    val highlighted = remember(content, language, theme) {
        SyntaxHighlighter.highlight(content, language, theme.toSyntaxPalette())
    }

    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(12.dp),
        color = theme.background,
        border = BorderStroke(1.dp, theme.border)
    ) {
        Column {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(theme.elevatedSurface)
                    .padding(horizontal = 12.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Text(
                        text = title,
                        style = MaterialTheme.typography.labelMedium,
                        color = theme.primaryAccent
                    )
                    if (!metaBadge.isNullOrBlank()) {
                        StatusPill(text = metaBadge, color = theme.success)
                    }
                }
                IconButton(
                    onClick = {
                        clipboard.setText(AnnotatedString(content))
                        Toast.makeText(context, "Copied to clipboard", Toast.LENGTH_SHORT).show()
                    },
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .testTag("copy_output_button")
                ) {
                    Icon(
                        imageVector = Icons.Filled.ContentCopy,
                        contentDescription = "Copy output",
                        tint = theme.textSecondary,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
            HorizontalDivider(color = theme.border)
            val scrollMod = if (wrapLines) Modifier else Modifier.horizontalScroll(rememberScrollState())
            SelectionContainer {
                Text(
                    text = highlighted,
                    fontFamily = JetBrainsMonoFontFamily,
                    fontSize = fontSizeSp.sp,
                    lineHeight = (fontSizeSp + 6).sp,
                    color = theme.textPrimary,
                    modifier = Modifier
                        .fillMaxWidth()
                        .then(scrollMod)
                        .padding(12.dp)
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ToolTopBar(
    title: String,
    badge: String,
    isFavorite: Boolean,
    onBack: () -> Unit,
    onToggleFavorite: () -> Unit
) {
    val theme = LocalDevKitTheme.current
    TopAppBar(
        title = {
            Column {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleLarge,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = badge,
                    style = MaterialTheme.typography.labelSmall,
                    color = theme.primaryAccent
                )
            }
        },
        navigationIcon = {
            IconButton(
                onClick = onBack,
                modifier = Modifier.testTag("tool_back_button")
            ) {
                Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
            }
        },
        actions = {
            IconButton(
                onClick = onToggleFavorite,
                modifier = Modifier.testTag("tool_favorite_button")
            ) {
                Icon(
                    imageVector = if (isFavorite) Icons.Filled.Star else Icons.Outlined.StarBorder,
                    contentDescription = if (isFavorite) "Remove favorite" else "Pin to favorites",
                    tint = if (isFavorite) theme.warning else theme.textSecondary
                )
            }
        },
        colors = TopAppBarDefaults.topAppBarColors(
            containerColor = theme.surface,
            titleContentColor = theme.textPrimary,
            navigationIconContentColor = theme.textPrimary
        )
    )
}

@Composable
fun CommandPaletteDialog(
    onDismiss: () -> Unit,
    onNavigateTool: (DevToolDescriptor) -> Unit,
    onNavigateTab: (String) -> Unit,
    onSelectTheme: (String) -> Unit
) {
    val theme = LocalDevKitTheme.current
    var query by remember { mutableStateOf("") }

    val matchingTools = remember(query) { ToolRegistry.search(query) }
    val matchingThemes = remember(query) {
        val q = query.trim().lowercase()
        if (q.startsWith("theme") || q.length >= 3) {
            val sub = q.removePrefix("theme").removePrefix("set").trim()
            DevKitThemes.all.filter { sub.isEmpty() || it.name.lowercase().contains(sub) || it.id.contains(sub) }
        } else emptyList()
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 24.dp),
            shape = RoundedCornerShape(18.dp),
            color = theme.surface,
            border = BorderStroke(1.dp, theme.primaryAccent.copy(alpha = 0.5f))
        ) {
            Column(modifier = Modifier.padding(14.dp)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Icon(Icons.Filled.Terminal, contentDescription = null, tint = theme.primaryAccent, modifier = Modifier.size(18.dp))
                        Text("Command Palette", style = MaterialTheme.typography.titleMedium, color = theme.textPrimary)
                        StatusPill("Ctrl+Shift+P", theme.primaryAccent)
                    }
                    IconButton(onClick = onDismiss, modifier = Modifier.testTag("palette_close_button")) {
                        Icon(Icons.Filled.Close, contentDescription = "Close palette", tint = theme.textSecondary)
                    }
                }
                Spacer(Modifier.height(8.dp))
                OutlinedTextField(
                    value = query,
                    onValueChange = { query = it },
                    placeholder = { Text("Type tool name, 'theme dracula', 'console', 'projects'…") },
                    leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null) },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("command_palette_input")
                )
                Spacer(Modifier.height(10.dp))
                LazyColumn(
                    modifier = Modifier.heightIn(max = 380.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    if (matchingTools.isNotEmpty()) {
                        item {
                            Text("TOOLS (${matchingTools.size})", style = MaterialTheme.typography.labelSmall, color = theme.textSecondary)
                        }
                        items(matchingTools, key = { it.id }) { tool ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(theme.elevatedSurface)
                                    .clickable {
                                        onDismiss()
                                        onNavigateTool(tool)
                                    }
                                    .padding(horizontal = 12.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(tool.name, style = MaterialTheme.typography.labelLarge, color = theme.textPrimary)
                                    Text(
                                        tool.description,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = theme.textSecondary,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                                Spacer(Modifier.width(8.dp))
                                StatusPill(
                                    text = if (tool.offlineAvailable) "Offline" else "Net",
                                    color = if (tool.offlineAvailable) theme.success else theme.primaryAccent
                                )
                            }
                        }
                    }

                    if (matchingThemes.isNotEmpty()) {
                        item {
                            Spacer(Modifier.height(4.dp))
                            Text("SWITCH THEME", style = MaterialTheme.typography.labelSmall, color = theme.textSecondary)
                        }
                        items(matchingThemes.take(6), key = { it.id }) { t ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(theme.elevatedSurface)
                                    .clickable {
                                        onSelectTheme(t.id)
                                        onDismiss()
                                    }
                                    .padding(horizontal = 12.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                    Box(
                                        modifier = Modifier
                                            .size(16.dp)
                                            .clip(RoundedCornerShape(4.dp))
                                            .background(t.primaryAccent)
                                    )
                                    Text("theme set ${t.name}", style = MaterialTheme.typography.labelMedium, color = theme.textPrimary)
                                }
                                Icon(Icons.Filled.Code, contentDescription = null, tint = theme.textSecondary, modifier = Modifier.size(16.dp))
                            }
                        }
                    }

                    item {
                        Spacer(Modifier.height(4.dp))
                        Text("QUICK WORKSPACES", style = MaterialTheme.typography.labelSmall, color = theme.textSecondary)
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(top = 6.dp),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            listOf("projects" to "Projects", "terminal" to "Console", "settings" to "Themes & Settings").forEach { (tab, label) ->
                                Surface(
                                    shape = RoundedCornerShape(8.dp),
                                    color = theme.secondarySurface,
                                    modifier = Modifier.clickable {
                                        onDismiss()
                                        onNavigateTab(tab)
                                    }
                                ) {
                                    Text(
                                        text = label,
                                        style = MaterialTheme.typography.labelMedium,
                                        color = theme.primaryAccent,
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
