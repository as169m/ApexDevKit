package com.example.devkit.core.registry

enum class ToolCategory(val label: String) {
    DATA("Data & Formats"),
    SECURITY("Security & Crypto"),
    API_NET("API & Network"),
    CODE("Code & Frontend"),
    UTILITIES("Dev Utilities")
}

enum class SecurityClassification(val badge: String) {
    OFFLINE_SAFE("Offline Safe"),
    SENSITIVE_LOCAL("Sensitive Local"),
    NETWORK_OUTBOUND("Outbound Network"),
    ISOLATED_SANDBOX("Isolated Sandbox")
}

enum class ExecutionMode(val label: String) {
    MODE_A_NATIVE_OFFLINE("Mode A · Native Offline"),
    MODE_B_ISOLATED_WEBVIEW("Mode B · Isolated WebView"),
    MODE_NETWORK_VERIFIED("Verified TLS Network")
}

data class DevToolDescriptor(
    val id: String,
    val name: String,
    val shortName: String,
    val description: String,
    val category: ToolCategory,
    val route: String,
    val offlineAvailable: Boolean,
    val securityClassification: SecurityClassification,
    val executionMode: ExecutionMode,
    val keywords: List<String> = emptyList(),
    val defaultFavorite: Boolean = false
)

object ToolRegistry {
    const val ROUTE_JSON = "tool/json"
    const val ROUTE_API_CLIENT = "tool/api_client"
    const val ROUTE_JWT = "tool/jwt"
    const val ROUTE_REGEX = "tool/regex"
    const val ROUTE_ENCODING = "tool/encoding"
    const val ROUTE_CRYPTO = "tool/crypto"
    const val ROUTE_TIME_NUMBER = "tool/time_number"
    const val ROUTE_TEXT_DIFF = "tool/text_diff"
    const val ROUTE_COLOR_CSS = "tool/color_css"
    const val ROUTE_SNIPPETS = "tool/snippets"
    const val ROUTE_NETWORK_SSL = "tool/network_ssl"
    const val ROUTE_VAULT = "tool/vault"
    const val ROUTE_PLAYGROUND = "tool/playground"

