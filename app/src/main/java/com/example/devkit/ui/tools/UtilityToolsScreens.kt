package com.example.devkit.ui.tools

import android.widget.Toast
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.devkit.core.database.SnippetEntity
import com.example.devkit.engine.CaseStyle
import com.example.devkit.engine.ColorDesignEngine
import com.example.devkit.engine.DiffLineType
import com.example.devkit.engine.RgbColor
import com.example.devkit.engine.TextProcessingEngine
import com.example.devkit.engine.TimestampNumberEngine
import com.example.devkit.ui.components.CodeOutputBlock
import com.example.devkit.ui.components.DevCard
import com.example.devkit.ui.components.StatusPill
import com.example.devkit.ui.components.ToolTopBar
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.LocalDevKitTheme
import java.util.Locale

@Composable
fun TimestampNumberScreen(
    isFavorite: Boolean,
    onBack: () -> Unit,
    onToggleFavorite: () -> Unit,
    onLogAction: (String) -> Unit
) {
    val theme = LocalDevKitTheme.current
    var tab by remember { mutableIntStateOf(0) } // 0=Time, 1=Cron, 2=Base/Bytes
    var epochInput by remember { mutableStateOf((System.currentTimeMillis() / 1000L).toString()) }
    var selectedZone by remember { mutableStateOf("Asia/Kolkata") }
    var cronInput by remember { mutableStateOf("*/15 9-18 * * 1-5") }
    var numberInput by remember { mutableStateOf("255") }
    var radix by remember { mutableIntStateOf(10) }
    var byteInput by remember { mutableStateOf("10485760") }

    Scaffold(
        topBar = {
            ToolTopBar(
                title = "Timestamp, Cron & Base",
                badge = "IST / UTC · 5-Field Cron · Radix",
                isFavorite = isFavorite,
                onBack = onBack,
                onToggleFavorite = onToggleFavorite
            )
        },
        containerColor = theme.background
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                listOf("Timestamp", "Cron Builder", "Base & Bytes").forEachIndexed { idx, label ->
                    SegmentedButton(
                        selected = tab == idx,
                        onClick = { tab = idx },
                        shape = SegmentedButtonDefaults.itemShape(index = idx, count = 3)
                    ) { Text(label, maxLines = 1) }
                }
            }

            when (tab) {
                0 -> {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                        OutlinedTextField(
                            value = epochInput,
                            onValueChange = { epochInput = it },
                            label = { Text("Epoch sec/ms or ISO-8601") },
                            singleLine = true,
                            textStyle = TextStyle(fontFamily = JetBrainsMonoFontFamily, fontSize = 13.sp, color = theme.textPrimary),
                            modifier = Modifier.weight(1f)
                        )
                        Button(onClick = {
                            epochInput = (System.currentTimeMillis() / 1000L).toString()
                            onLogAction("Timestamp synced to Now")
                        }) { Text("Now") }
                    }
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        items(TimestampNumberEngine.commonZones) { z ->
                            FilterChip(selected = selectedZone == z, onClick = { selectedZone = z }, label = { Text(z) })
                        }
                    }
                    val conv = remember(epochInput, selectedZone) { TimestampNumberEngine.convertEpoch(epochInput, selectedZone) }
                    conv.fold(
                        onSuccess = {
                            DevCard {
                                KeyValueRow("Epoch (s)", it.epochSeconds.toString())
                                KeyValueRow("Epoch (ms)", it.epochMillis.toString())
                                KeyValueRow("ISO 8601 UTC", it.isoUtc)
                                KeyValueRow("India (IST)", it.istFormatted)
                                KeyValueRow(it.customZoneId, it.customZoneFormatted)
                            }
                        },
                        onFailure = { Text(it.message ?: "Invalid timestamp", color = theme.error, style = MaterialTheme.typography.bodySmall) }
                    )
                }

                1 -> {
                    OutlinedTextField(
                        value = cronInput,
                        onValueChange = { cronInput = it },
                        label = { Text("5-Field Cron (min hr dom mon dow)") },
                        singleLine = true,
                        textStyle = TextStyle(fontFamily = JetBrainsMonoFontFamily, fontSize = 14.sp, color = theme.primaryAccent),
                        modifier = Modifier.fillMaxWidth()
                    )
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        listOf("*/5 * * * *", "0 9 * * 1-5", "0 0 * * 0", "30 2 1 * *").forEach { preset ->
                            item { FilterChip(selected = cronInput == preset, onClick = { cronInput = preset }, label = { Text(preset) }) }
                        }
                    }
                    val cron = remember(cronInput, selectedZone) { TimestampNumberEngine.inspectCron(cronInput, selectedZone) }
                    if (!cron.isValid) {
                        Text(cron.error ?: "Invalid cron", color = theme.error, style = MaterialTheme.typography.bodySmall)
                    } else {
                        DevCard {
                            StatusPill("VALID CRON", theme.success)
                            Spacer(Modifier.height(6.dp))
                            Text(cron.summary, style = MaterialTheme.typography.labelMedium, color = theme.primaryAccent)
                            Spacer(Modifier.height(8.dp))
                            Text("Next 5 Runs ($selectedZone):", style = MaterialTheme.typography.labelSmall, color = theme.textSecondary)
                            cron.nextOccurrences.forEachIndexed { idx, run ->
                                Text("${idx + 1}. $run", fontFamily = JetBrainsMonoFontFamily, fontSize = 12.sp, color = theme.textPrimary)
                            }
                        }
                    }
                }

                else -> {
                    DevCard {
                        Text("Number Base Converter", style = MaterialTheme.typography.titleSmall, color = theme.primaryAccent)
                        Spacer(Modifier.height(8.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            listOf(10 to "DEC", 16 to "HEX", 2 to "BIN", 8 to "OCT").forEach { (r, lbl) ->
                                FilterChip(selected = radix == r, onClick = { radix = r }, label = { Text(lbl) })
                            }
                        }
                        OutlinedTextField(
                            value = numberInput,
                            onValueChange = { numberInput = it },
                            label = { Text("Integer Value (Base $radix)") },
                            singleLine = true,
                            textStyle = TextStyle(fontFamily = JetBrainsMonoFontFamily, fontSize = 13.sp, color = theme.textPrimary),
                            modifier = Modifier.fillMaxWidth()
                        )
                        Spacer(Modifier.height(8.dp))
                        val baseRes = remember(numberInput, radix) { TimestampNumberEngine.convertBase(numberInput, radix) }
                        if (baseRes.error != null) {
                            Text(baseRes.error, color = theme.error, style = MaterialTheme.typography.bodySmall)
                        } else {
                            KeyValueRow("Decimal", baseRes.decimal)
                            KeyValueRow("Hexadecimal", baseRes.hexadecimal)
                            KeyValueRow("Binary", baseRes.binary)
                            KeyValueRow("Octal", baseRes.octal)
                        }
                    }

                    DevCard {
                        Text("Byte Size & Transfer Estimator", style = MaterialTheme.typography.titleSmall, color = theme.primaryAccent)
                        Spacer(Modifier.height(6.dp))
                        OutlinedTextField(
                            value = byteInput,
                            onValueChange = { byteInput = it },
                            label = { Text("Size in Bytes") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                        Spacer(Modifier.height(6.dp))
                        val sizes = remember(byteInput) { TimestampNumberEngine.formatByteSizes(byteInput.toLongOrNull() ?: 0L) }
                        sizes.forEach { (k, v) -> KeyValueRow(k, v) }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun TextDiffStudioScreen(
    isFavorite: Boolean,
    onBack: () -> Unit,
    onToggleFavorite: () -> Unit,
    onLogAction: (String) -> Unit
) {
    val theme = LocalDevKitTheme.current
    var modeTab by remember { mutableIntStateOf(0) } // 0 = Transform, 1 = Unified Diff
    var text by remember { mutableStateOf("apex_devkit_workstation\nhelloWorldService\ncontact@apexvision.example\nhelloWorldService") }
    var leftDiff by remember { mutableStateOf("server {\n  listen 80;\n  server_name api.example.com;\n}") }
    var rightDiff by remember { mutableStateOf("server {\n  listen 443 ssl http2;\n  server_name api.example.com;\n  add_header X-Content-Type-Options nosniff;\n}") }

    val stats = remember(text) { TextProcessingEngine.stats(text) }

    Scaffold(
        topBar = {
            ToolTopBar(
                title = "Text Studio & Diff",
                badge = "Case · Dedupe · Extract · LCS Diff",
                isFavorite = isFavorite,
                onBack = onBack,
                onToggleFavorite = onToggleFavorite
            )
        },
        containerColor = theme.background
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                listOf("Text Transforms", "Unified Diff").forEachIndexed { idx, label ->
                    SegmentedButton(
                        selected = modeTab == idx,
                        onClick = { modeTab = idx },
                        shape = SegmentedButtonDefaults.itemShape(index = idx, count = 2)
                    ) { Text(label) }
                }
            }

            if (modeTab == 0) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    StatusPill("${stats.characters} chars", theme.primaryAccent)
                    StatusPill("${stats.words} words", theme.secondaryAccent)
                    StatusPill("${stats.lines} lines", theme.success)
                    StatusPill("${stats.utf8Bytes} B", theme.textSecondary)
                }
                OutlinedTextField(
                    value = text,
                    onValueChange = { text = it },
                    label = { Text("Source Text") },
                    minLines = 5,
                    textStyle = TextStyle(fontFamily = JetBrainsMonoFontFamily, fontSize = 12.sp, color = theme.textPrimary),
                    modifier = Modifier.fillMaxWidth()
                )
                Text("CASE CONVERTERS", style = MaterialTheme.typography.labelSmall, color = theme.textSecondary)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    CaseStyle.entries.forEach { style ->
                        OutlinedButton(onClick = {
                            text = text.lines().joinToString("\n") { TextProcessingEngine.convertCase(it, style) }
                            onLogAction("Converted to ${style.label}")
                        }) { Text(style.label) }
                    }
                }
                Text("LINE OPERATIONS", style = MaterialTheme.typography.labelSmall, color = theme.textSecondary)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Button(onClick = { text = TextProcessingEngine.deduplicateLines(text) }) { Text("Deduplicate") }
                    OutlinedButton(onClick = { text = TextProcessingEngine.sortLines(text) }) { Text("Sort A→Z") }
                    OutlinedButton(onClick = { text = TextProcessingEngine.removeEmptyLines(text) }) { Text("Strip Blank") }
                    OutlinedButton(onClick = { text = TextProcessingEngine.trimLines(text) }) { Text("Trim Lines") }
                }
                val emails = remember(text) { TextProcessingEngine.extractEmails(text) }
                val urls = remember(text) { TextProcessingEngine.extractUrls(text) }
                if (emails.isNotEmpty() || urls.isNotEmpty()) {
                    CodeOutputBlock(
                        title = "Extracted Entities",
                        content = "Emails (${emails.size}): ${emails.joinToString(", ")}\nURLs (${urls.size}): ${urls.joinToString(", ")}",
                        language = "Text"
                    )
                }
            } else {
                OutlinedTextField(
                    value = leftDiff,
                    onValueChange = { leftDiff = it },
                    label = { Text("Original (Left)") },
                    minLines = 4,
                    textStyle = TextStyle(fontFamily = JetBrainsMonoFontFamily, fontSize = 12.sp, color = theme.textPrimary),
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = rightDiff,
                    onValueChange = { rightDiff = it },
                    label = { Text("Modified (Right)") },
                    minLines = 4,
                    textStyle = TextStyle(fontFamily = JetBrainsMonoFontFamily, fontSize = 12.sp, color = theme.textPrimary),
                    modifier = Modifier.fillMaxWidth()
                )
                val diffLines = remember(leftDiff, rightDiff) { TextProcessingEngine.computeLineDiff(leftDiff, rightDiff) }
                DevCard {
                    Text("Unified Line Diff (${diffLines.size} lines)", style = MaterialTheme.typography.titleSmall, color = theme.primaryAccent)
                    Spacer(Modifier.height(8.dp))
                    diffLines.forEach { d ->
                        val bg = when (d.type) {
                            DiffLineType.ADDED -> theme.success.copy(alpha = 0.16f)
                            DiffLineType.REMOVED -> theme.error.copy(alpha = 0.16f)
                            DiffLineType.CONTEXT -> Color.Transparent
                        }
                        val prefix = when (d.type) {
                            DiffLineType.ADDED -> "+"
                            DiffLineType.REMOVED -> "-"
                            DiffLineType.CONTEXT -> " "
                        }
                        val fg = when (d.type) {
                            DiffLineType.ADDED -> theme.success
                            DiffLineType.REMOVED -> theme.error
                            DiffLineType.CONTEXT -> theme.textPrimary
                        }
                        Text(
                            text = "$prefix ${d.content}",
                            fontFamily = JetBrainsMonoFontFamily,
                            fontSize = 12.sp,
                            color = fg,
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(bg)
                                .padding(horizontal = 6.dp, vertical = 2.dp)
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun ColorCssStudioScreen(
    isFavorite: Boolean,
    onBack: () -> Unit,
    onToggleFavorite: () -> Unit
) {
    val theme = LocalDevKitTheme.current
    var fgHex by remember { mutableStateOf("#00D9FF") }
    var bgHex by remember { mutableStateOf("#080C14") }

    val fgRgb = remember(fgHex) { ColorDesignEngine.parseHex(fgHex) ?: RgbColor(0, 217, 255) }
    val bgRgb = remember(bgHex) { ColorDesignEngine.parseHex(bgHex) ?: RgbColor(8, 12, 20) }
    val fgHsl = remember(fgRgb) { ColorDesignEngine.rgbToHsl(fgRgb) }
    val contrast = remember(fgRgb, bgRgb) { ColorDesignEngine.contrastRatio(fgRgb, bgRgb) }
    val palette = remember(fgRgb) { ColorDesignEngine.generatePalette(fgRgb) }

    Scaffold(
        topBar = {
            ToolTopBar(
                title = "Color & CSS Studio",
                badge = "HEX · RGB · HSL · WCAG 2.1 Contrast",
                isFavorite = isFavorite,
                onBack = onBack,
                onToggleFavorite = onToggleFavorite
            )
        },
        containerColor = theme.background
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                OutlinedTextField(
                    value = fgHex,
                    onValueChange = { fgHex = it },
                    label = { Text("Foreground HEX") },
                    singleLine = true,
                    textStyle = TextStyle(fontFamily = JetBrainsMonoFontFamily, fontSize = 13.sp, color = theme.textPrimary),
                    modifier = Modifier.weight(1f)
                )
                OutlinedTextField(
                    value = bgHex,
                    onValueChange = { bgHex = it },
                    label = { Text("Background HEX") },
                    singleLine = true,
                    textStyle = TextStyle(fontFamily = JetBrainsMonoFontFamily, fontSize = 13.sp, color = theme.textPrimary),
                    modifier = Modifier.weight(1f)
                )
            }

            // Live Contrast Preview Card
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = Color(bgRgb.argbInt),
                border = BorderStroke(1.dp, theme.border),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        "WCAG Contrast Preview — %.2f:1".format(Locale.US, contrast.ratio),
                        style = MaterialTheme.typography.titleMedium,
                        color = Color(fgRgb.argbInt)
                    )
                    Text(
                        "RGB(${fgRgb.r}, ${fgRgb.g}, ${fgRgb.b}) · ${fgHsl.css}",
                        fontFamily = JetBrainsMonoFontFamily,
                        fontSize = 12.sp,
                        color = Color(fgRgb.argbInt)
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        StatusPill("AA ${if (contrast.passAaNormal) "PASS" else "FAIL"}", if (contrast.passAaNormal) theme.success else theme.error)
                        StatusPill("AAA ${if (contrast.passAaaNormal) "PASS" else "FAIL"}", if (contrast.passAaaNormal) theme.success else theme.warning)
                        StatusPill("Large AA ${if (contrast.passAaLarge) "PASS" else "FAIL"}", if (contrast.passAaLarge) theme.success else theme.error)
                    }
                }
            }

            // Generated Harmonic Palette
            DevCard {
                Text("Generated Palette (tap swatch to select)", style = MaterialTheme.typography.titleSmall, color = theme.primaryAccent)
                Spacer(Modifier.height(8.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.fillMaxWidth()) {
                    palette.forEach { (name, rgb) ->
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            modifier = Modifier
                                .weight(1f)
                                .clickable { fgHex = rgb.hex }
                        ) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(40.dp)
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(Color(rgb.argbInt))
                            )
                            Text(rgb.hex, style = MaterialTheme.typography.labelSmall, color = theme.textPrimary)
                            Text(name.substringBefore(' '), style = MaterialTheme.typography.labelSmall, color = theme.textSecondary)
                        }
                    }
                }
            }

            // Gradient Visual & CSS Output
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(54.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(Brush.horizontalGradient(listOf(Color(fgRgb.argbInt), Color(bgRgb.argbInt))))
            )

            CodeOutputBlock(
                title = "Generated CSS",
                content = "${ColorDesignEngine.buildCssGradient(fgRgb, bgRgb)}\n${ColorDesignEngine.buildCssBoxShadow(fgRgb)}",
                language = "CSS"
            )
        }
    }
}

