package com.example.devkit.ui.tools

import android.annotation.SuppressLint
import android.webkit.ConsoleMessage
import android.webkit.WebChromeClient
import android.webkit.WebResourceRequest
import android.webkit.WebResourceResponse
import android.webkit.WebSettings
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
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
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import com.example.devkit.core.database.SavedApiRequestEntity
import com.example.devkit.engine.ApiAuthType
import com.example.devkit.engine.ApiRequestEngine
import com.example.devkit.engine.ApiRequestSpec
import com.example.devkit.engine.ApiResponseResult
import com.example.devkit.engine.DnsLookupResult
import com.example.devkit.engine.HttpMethod
import com.example.devkit.engine.NetworkDiagnosticsEngine
import com.example.devkit.engine.TcpProbeResult
import com.example.devkit.engine.TlsCertificateReport
import com.example.devkit.ui.components.CodeOutputBlock
import com.example.devkit.ui.components.DevCard
import com.example.devkit.ui.components.StatusPill
import com.example.devkit.ui.components.ToolTopBar
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.LocalDevKitTheme
import kotlinx.coroutines.launch
import java.io.ByteArrayInputStream

@Composable
fun RestApiClientScreen(
    savedRequests: List<SavedApiRequestEntity>,
    isFavorite: Boolean,
    onBack: () -> Unit,
    onToggleFavorite: () -> Unit,
    onSaveRequest: (SavedApiRequestEntity) -> Unit,
    onLogAction: (String) -> Unit
) {
    val theme = LocalDevKitTheme.current
    val scope = rememberCoroutineScope()

    var method by remember { mutableStateOf(HttpMethod.GET) }
    var url by remember { mutableStateOf("https://httpbin.org/get") }
    var headersRaw by remember { mutableStateOf("Accept: application/json") }
    var bodyRaw by remember { mutableStateOf("""{"client":"apex-devkit","mode":"verified-tls"}""") }
    var authType by remember { mutableStateOf(ApiAuthType.NONE) }
    var authValue by remember { mutableStateOf("") }
    var codeTarget by remember { mutableStateOf("cURL") }
    var isLoading by remember { mutableStateOf(false) }
    var response by remember { mutableStateOf<ApiResponseResult?>(null) }

    fun buildSpec(): ApiRequestSpec {
        val headerMap = headersRaw.lines()
            .mapNotNull { line ->
                val idx = line.indexOf(':')
                if (idx > 0) line.substring(0, idx).trim() to line.substring(idx + 1).trim() else null
            }.toMap()
        return ApiRequestSpec(
            method = method,
            url = url,
            headers = headerMap,
            body = bodyRaw,
            authType = authType,
            authValue = authValue
        )
    }

    Scaffold(
        topBar = {
            ToolTopBar(
                title = "REST API Client",
                badge = "OkHttp · Verified TLS · 2 MB Cap",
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
            if (savedRequests.isNotEmpty()) {
                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    items(savedRequests) { saved ->
                        FilterChip(
                            selected = url == saved.url && method.name == saved.method,
                            onClick = {
                                url = saved.url
                                method = runCatching { HttpMethod.valueOf(saved.method) }.getOrDefault(HttpMethod.GET)
                                bodyRaw = saved.body
                            },
                            label = { Text("${saved.method} · ${saved.name}") }
                        )
                    }
                }
            }

            LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                items(HttpMethod.entries) { m ->
                    FilterChip(selected = method == m, onClick = { method = m }, label = { Text(m.name) })
                }
            }

            OutlinedTextField(
                value = url,
                onValueChange = { url = it },
                label = { Text("Endpoint URL (HTTPS recommended)") },
                singleLine = true,
                textStyle = TextStyle(fontFamily = JetBrainsMonoFontFamily, fontSize = 12.sp, color = theme.textPrimary),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("api_url_input")
            )

            Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                Button(
                    enabled = !isLoading,
                    onClick = {
                        isLoading = true
                        val spec = buildSpec()
                        scope.launch {
                            val res = ApiRequestEngine.execute(spec)
                            response = res
                            isLoading = false
                            onLogAction("${spec.method.name} ${res.statusCode} (${res.elapsedMs}ms)")
                        }
                    },
                    modifier = Modifier
                        .weight(1.3f)
                        .testTag("api_send_button")
                ) {
                    if (isLoading) CircularProgressIndicator(strokeWidth = 2.dp, modifier = Modifier.height(18.dp))
                    else Text("Send ${method.name}")
                }
                OutlinedButton(
                    onClick = {
                        val name = url.removePrefix("https://").removePrefix("http://").take(26).ifBlank { "Saved Request" }
                        onSaveRequest(
                            SavedApiRequestEntity(
                                name = name,
                                method = method.name,
                                url = url.trim(),
                                body = bodyRaw
                            )
                        )
                    },
                    modifier = Modifier.weight(0.8f)
                ) { Text("Save") }
            }

            OutlinedTextField(
                value = headersRaw,
                onValueChange = { headersRaw = it },
                label = { Text("Headers (Key: Value per line)") },
                minLines = 2,
                textStyle = TextStyle(fontFamily = JetBrainsMonoFontFamily, fontSize = 12.sp, color = theme.textPrimary),
                modifier = Modifier.fillMaxWidth()
            )

            LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                items(ApiAuthType.entries) { a ->
                    FilterChip(selected = authType == a, onClick = { authType = a }, label = { Text(a.label) })
                }
            }
            if (authType != ApiAuthType.NONE) {
                OutlinedTextField(
                    value = authValue,
                    onValueChange = { authValue = it },
                    label = { Text(if (authType == ApiAuthType.BASIC) "username:password" else "Token / Key Value") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            }

            if (method.supportsBody) {
                OutlinedTextField(
                    value = bodyRaw,
                    onValueChange = { bodyRaw = it },
                    label = { Text("JSON / Raw Request Body") },
                    minLines = 3,
                    textStyle = TextStyle(fontFamily = JetBrainsMonoFontFamily, fontSize = 12.sp, color = theme.textPrimary),
                    modifier = Modifier.fillMaxWidth()
                )
            }

            // Response Viewer
            val resp = response
            if (resp != null) {
                DevCard(elevated = true) {
                    val ok = resp.statusCode in 200..299
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                        StatusPill(
                            text = if (resp.statusCode > 0) "${resp.statusCode} ${resp.statusMessage}" else "FAILED",
                            color = if (ok) theme.success else theme.error
                        )
                        StatusPill("${resp.elapsedMs} ms", theme.primaryAccent)
                        StatusPill("${resp.bodyBytes} B", theme.secondaryAccent)
                    }
                    if (resp.tlsInfo.isNotEmpty()) {
                        Spacer(Modifier.height(6.dp))
                        Text("TLS: ${resp.tlsInfo}", style = MaterialTheme.typography.labelSmall, color = theme.textSecondary)
                    }
                    if (resp.errorMessage != null) {
                        Spacer(Modifier.height(6.dp))
                        Text(resp.errorMessage, color = theme.error, style = MaterialTheme.typography.bodySmall)
                    }
                }
                if (resp.formattedBody.isNotEmpty()) {
                    CodeOutputBlock(
                        title = "Response Body${if (resp.truncated) " (Truncated at 2 MB)" else ""}",
                        content = resp.formattedBody,
                        language = "JSON"
                    )
                }
                if (resp.headers.isNotEmpty()) {
                    CodeOutputBlock(
                        title = "Response Headers (${resp.headers.size})",
                        content = resp.headers.joinToString("\n") { "${it.first}: ${it.second}" },
                        language = "Text"
                    )
                }
            }

            // Code Generator with Secret Redaction
            DevCard {
                Text("Generate Request Code (Secrets Redacted)", style = MaterialTheme.typography.titleSmall, color = theme.primaryAccent)
                Spacer(Modifier.height(6.dp))
                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    items(listOf("cURL", "Kotlin OkHttp", "JavaScript Fetch", "PHP cURL")) { target ->
                        FilterChip(selected = codeTarget == target, onClick = { codeTarget = target }, label = { Text(target) })
                    }
                }
                Spacer(Modifier.height(8.dp))
                CodeOutputBlock(
                    title = codeTarget,
                    content = ApiRequestEngine.generateCodeSnippet(buildSpec(), codeTarget, redactSecrets = true),
                    language = if (codeTarget.contains("Kotlin")) "Kotlin" else "Bash"
                )
            }
        }
    }
}