    val allTools: List<DevToolDescriptor> = listOf(
        DevToolDescriptor(
            id = "json_studio",
            name = "JSON Developer Studio",
            shortName = "JSON Studio",
            description = "Format, minify, validate, flatten, query paths, and generate Kotlin/TS/SQL/CSV/YAML models.",
            category = ToolCategory.DATA,
            route = ROUTE_JSON,
            offlineAvailable = true,
            securityClassification = SecurityClassification.OFFLINE_SAFE,
            executionMode = ExecutionMode.MODE_A_NATIVE_OFFLINE,
            keywords = listOf("json", "format", "minify", "validate", "schema", "kotlin", "typescript", "yaml", "csv"),
            defaultFavorite = true
        ),
        DevToolDescriptor(
            id = "rest_api_client",
            name = "REST API Client",
            shortName = "API Client",
            description = "Send real HTTP/HTTPS requests with headers, auth, response timing, JSON preview, and code export.",
            category = ToolCategory.API_NET,
            route = ROUTE_API_CLIENT,
            offlineAvailable = false,
            securityClassification = SecurityClassification.NETWORK_OUTBOUND,
            executionMode = ExecutionMode.MODE_NETWORK_VERIFIED,
            keywords = listOf("http", "rest", "api", "postman", "curl", "get", "post", "headers", "okhttp"),
            defaultFavorite = true
        ),
        DevToolDescriptor(
            id = "jwt_debugger",
            name = "JWT Debugger & Verifier",
            shortName = "JWT Debugger",
            description = "Decode JWT header/payload, inspect exp/nbf/iat claims, verify HS256/384/512 signatures, and mint test tokens.",
            category = ToolCategory.SECURITY,
            route = ROUTE_JWT,
            offlineAvailable = true,
            securityClassification = SecurityClassification.SENSITIVE_LOCAL,
            executionMode = ExecutionMode.MODE_A_NATIVE_OFFLINE,
            keywords = listOf("jwt", "token", "oauth", "hmac", "hs256", "claims", "decode", "verify"),
            defaultFavorite = true
        ),
        DevToolDescriptor(
            id = "regex_lab",
            name = "Regular Expression Lab",
            shortName = "Regex Lab",
            description = "Live match highlighting, capture groups, replacement preview, ReDoS timeout guard & pattern library.",
            category = ToolCategory.DATA,
            route = ROUTE_REGEX,
            offlineAvailable = true,
            securityClassification = SecurityClassification.OFFLINE_SAFE,
            executionMode = ExecutionMode.MODE_A_NATIVE_OFFLINE,
            keywords = listOf("regex", "regexp", "pattern", "match", "pan", "gstin", "email", "replace"),
            defaultFavorite = true
        ),
        DevToolDescriptor(
            id = "encoding_studio",
            name = "Encoding & Decoding",
            shortName = "Encoders",
            description = "Base64, Base64URL, URL, HTML entities, Unicode escapes, Hex, Binary, and UTF-8 byte inspection.",
            category = ToolCategory.DATA,
            route = ROUTE_ENCODING,
            offlineAvailable = true,
            securityClassification = SecurityClassification.OFFLINE_SAFE,
            executionMode = ExecutionMode.MODE_A_NATIVE_OFFLINE,
            keywords = listOf("base64", "url", "hex", "binary", "html", "unicode", "utf8", "encode", "decode"),
            defaultFavorite = true
        ),
        DevToolDescriptor(
            id = "crypto_hash",
            name = "Hashing & Cryptography",
            shortName = "Crypto & Hash",
            description = "SHA-256/384/512, HMAC, checksum verify, secure password/API key/UUID generator, and AES-256-GCM.",
            category = ToolCategory.SECURITY,
            route = ROUTE_CRYPTO,
            offlineAvailable = true,
            securityClassification = SecurityClassification.SENSITIVE_LOCAL,
            executionMode = ExecutionMode.MODE_A_NATIVE_OFFLINE,
            keywords = listOf("sha256", "hash", "hmac", "aes", "gcm", "uuid", "password", "checksum", "md5"),
            defaultFavorite = true
        ),
        DevToolDescriptor(
            id = "time_cron_number",
            name = "Timestamp, Cron & Base",
            shortName = "Time & Cron",
            description = "Unix/ISO/IST timestamp converter, cron expression validator & schedule preview, base & bitwise calculator.",
            category = ToolCategory.UTILITIES,
            route = ROUTE_TIME_NUMBER,
            offlineAvailable = true,
            securityClassification = SecurityClassification.OFFLINE_SAFE,
            executionMode = ExecutionMode.MODE_A_NATIVE_OFFLINE,
            keywords = listOf("timestamp", "epoch", "unix", "ist", "cron", "binary", "hex", "bitwise", "bytes")
        ),
        DevToolDescriptor(
            id = "text_diff_studio",
            name = "Text Studio & Diff",
            shortName = "Text & Diff",
            description = "Case converters (camel/snake/kebab/Pascal), line dedupe/sort, extractors, and unified text diff.",
            category = ToolCategory.UTILITIES,
            route = ROUTE_TEXT_DIFF,
            offlineAvailable = true,
            securityClassification = SecurityClassification.OFFLINE_SAFE,
            executionMode = ExecutionMode.MODE_A_NATIVE_OFFLINE,
            keywords = listOf("text", "diff", "compare", "case", "camel", "snake", "kebab", "sort", "extract")
        ),
        DevToolDescriptor(
            id = "color_css_studio",
            name = "Color & CSS Studio",
            shortName = "Color & CSS",
            description = "HEX/RGB/HSL converter, WCAG AA/AAA contrast ratio checker, palette generator, and CSS code output.",
            category = ToolCategory.CODE,
            route = ROUTE_COLOR_CSS,
            offlineAvailable = true,
            securityClassification = SecurityClassification.OFFLINE_SAFE,
            executionMode = ExecutionMode.MODE_A_NATIVE_OFFLINE,
            keywords = listOf("color", "hex", "rgb", "hsl", "wcag", "contrast", "css", "gradient", "shadow")
        ),
        DevToolDescriptor(
            id = "snippet_manager",
            name = "Code Snippet Manager",
            shortName = "Snippets",
            description = "Offline parameterized snippet library for PHP, Kotlin, React, Python, SQL, Docker, and Git.",
            category = ToolCategory.CODE,
            route = ROUTE_SNIPPETS,
            offlineAvailable = true,
            securityClassification = SecurityClassification.OFFLINE_SAFE,
            executionMode = ExecutionMode.MODE_A_NATIVE_OFFLINE,
            keywords = listOf("snippet", "template", "php", "mysqli", "kotlin", "react", "python", "sql")
        ),
        DevToolDescriptor(
            id = "web_playground",
            name = "Isolated HTML/CSS/JS Lab",
            shortName = "Web Sandbox",
            description = "Local HTML, CSS & JS playground in a hardened WebView with network access blocked by default.",
            category = ToolCategory.CODE,
            route = ROUTE_PLAYGROUND,
            offlineAvailable = true,
            securityClassification = SecurityClassification.ISOLATED_SANDBOX,
            executionMode = ExecutionMode.MODE_B_ISOLATED_WEBVIEW,
            keywords = listOf("html", "css", "javascript", "playground", "preview", "sandbox", "webview")
        ),
        DevToolDescriptor(
            id = "network_ssl_diag",
            name = "Network & TLS Inspector",
            shortName = "Net & TLS",
            description = "DNS lookup, TCP connect timing, live TLS certificate chain & expiry inspector, and CIDR subnet math.",
            category = ToolCategory.API_NET,
            route = ROUTE_NETWORK_SSL,
            offlineAvailable = false,
            securityClassification = SecurityClassification.NETWORK_OUTBOUND,
            executionMode = ExecutionMode.MODE_NETWORK_VERIFIED,
            keywords = listOf("dns", "tls", "ssl", "certificate", "cidr", "subnet", "tcp", "network", "ip")
        ),
        DevToolDescriptor(
            id = "credential_vault",
            name = "Secure Credential Vault",
            shortName = "Secret Vault",
            description = "Android Keystore AES-256-GCM encrypted store for API tokens, webhook secrets & keys.",
            category = ToolCategory.SECURITY,
            route = ROUTE_VAULT,
            offlineAvailable = true,
            securityClassification = SecurityClassification.SENSITIVE_LOCAL,
            executionMode = ExecutionMode.MODE_A_NATIVE_OFFLINE,
            keywords = listOf("vault", "secret", "keystore", "token", "credential", "aes")
        )
    )

    fun findById(id: String): DevToolDescriptor? = allTools.firstOrNull { it.id == id }

    fun search(query: String): List<DevToolDescriptor> {
        val q = query.trim().lowercase()
        if (q.isEmpty()) return allTools
        return allTools.filter { tool ->
            tool.name.lowercase().contains(q) ||
                tool.shortName.lowercase().contains(q) ||
                tool.description.lowercase().contains(q) ||
                tool.category.label.lowercase().contains(q) ||
                tool.keywords.any { it.contains(q) }
        }
    }
}
