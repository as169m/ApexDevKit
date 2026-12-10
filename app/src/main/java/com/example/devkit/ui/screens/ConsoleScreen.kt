package com.example.devkit.ui.screens

import android.widget.Toast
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
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.devkit.engine.CommandRiskLevel
import com.example.devkit.engine.ConsoleCommandEngine
import com.example.devkit.engine.ConsoleOutputLine
import com.example.devkit.ui.components.DevCard
import com.example.devkit.ui.components.StatusPill
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.LocalDevKitTheme
import kotlinx.coroutines.launch

@Composable
fun ConsoleScreen(
    onLogAction: (String) -> Unit
) {
    val theme = LocalDevKitTheme.current
    var subTab by remember { mutableIntStateOf(0) } // 0 = Native Console, 1 = Server Command Library

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(theme.background)
            .padding(horizontal = 16.dp)
    ) {
        Spacer(Modifier.height(12.dp))
        SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
            listOf("Native DevKit Console", "Server Command Library").forEachIndexed { idx, label ->
                SegmentedButton(
                    selected = subTab == idx,
                    onClick = { subTab = idx },
                    shape = SegmentedButtonDefaults.itemShape(index = idx, count = 2)
                ) {
                    Text(label, maxLines = 1)
                }
            }
        }
        Spacer(Modifier.height(10.dp))

        if (subTab == 0) {
            NativeConsoleTab(onLogAction = onLogAction)
        } else {
            ServerCommandLibraryTab()
        }
    }
}

@Composable
private fun NativeConsoleTab(onLogAction: (String) -> Unit) {
    val theme = LocalDevKitTheme.current
    val scope = rememberCoroutineScope()
    val listState = rememberLazyListState()
    var commandInput by remember { mutableStateOf("") }

    val lines = remember {
        mutableStateListOf(
            ConsoleOutputLine("Apex DevKit Command Console · Mode A (Registered Offline & Diagnostic Handlers)"),
            ConsoleOutputLine("Type 'help' for commands, e.g. 'uuid', 'hash sha256 apex', 'cidr 10.0.0.0/24', 'date'")
        )
    }

    fun runCommand(raw: String) {
        val clean = raw.trim()
        if (clean.isEmpty()) return
        if (clean.equals("clear", ignoreCase = true)) {
            lines.clear()
            commandInput = ""
            return
        }
        lines.add(ConsoleOutputLine("[${ConsoleCommandEngine.formatTimestampNow()}] devkit> $clean", isPrompt = true))
        commandInput = ""
        scope.launch {
            val out = ConsoleCommandEngine.executeCommand(clean)
            lines.addAll(out)
            onLogAction("Console: ${clean.substringBefore(' ')}")
        }
    }

    LaunchedEffect(lines.size) {
        if (lines.isNotEmpty()) listState.animateScrollToItem(lines.lastIndex)
    }

    Column(modifier = Modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        // Quick command & extended symbol key bar
        LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            val quickCmds = listOf("help", "uuid", "pass 20", "date", "cidr 192.168.1.0/24", "hash sha256 hello", "clear")
            items(quickCmds) { preset ->
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = theme.elevatedSurface,
                    border = BorderStroke(1.dp, theme.border),
                    modifier = Modifier.clickable { runCommand(preset) }
                ) {
                    Text(
                        text = preset,
                        fontFamily = JetBrainsMonoFontFamily,
                        fontSize = 11.sp,
                        color = theme.primaryAccent,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                    )
                }
            }
        }

        // Terminal Scrollback Buffer
        Surface(
            shape = RoundedCornerShape(14.dp),
            color = theme.surface,
            border = BorderStroke(1.dp, theme.border),
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
        ) {
            LazyColumn(
                state = listState,
                contentPadding = PaddingValues(12.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp),
                modifier = Modifier.fillMaxSize()
            ) {
                items(lines) { line ->
                    val color = when {
                        line.isError -> theme.error
                        line.isPrompt -> theme.primaryAccent
                        else -> theme.textPrimary
                    }
                    Text(
                        text = line.text,
                        fontFamily = JetBrainsMonoFontFamily,
                        fontSize = 12.sp,
                        lineHeight = 17.sp,
                        color = color
                    )
                }
            }
        }

        // Extended Symbol Bar
        LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            items(listOf("|", "/", "~", "-", "{}", "[]", "\"\"")) { sym ->
                Surface(
                    shape = RoundedCornerShape(6.dp),
                    color = theme.secondarySurface,
                    modifier = Modifier.clickable { commandInput += sym }
                ) {
                    Text(
                        text = sym,
                        fontFamily = JetBrainsMonoFontFamily,
                        fontSize = 12.sp,
                        color = theme.textPrimary,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                    )
                }
            }
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(bottom = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            OutlinedTextField(
                value = commandInput,
                onValueChange = { commandInput = it },
                placeholder = { Text("Enter command (e.g. uuid, cidr 10.0.0.0/24)…") },
                singleLine = true,
                textStyle = TextStyle(fontFamily = JetBrainsMonoFontFamily, fontSize = 13.sp, color = theme.textPrimary),
                modifier = Modifier
                    .weight(1f)
                    .testTag("console_command_input")
            )
            IconButton(
                onClick = { runCommand(commandInput) },
                modifier = Modifier.testTag("console_run_button")
            ) {
                Icon(Icons.AutoMirrored.Filled.Send, contentDescription = "Execute command", tint = theme.primaryAccent)
            }
        }
    }
}

