package com.example.devkit.ui.tools

import android.widget.Toast
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.devkit.core.security.VaultSecretMeta
import com.example.devkit.engine.CryptographyEngine
import com.example.devkit.engine.HashAlgorithm
import com.example.devkit.engine.JwtEngine
import com.example.devkit.engine.JwtVerificationState
import com.example.devkit.ui.components.CodeOutputBlock
import com.example.devkit.ui.components.DevCard
import com.example.devkit.ui.components.StatusPill
import com.example.devkit.ui.components.ToolTopBar
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.LocalDevKitTheme
import java.util.Locale

@Composable
fun JwtDebuggerScreen(
    isFavorite: Boolean,
    onBack: () -> Unit,
    onToggleFavorite: () -> Unit,
    onLogAction: (String) -> Unit
) {
    val theme = LocalDevKitTheme.current
    val initialSample = remember {
        val now = System.currentTimeMillis() / 1000L
        JwtEngine.generateTestToken(
            """{"sub":"dev_1024","iss":"apex-devkit","role":"architect","iat":$now,"exp":${now + 3600}}""",
            "apex-local-demo-secret",
            "HS256"
        ).getOrDefault("")
    }

    var tokenInput by remember { mutableStateOf(initialSample) }
    var secretInput by remember { mutableStateOf("apex-local-demo-secret") }
    var selectedAlg by remember { mutableStateOf("HS256") }

    val inspection = remember(tokenInput, secretInput) {
        JwtEngine.inspect(tokenInput, secretInput)
    }

    val badgeColor = when (inspection.state) {
        JwtVerificationState.VALID_SIGNATURE -> theme.success
        JwtVerificationState.UNVERIFIED -> theme.warning
        JwtVerificationState.EXPIRED,
        JwtVerificationState.INVALID_SIGNATURE,
        JwtVerificationState.UNSUPPORTED_ALG,
        JwtVerificationState.MALFORMED -> theme.error
    }

    Scaffold(
        topBar = {
            ToolTopBar(
                title = "JWT Debugger & Verifier",
                badge = "100% Local · Decoding ≠ Authentication",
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
            DevCard(elevated = true) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    StatusPill(inspection.state.label, badgeColor)
                    StatusPill("ALG: ${inspection.algorithm}", theme.primaryAccent)
                }
                Spacer(Modifier.height(6.dp))
                Text(inspection.validityMessage, style = MaterialTheme.typography.bodySmall, color = theme.textSecondary)
            }

            OutlinedTextField(
                value = tokenInput,
                onValueChange = { tokenInput = it },
                label = { Text("JWT Token (stays strictly on-device)") },
                textStyle = TextStyle(fontFamily = JetBrainsMonoFontFamily, fontSize = 11.sp, color = theme.textPrimary),
                minLines = 3,
                maxLines = 6,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("jwt_token_input")
            )

            OutlinedTextField(
                value = secretInput,
                onValueChange = { secretInput = it },
                label = { Text("HMAC Secret (for HS256 / HS384 / HS512 Verification)") },
                singleLine = true,
                textStyle = TextStyle(fontFamily = JetBrainsMonoFontFamily, fontSize = 12.sp, color = theme.textPrimary),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("jwt_secret_input")
            )

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                listOf("HS256", "HS384", "HS512").forEach { alg ->
                    FilterChip(selected = selectedAlg == alg, onClick = { selectedAlg = alg }, label = { Text(alg) })
                }
                Spacer(Modifier.weight(1f))
                Button(onClick = {
                    val now = System.currentTimeMillis() / 1000L
                    val payload = """{"sub":"test_user","iss":"apex-devkit","iat":$now,"exp":${now + 7200}}"""
                    JwtEngine.generateTestToken(payload, secretInput.ifBlank { "dev-secret" }, selectedAlg).onSuccess {
                        tokenInput = it
                        onLogAction("Minted $selectedAlg test JWT")
                    }
                }) { Text("Mint Test") }
            }

            if (inspection.claims.isNotEmpty()) {
                DevCard {
                    Text("Registered Claims", style = MaterialTheme.typography.titleSmall, color = theme.primaryAccent)
                    Spacer(Modifier.height(8.dp))
                    inspection.claims.forEach { c ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 3.dp),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text("${c.label} (${c.key})", style = MaterialTheme.typography.labelMedium, color = theme.textSecondary)
                            Text(c.detail.ifEmpty { c.value }, style = MaterialTheme.typography.labelMedium, color = theme.textPrimary)
                        }
                    }
                }
            }

            if (inspection.headerPretty.isNotEmpty()) {
                CodeOutputBlock(title = "Decoded Header", content = inspection.headerPretty, language = "JSON")
                CodeOutputBlock(title = "Decoded Payload", content = inspection.payloadPretty, language = "JSON")
            }
        }
    }
}

