package com.example.devkit.ui.tools

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.devkit.engine.EncodingEngine
import com.example.devkit.engine.EncodingFormat
import com.example.devkit.engine.JsonEngineResult
import com.example.devkit.engine.JsonProcessingEngine
import com.example.devkit.engine.RegexEngine
import com.example.devkit.engine.RegexFlags
import com.example.devkit.ui.components.CodeOutputBlock
import com.example.devkit.ui.components.DevCard
import com.example.devkit.ui.components.StatusPill
import com.example.devkit.ui.components.ToolTopBar
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.LocalDevKitTheme

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun JsonStudioScreen(
    isFavorite: Boolean,
    onBack: () -> Unit,
    onToggleFavorite: () -> Unit,
    onLogAction: (String) -> Unit
) {
    val theme = LocalDevKitTheme.current
    var input by remember {
        mutableStateOf(
            """{"service":"apex-api","version":2,"healthy":true,"region":"ap-south-1","nodes":[{"id":1,"host":"edge-01"},{"id":2,"host":"edge-02"}]}"""
        )
    }
    var pathExpr by remember { mutableStateOf("$.nodes[0].host") }
    var output by remember { mutableStateOf("") }
    var outputLang by remember { mutableStateOf("JSON") }
    var statusMeta by remember { mutableStateOf("Ready · Offline") }
    var errorMsg by remember { mutableStateOf<String?>(null) }
    var showTree by remember { mutableStateOf(false) }

    fun applyResult(res: JsonEngineResult, lang: String, actionLabel: String) {
        when (res) {
            is JsonEngineResult.Success -> {
                output = res.output
                outputLang = lang
                statusMeta = res.meta
                errorMsg = null
                showTree = false
                onLogAction(actionLabel)
            }
            is JsonEngineResult.Error -> {
                errorMsg = res.message
            }
        }
    }

    Scaffold(
        topBar = {
            ToolTopBar(
                title = "JSON Developer Studio",
                badge = "Mode A · Offline Engine · 2 MB Cap",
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
            OutlinedTextField(
                value = input,
                onValueChange = { input = it },
                label = { Text("JSON Input") },
                textStyle = TextStyle(fontFamily = JetBrainsMonoFontFamily, fontSize = 12.sp, color = theme.textPrimary),
                minLines = 5,
                maxLines = 10,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("json_input")
            )

            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Button(
                    onClick = { applyResult(JsonProcessingEngine.format(input, 2), "JSON", "Formatted JSON") },
                    modifier = Modifier.testTag("json_format_button")
                ) { Text("Beautify") }
                OutlinedButton(onClick = { applyResult(JsonProcessingEngine.minify(input), "JSON", "Minified JSON") }) { Text("Minify") }
                OutlinedButton(onClick = { applyResult(JsonProcessingEngine.sortKeys(input), "JSON", "Sorted JSON keys") }) { Text("Sort Keys") }
                OutlinedButton(onClick = { applyResult(JsonProcessingEngine.flatten(input), "JSON", "Flattened JSON") }) { Text("Flatten") }
                OutlinedButton(onClick = { showTree = !showTree; errorMsg = null }) { Text(if (showTree) "Hide Tree" else "Tree View") }
            }

            // Converters Row
            Text("CONVERT & GENERATE MODELS", style = MaterialTheme.typography.labelSmall, color = theme.textSecondary)
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                item { OutlinedButton(onClick = { applyResult(JsonProcessingEngine.toKotlinDataClass(input), "Kotlin", "JSON → Kotlin") }) { Text("Kotlin Data Class") } }
                item { OutlinedButton(onClick = { applyResult(JsonProcessingEngine.toTypeScriptInterface(input), "TypeScript", "JSON → TypeScript") }) { Text("TypeScript") } }
                item { OutlinedButton(onClick = { applyResult(JsonProcessingEngine.toYaml(input), "YAML", "JSON → YAML") }) { Text("YAML") } }
                item { OutlinedButton(onClick = { applyResult(JsonProcessingEngine.toCsv(input), "Text", "JSON → CSV") }) { Text("CSV") } }
                item { OutlinedButton(onClick = { applyResult(JsonProcessingEngine.toSqlInsert(input), "SQL", "JSON → SQL") }) { Text("SQL INSERT") } }
            }

            // JSON Path Query
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                OutlinedTextField(
                    value = pathExpr,
                    onValueChange = { pathExpr = it },
                    label = { Text("Path Query (e.g. $.nodes[0].host)") },
                    singleLine = true,
                    textStyle = TextStyle(fontFamily = JetBrainsMonoFontFamily, fontSize = 12.sp, color = theme.textPrimary),
                    modifier = Modifier.weight(1f)
                )
                Button(onClick = { applyResult(JsonProcessingEngine.queryPath(input, pathExpr), "JSON", "Queried $pathExpr") }) {
                    Text("Query")
                }
            }

            if (errorMsg != null) {
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = theme.error.copy(alpha = 0.14f),
                    border = BorderStroke(1.dp, theme.error)
                ) {
                    Text(
                        text = errorMsg ?: "",
                        color = theme.error,
                        style = MaterialTheme.typography.bodySmall,
                        modifier = Modifier.padding(12.dp)
                    )
                }
            }

            if (showTree) {
                val nodes = remember(input) { JsonProcessingEngine.buildTreeNodes(input) }
                DevCard {
                    Text("JSON Structure Tree (${nodes.size} nodes)", style = MaterialTheme.typography.titleSmall, color = theme.primaryAccent)
                    Spacer(Modifier.height(8.dp))
                    nodes.forEach { n ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(start = (n.depth * 14).dp, top = 3.dp, bottom = 3.dp),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = "${n.key}: ${n.valuePreview}",
                                fontFamily = JetBrainsMonoFontFamily,
                                fontSize = 12.sp,
                                color = theme.textPrimary,
                                modifier = Modifier.weight(1f)
                            )
                            StatusPill(n.typeLabel, theme.secondaryAccent)
                        }
                    }
                }
            }

            if (output.isNotEmpty() && !showTree) {
                CodeOutputBlock(
                    title = "Output ($outputLang)",
                    content = output,
                    language = outputLang,
                    metaBadge = statusMeta,
                    modifier = Modifier.testTag("json_output_block")
                )
            }
        }
    }
}