@Composable
private fun ServerCommandLibraryTab() {
    val theme = LocalDevKitTheme.current
    val clipboard = LocalClipboardManager.current
    val context = LocalContext.current
    val categories = remember { ConsoleCommandEngine.serverCommandLibrary.map { it.category }.distinct() }
    var selectedCategory by remember { mutableStateOf<String?>(null) }

    val filtered = remember(selectedCategory) {
        ConsoleCommandEngine.serverCommandLibrary.filter { selectedCategory == null || it.category == selectedCategory }
    }

    Column(modifier = Modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Surface(
            shape = RoundedCornerShape(10.dp),
            color = theme.elevatedSurface,
            border = BorderStroke(1.dp, theme.border),
            modifier = Modifier.fillMaxWidth()
        ) {
            Text(
                "Reviewed server administration templates with risk labels. Live SSH PTY execution is scheduled for Phase 4 — copy and verify before running on authorized servers.",
                style = MaterialTheme.typography.bodySmall,
                color = theme.textSecondary,
                modifier = Modifier.padding(10.dp)
            )
        }

        LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            item {
                FilterChip(selected = selectedCategory == null, onClick = { selectedCategory = null }, label = { Text("All") })
            }
            items(categories) { cat ->
                FilterChip(
                    selected = selectedCategory == cat,
                    onClick = { selectedCategory = if (selectedCategory == cat) null else cat },
                    label = { Text(cat) }
                )
            }
        }

        LazyColumn(
            contentPadding = PaddingValues(bottom = 20.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
            modifier = Modifier.weight(1f)
        ) {
            items(filtered, key = { it.id }) { tpl ->
                val riskColor = when (tpl.risk) {
                    CommandRiskLevel.READ_ONLY -> theme.success
                    CommandRiskLevel.MODIFYING -> theme.primaryAccent
                    CommandRiskLevel.PRIVILEGED -> theme.warning
                    CommandRiskLevel.DESTRUCTIVE -> theme.error
                }
                DevCard {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(tpl.title, style = MaterialTheme.typography.titleSmall, color = theme.textPrimary)
                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.padding(top = 4.dp)) {
                                StatusPill(tpl.category, theme.textSecondary)
                                StatusPill(tpl.risk.label, riskColor)
                            }
                        }
                        IconButton(onClick = {
                            clipboard.setText(AnnotatedString(tpl.command))
                            Toast.makeText(context, "Command copied", Toast.LENGTH_SHORT).show()
                        }) {
                            Icon(Icons.Filled.ContentCopy, contentDescription = "Copy command", tint = theme.primaryAccent, modifier = Modifier.size(18.dp))
                        }
                    }
                    Spacer(Modifier.height(6.dp))
                    Text(tpl.description, style = MaterialTheme.typography.bodySmall, color = theme.textSecondary)
                    Spacer(Modifier.height(6.dp))
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = theme.background,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = tpl.command,
                            fontFamily = JetBrainsMonoFontFamily,
                            fontSize = 12.sp,
                            color = theme.primaryAccent,
                            modifier = Modifier.padding(10.dp)
                        )
                    }
                }
            }
        }
    }
}