@Composable
fun CryptoHashScreen(
    isFavorite: Boolean,
    onBack: () -> Unit,
    onToggleFavorite: () -> Unit,
    onLogAction: (String) -> Unit
) {
    val theme = LocalDevKitTheme.current
    var modeTab by remember { mutableIntStateOf(0) } // 0 = Hash/HMAC, 1 = Generators, 2 = AES-256-GCM
    var plainInput by remember { mutableStateOf("Apex DevKit Cryptographic Engine") }
    var hmacKey by remember { mutableStateOf("webhook-signing-key") }
    var expectedChecksum by remember { mutableStateOf("") }

    var passLen by remember { mutableIntStateOf(20) }
    var generatedPassword by remember { mutableStateOf(CryptographyEngine.generatePassword(20)) }
    var generatedUuid by remember { mutableStateOf(CryptographyEngine.generateUuidV4()) }
    var generatedUlid by remember { mutableStateOf(CryptographyEngine.generateUlid()) }
    var generatedApiKey by remember { mutableStateOf(CryptographyEngine.generateApiKey()) }

    var aesText by remember { mutableStateOf("Confidential deployment note") }
    var aesPassphrase by remember { mutableStateOf("strong-passphrase") }
    var aesResult by remember { mutableStateOf("") }
    var aesError by remember { mutableStateOf<String?>(null) }

    Scaffold(
        topBar = {
            ToolTopBar(
                title = "Hashing & Cryptography",
                badge = "JCA / SecureRandom · Zero History Storage",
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
                listOf("Hash & HMAC", "Generators", "AES-256-GCM").forEachIndexed { idx, label ->
                    SegmentedButton(
                        selected = modeTab == idx,
                        onClick = { modeTab = idx },
                        shape = SegmentedButtonDefaults.itemShape(index = idx, count = 3)
                    ) { Text(label, maxLines = 1) }
                }
            }

            when (modeTab) {
                0 -> {
                    OutlinedTextField(
                        value = plainInput,
                        onValueChange = { plainInput = it },
                        label = { Text("Input Text") },
                        minLines = 3,
                        textStyle = TextStyle(fontFamily = JetBrainsMonoFontFamily, fontSize = 12.sp, color = theme.textPrimary),
                        modifier = Modifier.fillMaxWidth()
                    )
                    val hashes = remember(plainInput) { CryptographyEngine.computeAllHashes(plainInput) }
                    hashes.forEach { (alg, digest) ->
                        CodeOutputBlock(
                            title = alg.label,
                            content = digest,
                            language = "Text",
                            metaBadge = if (alg.isLegacy) "Legacy Only" else "Secure"
                        )
                    }

                    DevCard {
                        Text("HMAC-SHA256 & Constant-Time Checksum Verify", style = MaterialTheme.typography.titleSmall, color = theme.primaryAccent)
                        Spacer(Modifier.height(8.dp))
                        OutlinedTextField(
                            value = hmacKey,
                            onValueChange = { hmacKey = it },
                            label = { Text("HMAC Secret Key") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                        Spacer(Modifier.height(8.dp))
                        val hmacHex = remember(plainInput, hmacKey) {
                            CryptographyEngine.hmac(plainInput, hmacKey).getOrDefault("Enter non-empty secret")
                        }
                        CodeOutputBlock(title = "HMAC-SHA256", content = hmacHex, language = "Text")
                        Spacer(Modifier.height(8.dp))
                        OutlinedTextField(
                            value = expectedChecksum,
                            onValueChange = { expectedChecksum = it },
                            label = { Text("Paste Expected SHA-256 to Verify") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                        if (expectedChecksum.isNotBlank()) {
                            val match = CryptographyEngine.verifyChecksumConstantTime(expectedChecksum, hashes[HashAlgorithm.SHA256].orEmpty())
                            Spacer(Modifier.height(6.dp))
                            StatusPill(
                                text = if (match) "SHA-256 MATCH VERIFIED" else "CHECKSUM MISMATCH",
                                color = if (match) theme.success else theme.error
                            )
                        }
                    }
                }

                1 -> {
                    DevCard {
                        Text("SecureRandom Password (${passLen} chars · %.1f bits)".format(Locale.US, generatedPassword.entropyBits), style = MaterialTheme.typography.titleSmall, color = theme.primaryAccent)
                        Slider(
                            value = passLen.toFloat(),
                            onValueChange = {
                                passLen = it.toInt()
                                generatedPassword = CryptographyEngine.generatePassword(passLen)
                            },
                            valueRange = 12f..48f
                        )
                        CodeOutputBlock(title = "Password", content = generatedPassword.password, language = "Text")
                        Spacer(Modifier.height(10.dp))
                        Button(
                            onClick = {
                                generatedPassword = CryptographyEngine.generatePassword(passLen)
                                generatedUuid = CryptographyEngine.generateUuidV4()
                                generatedUlid = CryptographyEngine.generateUlid()
                                generatedApiKey = CryptographyEngine.generateApiKey()
                                onLogAction("Generated cryptographic identifiers")
                            },
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("regenerate_crypto_button")
                        ) { Text("Regenerate All with SecureRandom") }
                    }

                    CodeOutputBlock(title = "UUID v4", content = generatedUuid, language = "Text")
                    CodeOutputBlock(title = "ULID (Lexicographically Sortable)", content = generatedUlid, language = "Text")
                    CodeOutputBlock(title = "API Key (192-bit Entropy)", content = generatedApiKey, language = "Text")
                }

                else -> {
                    DevCard {
                        Text("AES-256-GCM (PBKDF2-HMAC-SHA256 · 100k iter)", style = MaterialTheme.typography.titleSmall, color = theme.primaryAccent)
                        Text("Generates unique random 16-byte salt & 96-bit nonce per encryption.", style = MaterialTheme.typography.bodySmall, color = theme.textSecondary)
                        Spacer(Modifier.height(10.dp))
                        OutlinedTextField(
                            value = aesText,
                            onValueChange = { aesText = it },
                            label = { Text("Plaintext or v1:salt:iv:ct Payload") },
                            minLines = 3,
                            textStyle = TextStyle(fontFamily = JetBrainsMonoFontFamily, fontSize = 12.sp, color = theme.textPrimary),
                            modifier = Modifier.fillMaxWidth()
                        )
                        Spacer(Modifier.height(8.dp))
                        OutlinedTextField(
                            value = aesPassphrase,
                            onValueChange = { aesPassphrase = it },
                            label = { Text("Passphrase (min 6 chars)") },
                            singleLine = true,
                            visualTransformation = PasswordVisualTransformation(),
                            modifier = Modifier.fillMaxWidth()
                        )
                        Spacer(Modifier.height(10.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                            Button(
                                onClick = {
                                    CryptographyEngine.encryptAesGcm(aesText, aesPassphrase).fold(
                                        onSuccess = { aesResult = it; aesError = null; onLogAction("AES-256-GCM encrypt") },
                                        onFailure = { aesError = it.message }
                                    )
                                },
                                modifier = Modifier.weight(1f)
                            ) { Text("Encrypt") }
                            OutlinedButton(
                                onClick = {
                                    CryptographyEngine.decryptAesGcm(aesText, aesPassphrase).fold(
                                        onSuccess = { aesResult = it; aesError = null; onLogAction("AES-256-GCM decrypt") },
                                        onFailure = { aesError = it.message ?: "Authentication tag verification failed" }
                                    )
                                },
                                modifier = Modifier.weight(1f)
                            ) { Text("Decrypt") }
                        }
                    }
                    if (aesError != null) {
                        Text(aesError ?: "", color = theme.error, style = MaterialTheme.typography.bodySmall)
                    }
                    if (aesResult.isNotEmpty()) {
                        CodeOutputBlock(title = "AES-GCM Output", content = aesResult, language = "Text")
                    }
                }
            }
        }
    }
}

@Composable
fun SecureVaultScreen(
    secrets: List<VaultSecretMeta>,
    isHardwareKeystore: Boolean,
    isFavorite: Boolean,
    onBack: () -> Unit,
    onToggleFavorite: () -> Unit,
    onAddSecret: (String, String, String, String, (Result<Unit>) -> Unit) -> Unit,
    onReadSecret: (String) -> String?,
    onDeleteSecret: (String) -> Unit
) {
    val theme = LocalDevKitTheme.current
    val clipboard = LocalClipboardManager.current
    val context = LocalContext.current

    var label by remember { mutableStateOf("") }
    var category by remember { mutableStateOf("API Token") }
    var refKey by remember { mutableStateOf("") }
    var value by remember { mutableStateOf("") }
    var revealedId by remember { mutableStateOf<String?>(null) }
    var revealedValue by remember { mutableStateOf<String?>(null) }

    Scaffold(
        topBar = {
            ToolTopBar(
                title = "Secure Credential Vault",
                badge = if (isHardwareKeystore) "Android Keystore · AES-256-GCM" else "Encrypted Local Vault",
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
            DevCard(elevated = true) {
                Text("Add Encrypted Secret", style = MaterialTheme.typography.titleSmall, color = theme.primaryAccent)
                Text(
                    "Stored encrypted in noBackupFilesDir — never persisted in Room SQLite or plaintext logs.",
                    style = MaterialTheme.typography.bodySmall,
                    color = theme.textSecondary
                )
                Spacer(Modifier.height(10.dp))
                OutlinedTextField(
                    value = label,
                    onValueChange = { label = it },
                    label = { Text("Display Label (e.g. Staging Bearer)") },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("vault_label_input")
                )
                Spacer(Modifier.height(8.dp))
                OutlinedTextField(
                    value = refKey,
                    onValueChange = { refKey = it },
                    label = { Text("Reference Key (e.g. STAGING_API_TOKEN)") },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("vault_ref_input")
                )
                Spacer(Modifier.height(8.dp))
                OutlinedTextField(
                    value = value,
                    onValueChange = { value = it },
                    label = { Text("Secret Value") },
                    singleLine = true,
                    visualTransformation = PasswordVisualTransformation(),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("vault_value_input")
                )
                Spacer(Modifier.height(10.dp))
                Button(
                    enabled = label.isNotBlank() && refKey.isNotBlank() && value.isNotEmpty(),
                    onClick = {
                        onAddSecret(label, category, refKey, value) { res ->
                            if (res.isSuccess) {
                                label = ""
                                refKey = ""
                                value = ""
                            }
                        }
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("vault_save_button")
                ) { Text("Encrypt & Store Secret") }
            }

            if (secrets.isEmpty()) {
                DevCard {
                    Text("Vault is empty", style = MaterialTheme.typography.titleSmall, color = theme.textPrimary)
                    Text("Add API keys, webhook signing secrets, or bearer tokens to store them safely under AES-256-GCM.", style = MaterialTheme.typography.bodySmall, color = theme.textSecondary)
                }
            } else {
                secrets.forEach { item ->
                    val isRevealed = revealedId == item.id
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = theme.surface,
                        border = BorderStroke(1.dp, theme.border),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(item.label, style = MaterialTheme.typography.titleSmall, color = theme.textPrimary)
                                    Text("{{vault.${item.referenceKey}}}", style = MaterialTheme.typography.labelSmall, color = theme.primaryAccent)
                                }
                                Row {
                                    IconButton(onClick = {
                                        if (isRevealed) {
                                            revealedId = null
                                            revealedValue = null
                                        } else {
                                            revealedId = item.id
                                            revealedValue = onReadSecret(item.id)
                                        }
                                    }) {
                                        Icon(
                                            if (isRevealed) Icons.Filled.VisibilityOff else Icons.Filled.Visibility,
                                            contentDescription = "Toggle visibility",
                                            tint = theme.textSecondary,
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }
                                    IconButton(onClick = {
                                        val secret = onReadSecret(item.id)
                                        if (secret != null) {
                                            clipboard.setText(AnnotatedString(secret))
                                            Toast.makeText(context, "Secret copied to clipboard", Toast.LENGTH_SHORT).show()
                                        }
                                    }) {
                                        Icon(Icons.Filled.ContentCopy, contentDescription = "Copy secret", tint = theme.primaryAccent, modifier = Modifier.size(18.dp))
                                    }
                                    IconButton(onClick = { onDeleteSecret(item.id) }) {
                                        Icon(Icons.Filled.Delete, contentDescription = "Delete secret", tint = theme.error, modifier = Modifier.size(18.dp))
                                    }
                                }
                            }
                            if (isRevealed && revealedValue != null) {
                                Text(
                                    text = revealedValue ?: "",
                                    fontFamily = JetBrainsMonoFontFamily,
                                    fontSize = 12.sp,
                                    color = theme.warning
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