@Composable
fun SnippetManagerScreen(
    snippets: List<SnippetEntity>,
    isFavorite: Boolean,
    onBack: () -> Unit,
    onToggleFavorite: () -> Unit,
    onSaveSnippet: (SnippetEntity) -> Unit,
    onDeleteSnippet: (Long) -> Unit
) {
    val theme = LocalDevKitTheme.current
    val clipboard = LocalClipboardManager.current
    val context = LocalContext.current
    var search by remember { mutableStateOf("") }
    var selectedLang by remember { mutableStateOf<String?>(null) }
    var showCreateDialog by remember { mutableStateOf(false) }
    val paramValues = remember { mutableStateMapOf<String, String>() }

    val languages = remember(snippets) { snippets.map { it.language }.distinct().sorted() }
    val filtered = remember(snippets, search, selectedLang) {
        val q = search.trim().lowercase()
        snippets.filter { s ->
            (selectedLang == null || s.language == selectedLang) &&
                (q.isEmpty() || s.title.lowercase().contains(q) || s.tags.lowercase().contains(q) || s.code.lowercase().contains(q))
        }
    }

    Scaffold(
        topBar = {
            ToolTopBar(
                title = "Code Snippet Manager",
                badge = "${snippets.size} Offline Parameterized Snippets",
                isFavorite = isFavorite,
                onBack = onBack,
                onToggleFavorite = onToggleFavorite
            )
        },
        floatingActionButton = {
            FloatingActionButton(
                onClick = { showCreateDialog = true },
                containerColor = theme.primaryAccent,
                contentColor = theme.background,
                modifier = Modifier.testTag("add_snippet_fab")
            ) {
                Icon(Icons.Filled.Add, contentDescription = "Create snippet")
            }
        },
        containerColor = theme.background
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            OutlinedTextField(
                value = search,
                onValueChange = { search = it },
                label = { Text("Search snippets, tags, or code…") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
            LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                item { FilterChip(selected = selectedLang == null, onClick = { selectedLang = null }, label = { Text("All") }) }
                items(languages) { lang ->
                    FilterChip(selected = selectedLang == lang, onClick = { selectedLang = if (selectedLang == lang) null else lang }, label = { Text(lang) })
                }
            }

            filtered.forEach { snippet ->
                val placeholders = remember(snippet.code) {
                    Regex("\\{\\{([A-Za-z0-9_]+)\\}\\}").findAll(snippet.code).map { it.groupValues[1] }.distinct().toList()
                }
                val renderedCode = placeholders.fold(snippet.code) { acc, key ->
                    val replacement = paramValues["${snippet.id}:$key"].orEmpty()
                    if (replacement.isNotBlank()) acc.replace("{{$key}}", replacement) else acc
                }

                DevCard {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(snippet.title, style = MaterialTheme.typography.titleSmall, color = theme.textPrimary)
                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.padding(top = 4.dp)) {
                                StatusPill(snippet.language, theme.primaryAccent)
                                StatusPill(snippet.folder, theme.secondaryAccent)
                            }
                        }
                        IconButton(onClick = { onDeleteSnippet(snippet.id) }) {
                            Icon(Icons.Filled.Delete, contentDescription = "Delete snippet", tint = theme.textSecondary, modifier = Modifier.size(18.dp))
                        }
                    }
                    if (snippet.description.isNotBlank()) {
                        Spacer(Modifier.height(6.dp))
                        Text(snippet.description, style = MaterialTheme.typography.bodySmall, color = theme.textSecondary)
                    }
                    if (placeholders.isNotEmpty()) {
                        Spacer(Modifier.height(8.dp))
                        placeholders.take(3).forEach { key ->
                            val stateKey = "${snippet.id}:$key"
                            OutlinedTextField(
                                value = paramValues[stateKey].orEmpty(),
                                onValueChange = { paramValues[stateKey] = it },
                                label = { Text("{{$key}}") },
                                singleLine = true,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 2.dp)
                            )
                        }
                    }
                    Spacer(Modifier.height(8.dp))
                    CodeOutputBlock(title = "${snippet.language} Snippet", content = renderedCode, language = snippet.language)
                    Spacer(Modifier.height(6.dp))
                    TextButton(onClick = {
                        clipboard.setText(AnnotatedString(renderedCode))
                        Toast.makeText(context, "Rendered snippet copied", Toast.LENGTH_SHORT).show()
                    }) { Text("Copy Rendered Snippet") }
                }
            }
            Spacer(Modifier.height(64.dp))
        }
    }

    if (showCreateDialog) {
        var title by remember { mutableStateOf("") }
        var lang by remember { mutableStateOf("Kotlin") }
        var desc by remember { mutableStateOf("") }
        var code by remember { mutableStateOf("fun {{fn_name}}() {\n    // TODO\n}") }

        AlertDialog(
            onDismissRequest = { showCreateDialog = false },
            title = { Text("New Parameterized Snippet") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = title, onValueChange = { title = it }, label = { Text("Title") }, singleLine = true)
                    OutlinedTextField(value = lang, onValueChange = { lang = it }, label = { Text("Language") }, singleLine = true)
                    OutlinedTextField(value = desc, onValueChange = { desc = it }, label = { Text("Description") }, singleLine = true)
                    OutlinedTextField(
                        value = code,
                        onValueChange = { code = it },
                        label = { Text("Code (supports {{variable}})") },
                        minLines = 4,
                        textStyle = TextStyle(fontFamily = JetBrainsMonoFontFamily, fontSize = 12.sp)
                    )
                }
            },
            confirmButton = {
                TextButton(
                    enabled = title.isNotBlank() && code.isNotBlank(),
                    onClick = {
                        onSaveSnippet(SnippetEntity(title = title.trim(), language = lang.trim(), description = desc.trim(), code = code))
                        showCreateDialog = false
                    }
                ) { Text("Save") }
            },
            dismissButton = {
                TextButton(onClick = { showCreateDialog = false }) { Text("Cancel") }
            }
        )
    }
}

@Composable
private fun KeyValueRow(key: String, value: String) {
    val theme = LocalDevKitTheme.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 3.dp),
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(key, style = MaterialTheme.typography.labelMedium, color = theme.textSecondary)
        Text(value, fontFamily = JetBrainsMonoFontFamily, fontSize = 12.sp, color = theme.textPrimary)
    }
}