@Composable
fun NetworkSslScreen(
    isFavorite: Boolean,
    onBack: () -> Unit,
    onToggleFavorite: () -> Unit,
    onLogAction: (String) -> Unit
) {
    val theme = LocalDevKitTheme.current
    val scope = rememberCoroutineScope()
    var host by remember { mutableStateOf("github.com") }
    var portStr by remember { mutableStateOf("443") }
    var cidrInput by remember { mutableStateOf("192.168.10.42/24") }
    var busy by remember { mutableStateOf(false) }

    var dnsResult by remember { mutableStateOf<DnsLookupResult?>(null) }
    var tcpResult by remember { mutableStateOf<TcpProbeResult?>(null) }
    var tlsResult by remember { mutableStateOf<TlsCertificateReport?>(null) }

    val subnet = remember(cidrInput) { NetworkDiagnosticsEngine.calculateIpv4Subnet(cidrInput) }

    Scaffold(
        topBar = {
            ToolTopBar(
                title = "Network & TLS Inspector",
                badge = "DNS · TCP Timing · Live X.509 · CIDR",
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
            DevCard {
                Text("Authorized Host Diagnostics", style = MaterialTheme.typography.titleSmall, color = theme.primaryAccent)
                Spacer(Modifier.height(8.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = host,
                        onValueChange = { host = it },
                        label = { Text("Hostname") },
                        singleLine = true,
                        modifier = Modifier.weight(2f)
                    )
                    OutlinedTextField(
                        value = portStr,
                        onValueChange = { portStr = it },
                        label = { Text("Port") },
                        singleLine = true,
                        modifier = Modifier.weight(0.9f)
                    )
                }
                Spacer(Modifier.height(10.dp))
                Button(
                    enabled = !busy && host.isNotBlank(),
                    onClick = {
                        busy = true
                        val port = portStr.toIntOrNull() ?: 443
                        scope.launch {
                            dnsResult = NetworkDiagnosticsEngine.dnsLookup(host)
                            tcpResult = NetworkDiagnosticsEngine.tcpConnectProbe(host, port)
                            tlsResult = NetworkDiagnosticsEngine.inspectTlsCertificate(host, port)
                            busy = false
                            onLogAction("Inspected DNS/TCP/TLS for $host:$port")
                        }
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("run_net_diag_button")
                ) {
                    Text(if (busy) "Inspecting…" else "Run DNS + TCP + TLS Inspection")
                }
            }

            dnsResult?.let { dns ->
                DevCard {
                    Text("DNS Lookup (${dns.elapsedMs}ms)", style = MaterialTheme.typography.titleSmall, color = theme.primaryAccent)
                    if (dns.error != null) Text(dns.error, color = theme.error, style = MaterialTheme.typography.bodySmall)
                    else {
                        Text("Canonical: ${dns.canonicalHost}", style = MaterialTheme.typography.bodySmall, color = theme.textSecondary)
                        Text(dns.addresses.joinToString("\n"), fontFamily = JetBrainsMonoFontFamily, fontSize = 12.sp, color = theme.textPrimary)
                    }
                }
            }

            tcpResult?.let { tcp ->
                DevCard {
                    Row(horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                        Text("TCP Connect Probe :${tcp.port}", style = MaterialTheme.typography.titleSmall, color = theme.primaryAccent)
                        StatusPill(if (tcp.reachable) "${tcp.connectLatencyMs} ms" else "UNREACHABLE", if (tcp.reachable) theme.success else theme.error)
                    }
                    Text(tcp.note, style = MaterialTheme.typography.bodySmall, color = theme.textSecondary)
                }
            }

            tlsResult?.let { tls ->
                DevCard(elevated = true) {
                    Text("X.509 TLS Certificate Chain", style = MaterialTheme.typography.titleSmall, color = theme.primaryAccent)
                    if (tls.error != null) {
                        Text(tls.error, color = theme.error, style = MaterialTheme.typography.bodySmall)
                    } else {
                        Spacer(Modifier.height(6.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            StatusPill(tls.protocol, theme.success)
                            StatusPill("${tls.daysRemaining}d left", if (tls.daysRemaining > 14) theme.success else theme.warning)
                            StatusPill("Chain: ${tls.chainLength}", theme.secondaryAccent)
                        }
                        Spacer(Modifier.height(6.dp))
                        Text("Subject: ${tls.subject}", style = MaterialTheme.typography.bodySmall, color = theme.textPrimary)
                        Text("Issuer: ${tls.issuer}", style = MaterialTheme.typography.bodySmall, color = theme.textSecondary)
                        Text("Valid: ${tls.validFrom} → ${tls.validUntil}", style = MaterialTheme.typography.labelSmall, color = theme.textSecondary)
                        if (tls.subjectAltNames.isNotEmpty()) {
                            Text("SANs: ${tls.subjectAltNames.joinToString(", ")}", style = MaterialTheme.typography.labelSmall, color = theme.primaryAccent)
                        }
                        Spacer(Modifier.height(6.dp))
                        CodeOutputBlock(title = "SHA-256 Cert Fingerprint", content = tls.sha256Fingerprint, language = "Text")
                    }
                }
            }

            // Offline IPv4 CIDR Calculator
            DevCard {
                Text("Offline IPv4 CIDR / Subnet Calculator", style = MaterialTheme.typography.titleSmall, color = theme.primaryAccent)
                Spacer(Modifier.height(8.dp))
                OutlinedTextField(
                    value = cidrInput,
                    onValueChange = { cidrInput = it },
                    label = { Text("IPv4 CIDR (e.g. 10.0.0.0/24)") },
                    singleLine = true,
                    textStyle = TextStyle(fontFamily = JetBrainsMonoFontFamily, fontSize = 13.sp, color = theme.textPrimary),
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(Modifier.height(8.dp))
                if (subnet.error != null) {
                    Text(subnet.error, color = theme.error, style = MaterialTheme.typography.bodySmall)
                } else {
                    Text("Network   : ${subnet.cidr}", fontFamily = JetBrainsMonoFontFamily, fontSize = 12.sp, color = theme.textPrimary)
                    Text("Mask      : ${subnet.subnetMask}", fontFamily = JetBrainsMonoFontFamily, fontSize = 12.sp, color = theme.textPrimary)
                    Text("Broadcast : ${subnet.broadcastAddress}", fontFamily = JetBrainsMonoFontFamily, fontSize = 12.sp, color = theme.textPrimary)
                    Text("Range     : ${subnet.firstUsableHost} — ${subnet.lastUsableHost}", fontFamily = JetBrainsMonoFontFamily, fontSize = 12.sp, color = theme.primaryAccent)
                    Text("Usable    : ${subnet.usableHostCount} hosts", fontFamily = JetBrainsMonoFontFamily, fontSize = 12.sp, color = theme.success)
                }
            }
        }
    }
}

@SuppressLint("SetJavaScriptEnabled")
@Composable
fun WebPlaygroundScreen(
    isFavorite: Boolean,
    onBack: () -> Unit,
    onToggleFavorite: () -> Unit
) {
    val theme = LocalDevKitTheme.current
    var editorTab by remember { mutableIntStateOf(0) } // 0=HTML, 1=CSS, 2=JS
    var html by remember { mutableStateOf("<div class=\"card\">\n  <h2>Apex Sandbox</h2>\n  <p id=\"msg\">Isolated WebView ready.</p>\n  <button id=\"btn\">Run JS</button>\n</div>") }
    var css by remember { mutableStateOf("body { background: #080C14; color: #F8FAFC; font-family: sans-serif; padding: 16px; }\n.card { background: #0F172A; border: 1px solid #243244; border-radius: 12px; padding: 16px; }\nbutton { background: #00D9FF; color: #080C14; border: none; padding: 8px 14px; border-radius: 8px; font-weight: bold; }") }
    var js by remember { mutableStateOf("let count = 0;\ndocument.getElementById('btn').addEventListener('click', () => {\n  count++;\n  document.getElementById('msg').textContent = 'Clicked ' + count + ' time(s)!';\n  console.log('Sandbox click #' + count);\n});") }
    var allowExternalNetwork by remember { mutableStateOf(false) }
    var renderVersion by remember { mutableIntStateOf(1) }
    val consoleLogs = remember { mutableStateListOf<String>() }

    val combinedDoc = remember(html, css, js, renderVersion) {
        """
        <!doctype html>
        <html>
        <head><meta charset="utf-8"><meta name="viewport" content="width=device-width,initial-scale=1">
        <style>$css</style></head>
        <body>$html<script>$js</script></body>
        </html>
        """.trimIndent()
    }

    Scaffold(
        topBar = {
            ToolTopBar(
                title = "Isolated HTML/CSS/JS Lab",
                badge = "Mode B · No JS Bridge · File Access Off",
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
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Allow External Resources", style = MaterialTheme.typography.bodySmall, color = theme.textSecondary)
                    Switch(checked = allowExternalNetwork, onCheckedChange = { allowExternalNetwork = it })
                }
                Button(onClick = { consoleLogs.clear(); renderVersion++ }) { Text("Run") }
            }

            SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                listOf("HTML", "CSS", "JavaScript").forEachIndexed { idx, label ->
                    SegmentedButton(
                        selected = editorTab == idx,
                        onClick = { editorTab = idx },
                        shape = SegmentedButtonDefaults.itemShape(index = idx, count = 3)
                    ) { Text(label) }
                }
            }

            OutlinedTextField(
                value = when (editorTab) { 0 -> html; 1 -> css; else -> js },
                onValueChange = { when (editorTab) { 0 -> html = it; 1 -> css = it; else -> js = it } },
                minLines = 5,
                maxLines = 8,
                textStyle = TextStyle(fontFamily = JetBrainsMonoFontFamily, fontSize = 12.sp, color = theme.textPrimary),
                modifier = Modifier.fillMaxWidth()
            )

            Surface(
                shape = RoundedCornerShape(14.dp),
                border = BorderStroke(1.dp, theme.border),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(220.dp)
            ) {
                AndroidView(
                    factory = { ctx ->
                        WebView(ctx).apply {
                            settings.javaScriptEnabled = true
                            settings.allowFileAccess = false
                            settings.allowContentAccess = false
                            settings.domStorageEnabled = false
                            settings.databaseEnabled = false
                            settings.mixedContentMode = WebSettings.MIXED_CONTENT_NEVER_ALLOW
                            webChromeClient = object : WebChromeClient() {
                                override fun onConsoleMessage(msg: ConsoleMessage): Boolean {
                                    consoleLogs.add("[${msg.messageLevel()}] ${msg.message()}")
                                    return true
                                }
                            }
                        }
                    },
                    update = { webView ->
                        webView.settings.blockNetworkLoads = !allowExternalNetwork
                        webView.webViewClient = object : WebViewClient() {
                            override fun shouldInterceptRequest(view: WebView?, request: WebResourceRequest?): WebResourceResponse? {
                                val scheme = request?.url?.scheme?.lowercase() ?: ""
                                if (!allowExternalNetwork && (scheme == "http" || scheme == "https")) {
                                    return WebResourceResponse("text/plain", "utf-8", ByteArrayInputStream(ByteArray(0)))
                                }
                                return super.shouldInterceptRequest(view, request)
                            }
                        }
                        webView.loadDataWithBaseURL("about:blank", combinedDoc, "text/html", "UTF-8", null)
                    }
                )
            }

            if (consoleLogs.isNotEmpty()) {
                CodeOutputBlock(
                    title = "Sandbox Console (${consoleLogs.size})",
                    content = consoleLogs.joinToString("\n"),
                    language = "Text"
                )
            }
        }
    }
}