@Composable
fun EncodingStudioScreen(
    isFavorite: Boolean,
    onBack: () -> Unit,
    onToggleFavorite: () -> Unit,
    onLogAction: (String) -> Unit
) {
    val theme = LocalDevKitTheme.current
    var selectedFormat by remember { mutableStateOf(EncodingFormat.BASE64) }
    var input by remember { mutableStateOf("Apex DevKit · Offline Workstation") }
    var output by remember { mutableStateOf("") }
    var errorMsg by remember { mutableStateOf<String?>(null) }

    Scaffold(
        topBar = {
            ToolTopBar(
                title = "Encoding & Decoding",
                badge = "Mode A · 8 Local Codecs + UTF-8 Inspector",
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
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(EncodingFormat.entries) { fmt ->
                    FilterChip(
                        selected = selectedFormat == fmt,
                        onClick = { selectedFormat = fmt },
                        label = { Text(fmt.label) }
                    )
                }
            }

            OutlinedTextField(
                value = input,
                onValueChange = { input = it },
                label = { Text("Input Text") },
                textStyle = TextStyle(fontFamily = JetBrainsMonoFontFamily, fontSize = 13.sp, color = theme.textPrimary),
                minLines = 4,
                maxLines = 8,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("encoding_input")
            )

            Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                Button(
                    onClick = {
                        EncodingEngine.encode(input, selectedFormat).fold(
                            onSuccess = { output = it; errorMsg = null; onLogAction("Encoded ${selectedFormat.label}") },
                            onFailure = { errorMsg = it.message }
                        )
                    },
                    modifier = Modifier
                        .weight(1f)
                        .testTag("encode_button")
                ) { Text("Encode →") }
                OutlinedButton(
                    onClick = {
                        EncodingEngine.decode(input, selectedFormat).fold(
                            onSuccess = { output = it; errorMsg = null; onLogAction("Decoded ${selectedFormat.label}") },
                            onFailure = { errorMsg = it.message }
                        )
                    },
                    modifier = Modifier
                        .weight(1f)
                        .testTag("decode_button")
                ) { Text("← Decode") }
            }

            if (errorMsg != null) {
                Text(errorMsg ?: "", color = theme.error, style = MaterialTheme.typography.bodySmall)
            }

            if (output.isNotEmpty()) {
                CodeOutputBlock(title = "${selectedFormat.label} Result", content = output, language = "Text")
            }

            CodeOutputBlock(
                title = "UTF-8 & Code Point Inspector",
                content = remember(input) { EncodingEngine.inspectUtf8(input) },
                language = "Text"
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun RegexLabScreen(
    isFavorite: Boolean,
    onBack: () -> Unit,
    onToggleFavorite: () -> Unit,
    onLogAction: (String) -> Unit
) {
    val theme = LocalDevKitTheme.current
    var pattern by remember { mutableStateOf(RegexEngine.libraryPresets.first().pattern) }
    var testText by remember { mutableStateOf(RegexEngine.libraryPresets.first().sampleInput) }
    var replacement by remember { mutableStateOf("") }
    var flags by remember { mutableStateOf(RegexFlags()) }

    val result = remember(pattern, testText, flags, replacement) {
        RegexEngine.evaluate(pattern, testText, flags, replacement.ifEmpty { null })
    }

    val highlightedInput = remember(testText, result.matches, theme) {
        buildAnnotatedString {
            append(testText)
            result.matches.forEach { m ->
                if (m.start in 0..testText.length && m.end in m.start..testText.length) {
                    addStyle(
                        SpanStyle(
                            background = theme.primaryAccent.copy(alpha = 0.28f),
                            color = theme.primaryAccent,
                            fontWeight = FontWeight.Bold
                        ),
                        m.start,
                        m.end
                    )
                }
            }
        }
    }

    Scaffold(
        topBar = {
            ToolTopBar(
                title = "Regular Expression Lab",
                badge = "java.util.regex · 500ms ReDoS Guard",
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
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(RegexEngine.libraryPresets) { preset ->
                    FilterChip(
                        selected = pattern == preset.pattern,
                        onClick = {
                            pattern = preset.pattern
                            testText = preset.sampleInput
                            onLogAction("Loaded regex preset: ${preset.name}")
                        },
                        label = { Text(preset.name) }
                    )
                }
            }

            OutlinedTextField(
                value = pattern,
                onValueChange = { pattern = it },
                label = { Text("Regular Expression Pattern") },
                textStyle = TextStyle(fontFamily = JetBrainsMonoFontFamily, fontSize = 13.sp, color = theme.primaryAccent),
                singleLine = true,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("regex_pattern_input")
            )

            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                FilterChip(selected = flags.global, onClick = { flags = flags.copy(global = !flags.global) }, label = { Text("g · Global") })
                FilterChip(selected = flags.ignoreCase, onClick = { flags = flags.copy(ignoreCase = !flags.ignoreCase) }, label = { Text("i · IgnoreCase") })
                FilterChip(selected = flags.multiline, onClick = { flags = flags.copy(multiline = !flags.multiline) }, label = { Text("m · Multiline") })
                FilterChip(selected = flags.dotAll, onClick = { flags = flags.copy(dotAll = !flags.dotAll) }, label = { Text("s · DotAll") })
            }

            OutlinedTextField(
                value = testText,
                onValueChange = { testText = it },
                label = { Text("Test Input") },
                textStyle = TextStyle(fontFamily = JetBrainsMonoFontFamily, fontSize = 12.sp, color = theme.textPrimary),
                minLines = 4,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("regex_test_input")
            )

            OutlinedTextField(
                value = replacement,
                onValueChange = { replacement = it },
                label = { Text("Optional Replacement Template (e.g. [$0])") },
                singleLine = true,
                textStyle = TextStyle(fontFamily = JetBrainsMonoFontFamily, fontSize = 12.sp, color = theme.textPrimary),
                modifier = Modifier.fillMaxWidth()
            )

            if (result.errorMessage != null) {
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = theme.error.copy(alpha = 0.14f),
                    border = BorderStroke(1.dp, theme.error)
                ) {
                    Text(result.errorMessage, color = theme.error, modifier = Modifier.padding(12.dp), style = MaterialTheme.typography.bodySmall)
                }
            } else {
                DevCard {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text("Live Match Highlight", style = MaterialTheme.typography.titleSmall, color = theme.textPrimary)
                        StatusPill("${result.matches.size} matches · ${result.executionTimeMs}ms", theme.success)
                    }
                    Spacer(Modifier.height(8.dp))
                    Text(
                        text = highlightedInput,
                        fontFamily = JetBrainsMonoFontFamily,
                        fontSize = 13.sp,
                        color = theme.textPrimary
                    )
                    if (result.matches.isNotEmpty()) {
                        Spacer(Modifier.height(10.dp))
                        result.matches.take(15).forEach { m ->
                            val grp = if (m.groups.isNotEmpty()) " | groups: ${m.groups.joinToString(", ")}" else ""
                            Text(
                                text = "#${m.index + 1} [${m.start}..${m.end}] \"${m.value}\"$grp",
                                fontFamily = JetBrainsMonoFontFamily,
                                fontSize = 11.sp,
                                color = theme.textSecondary
                            )
                        }
                    }
                }
            }

            if (!result.replacedText.isNullOrEmpty() && replacement.isNotEmpty()) {
                CodeOutputBlock(title = "Replacement Preview", content = result.replacedText, language = "Text")
            }

            Text(
                text = RegexEngine.ENGINE_DESCRIPTION,
                style = MaterialTheme.typography.bodySmall,
                color = theme.textSecondary
            )
        }
    }
}
