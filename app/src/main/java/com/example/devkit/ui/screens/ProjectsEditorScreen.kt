package com.example.devkit.ui.screens

import android.content.Intent
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.FolderOpen
import androidx.compose.material.icons.filled.Save
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.devkit.core.database.ProjectWorkspaceEntity
import com.example.devkit.core.database.ScratchpadEntity
import com.example.devkit.core.datastore.DevKitUserSettings
import com.example.devkit.ui.components.CodeOutputBlock
import com.example.devkit.ui.components.DevCard
import com.example.devkit.ui.components.StatusPill
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.LocalDevKitTheme

@Composable
fun ProjectsEditorScreen(
    projects: List<ProjectWorkspaceEntity>,
    scratchpads: List<ScratchpadEntity>,
    settings: DevKitUserSettings,
    onCreateProject: (String, String, String) -> Unit,
    onImportSafUri: (android.net.Uri) -> Unit,
    onDeleteProject: (Long) -> Unit,
    onSaveScratchpad: (ScratchpadEntity) -> Unit,
    onDeleteScratchpad: (Long) -> Unit
) {
    val theme = LocalDevKitTheme.current
    val context = LocalContext.current
    var subTab by remember { mutableIntStateOf(0) } // 0 = Code Scratchpad, 1 = Workspaces
    var showNewProjectDialog by remember { mutableStateOf(false) }

    val safLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocumentTree()
    ) { uri ->
        if (uri != null) {
            runCatching {
                context.contentResolver.takePersistableUriPermission(
                    uri,
                    Intent.FLAG_GRANT_READ_URI_PERMISSION
                )
            }
            onImportSafUri(uri)
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(theme.background)
            .padding(horizontal = 16.dp)
    ) {
        Spacer(Modifier.height(12.dp))
        SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
            listOf("Code Editor & Tabs", "Project Workspaces (${projects.size})").forEachIndexed { idx, label ->
                SegmentedButton(
                    selected = subTab == idx,
                    onClick = { subTab = idx },
                    shape = SegmentedButtonDefaults.itemShape(index = idx, count = 2),
                    modifier = Modifier.testTag("projects_subtab_$idx")
                ) {
                    Text(label, maxLines = 1)
                }
            }
        }
        Spacer(Modifier.height(12.dp))

        if (subTab == 0) {
            CodeScratchpadTab(
                scratchpads = scratchpads,
                settings = settings,
                onSave = onSaveScratchpad,
                onDelete = onDeleteScratchpad
            )
        } else {
            Column(modifier = Modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                    Button(
                        onClick = { showNewProjectDialog = true },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("new_project_button")
                    ) {
                        Icon(Icons.Filled.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                        Text(" New Workspace")
                    }
                    OutlinedButton(
                        onClick = { safLauncher.launch(null) },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("saf_import_button")
                    ) {
                        Icon(Icons.Filled.FolderOpen, contentDescription = null, modifier = Modifier.size(18.dp))
                        Text(" Inspect Folder")
                    }
                }

                if (projects.isEmpty()) {
                    DevCard {
                        Text("No Project Workspaces Yet", style = MaterialTheme.typography.titleMedium, color = theme.textPrimary)
                        Spacer(Modifier.height(6.dp))
                        Text(
                            "Create a workspace or inspect an authorized directory via Android Storage Access Framework (SAF). Apex DevKit detects package.json, build.gradle.kts, composer.json, requirements.txt, and Dockerfile while shielding .env files.",
                            style = MaterialTheme.typography.bodySmall,
                            color = theme.textSecondary
                        )
                    }
                } else {
                    LazyColumn(
                        contentPadding = PaddingValues(bottom = 24.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        items(projects, key = { it.id }) { proj ->
                            DevCard {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(proj.name, style = MaterialTheme.typography.titleMedium, color = theme.textPrimary)
                                        StatusPill(proj.stackType, theme.primaryAccent)
                                    }
                                    IconButton(onClick = { onDeleteProject(proj.id) }) {
                                        Icon(Icons.Filled.Delete, contentDescription = "Delete workspace", tint = theme.textSecondary)
                                    }
                                }
                                if (proj.description.isNotBlank()) {
                                    Spacer(Modifier.height(6.dp))
                                    Text(proj.description, style = MaterialTheme.typography.bodySmall, color = theme.textSecondary)
                                }
                                if (proj.detectedFilesSummary.isNotBlank()) {
                                    Spacer(Modifier.height(6.dp))
                                    Text(
                                        "Detected: ${proj.detectedFilesSummary}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = theme.success
                                    )
                                }
                                if (proj.scriptsSummary.isNotBlank()) {
                                    Text(
                                        "Scripts (read-only): ${proj.scriptsSummary}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = theme.textSecondary
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showNewProjectDialog) {
        var name by remember { mutableStateOf("") }
        var desc by remember { mutableStateOf("") }
        var stack by remember { mutableStateOf("Native Android / Kotlin") }
        val stacks = listOf(
            "Native Android / Kotlin", "React Native / Expo", "React JS", "PHP / Laravel",
            "Python / FastAPI", "Node.js / Express", "Docker / DevOps", "SQL / Database"
        )

        AlertDialog(
            onDismissRequest = { showNewProjectDialog = false },
            title = { Text("New Project Workspace") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(
                        value = name,
                        onValueChange = { name = it },
                        label = { Text("Workspace Name") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = desc,
                        onValueChange = { desc = it },
                        label = { Text("Description / Notes") },
                        modifier = Modifier.fillMaxWidth()
                    )
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        items(stacks) { s ->
                            FilterChip(selected = stack == s, onClick = { stack = s }, label = { Text(s) })
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(
                    enabled = name.isNotBlank(),
                    onClick = {
                        onCreateProject(name, desc, stack)
                        showNewProjectDialog = false
                    }
                ) { Text("Create") }
            },
            dismissButton = {
                TextButton(onClick = { showNewProjectDialog = false }) { Text("Cancel") }
            }
        )
    }
}

@Composable
private fun CodeScratchpadTab(
    scratchpads: List<ScratchpadEntity>,
    settings: DevKitUserSettings,
    onSave: (ScratchpadEntity) -> Unit,
    onDelete: (Long) -> Unit
) {
    val theme = LocalDevKitTheme.current
    var activeId by remember(scratchpads.size) { mutableStateOf(scratchpads.firstOrNull()?.id ?: 0L) }
    val activePad = scratchpads.firstOrNull { it.id == activeId } ?: scratchpads.firstOrNull()

    var title by remember(activePad?.id) { mutableStateOf(activePad?.title ?: "untitled.kt") }
    var language by remember(activePad?.id) { mutableStateOf(activePad?.language ?: "Kotlin") }
    var content by remember(activePad?.id) { mutableStateOf(activePad?.content ?: "") }
    var showPreview by remember { mutableStateOf(false) }
    var dirty by remember(activePad?.id) { mutableStateOf(false) }

    LaunchedEffect(activePad?.id) {
        if (activePad != null) activeId = activePad.id
    }

    val languages = listOf("Kotlin", "JSON", "SQL", "JavaScript", "TypeScript", "PHP", "Python", "HTML", "YAML", "Bash")

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        // Editor Tabs Bar
        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
            items(scratchpads, key = { it.id }) { pad ->
                val selected = pad.id == activePad?.id
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = if (selected) theme.secondarySurface else theme.surface,
                    border = BorderStroke(1.dp, if (selected) theme.primaryAccent else theme.border),
                    modifier = Modifier.clickable { activeId = pad.id }
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text = if (selected && dirty) "● ${pad.title}" else pad.title,
                            style = MaterialTheme.typography.labelMedium,
                            color = if (selected) theme.primaryAccent else theme.textSecondary
                        )
                    }
                }
            }
            item {
                OutlinedButton(
                    onClick = {
                        onSave(
                            ScratchpadEntity(
                                title = "tab_${scratchpads.size + 1}.txt",
                                language = "JSON",
                                content = "{\n  \"note\": \"new scratchpad\"\n}"
                            )
                        )
                    }
                ) {
                    Icon(Icons.Filled.Add, contentDescription = "New tab", modifier = Modifier.size(16.dp))
                    Text(" Tab")
                }
            }
        }

        // Toolbar Row
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            OutlinedTextField(
                value = title,
                onValueChange = { title = it; dirty = true },
                label = { Text("Filename") },
                singleLine = true,
                modifier = Modifier.weight(1f)
            )
            IconButton(
                onClick = {
                    val entity = activePad?.copy(title = title, language = language, content = content)
                        ?: ScratchpadEntity(title = title, language = language, content = content)
                    onSave(entity)
                    dirty = false
                },
                modifier = Modifier.testTag("editor_save_button")
            ) {
                Icon(Icons.Filled.Save, contentDescription = "Save tab", tint = theme.primaryAccent)
            }
            if (activePad != null && scratchpads.size > 1) {
                IconButton(onClick = { onDelete(activePad.id) }) {
                    Icon(Icons.Filled.Delete, contentDescription = "Delete tab", tint = theme.error)
                }
            }
        }

        // Language chips + Highlighted Preview toggle
        LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
            item {
                FilterChip(
                    selected = showPreview,
                    onClick = { showPreview = !showPreview },
                    label = { Text(if (showPreview) "Edit Mode" else "Syntax Preview") }
                )
            }
            items(languages) { lang ->
                FilterChip(
                    selected = language == lang,
                    onClick = { language = lang; dirty = true },
                    label = { Text(lang) }
                )
            }
        }

        if (showPreview) {
            val numbered = content.lines().mapIndexed { i, line ->
                "${(i + 1).toString().padStart(3, ' ')} │ $line"
            }.joinToString("\n")
            CodeOutputBlock(
                title = "$title · $language (${content.lines().size} lines)",
                content = numbered,
                language = language,
                fontSizeSp = settings.editorFontSizeSp,
                wrapLines = settings.editorWordWrap
            )
        } else {
            OutlinedTextField(
                value = content,
                onValueChange = { content = it; dirty = true },
                textStyle = TextStyle(
                    fontFamily = JetBrainsMonoFontFamily,
                    fontSize = settings.editorFontSizeSp.sp,
                    lineHeight = (settings.editorFontSizeSp + 6).sp,
                    color = theme.textPrimary
                ),
                minLines = 14,
                maxLines = 24,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("code_editor_input")
            )
        }

        // Status Bar (VS Code style)
        Surface(
            shape = RoundedCornerShape(8.dp),
            color = theme.elevatedSurface,
            border = BorderStroke(1.dp, theme.border),
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text("$language · UTF-8 · LF", style = MaterialTheme.typography.labelSmall, color = theme.primaryAccent)
                Text(
                    "Ln ${content.lines().size} · ${content.length} chars · Tab ${settings.editorTabSize}",
                    style = MaterialTheme.typography.labelSmall,
                    color = theme.textSecondary
                )
            }
        }
        Spacer(Modifier.height(16.dp))
    }
}
