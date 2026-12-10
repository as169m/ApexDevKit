package com.example

import com.example.devkit.core.sdk.ApexSecretRedactor
import com.example.devkit.engine.CaseStyle
import com.example.devkit.engine.ColorDesignEngine
import com.example.devkit.engine.CryptographyEngine
import com.example.devkit.engine.DiffLineType
import com.example.devkit.engine.EncodingEngine
import com.example.devkit.engine.EncodingFormat
import com.example.devkit.engine.HashAlgorithm
import com.example.devkit.engine.JsonEngineResult
import com.example.devkit.engine.JsonProcessingEngine
import com.example.devkit.engine.JwtEngine
import com.example.devkit.engine.JwtVerificationState
import com.example.devkit.engine.NetworkDiagnosticsEngine
import com.example.devkit.engine.ProjectDetectorEngine
import com.example.devkit.engine.RegexEngine
import com.example.devkit.engine.RgbColor
import com.example.devkit.engine.TextProcessingEngine
import com.example.devkit.engine.TimestampNumberEngine
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class DevKitEnginesUnitTest {

    @Test
    fun json_format_minify_path_and_kotlin_model() {
        val raw = """{"user":{"name":"Asha","roles":["admin","dev"]},"active":true}"""
        val formatted = JsonProcessingEngine.format(raw, 2)
        assertTrue(formatted is JsonEngineResult.Success)
        val path = JsonProcessingEngine.queryPath(raw, "$.user.roles[0]")
        assertTrue(path is JsonEngineResult.Success)
        assertEquals("admin", (path as JsonEngineResult.Success).output)

        val kt = JsonProcessingEngine.toKotlinDataClass(raw, "Account")
        assertTrue(kt is JsonEngineResult.Success)
        assertTrue((kt as JsonEngineResult.Success).output.contains("data class Account"))
    }

    @Test
    fun encoding_roundtrip_all_formats() {
        val sample = "Apex DevKit <test> & 100%"
        for (fmt in EncodingFormat.entries) {
            val enc = EncodingEngine.encode(sample, fmt).getOrThrow()
            val dec = EncodingEngine.decode(enc, fmt).getOrThrow()
            assertEquals("Roundtrip failed for $fmt", sample, dec)
        }
    }

    @Test
    fun jwt_mint_verify_and_reject_alg_none() {
        val now = 1_800_000_000L
        val payload = """{"sub":"eng_1","iat":$now,"exp":${now + 3600}}"""
        val secret = "unit-test-hmac-secret-256"
        val token = JwtEngine.generateTestToken(payload, secret, "HS256").getOrThrow()

        val valid = JwtEngine.inspect(token, secret, nowEpochSec = now + 60)
        assertEquals(JwtVerificationState.VALID_SIGNATURE, valid.state)

        val badSig = JwtEngine.inspect(token, "wrong-secret", nowEpochSec = now + 60)
        assertEquals(JwtVerificationState.INVALID_SIGNATURE, badSig.state)

        val expired = JwtEngine.inspect(token, secret, nowEpochSec = now + 7200)
        assertEquals(JwtVerificationState.EXPIRED, expired.state)

        // Unsigned 'none' token must be rejected
        val noneToken = "eyJhbGciOiJub25lIiwidHlwIjoiSldUIn0.eyJzdWIiOiJhZG1pbiJ9."
        val noneRes = JwtEngine.inspect(noneToken, "")
        assertEquals(JwtVerificationState.UNSUPPORTED_ALG, noneRes.state)
    }

    @Test
    fun regex_matches_and_redos_timeout_protection() {
        val ok = RegexEngine.evaluate("\\b[1-9][0-9]{5}\\b", "PIN: 560001 and 400051")
        assertEquals(2, ok.matches.size)
        assertFalse(ok.timedOut)

        // Non-skippable nested wildcard backtracking pattern with short timeout
        val evil = RegexEngine.evaluate(
            patternText = "^(.*a){18}[0-9]$",
            input = "a".repeat(35) + "1!",
            timeoutMs = 25L
        )
        assertTrue("Expected ReDoS guard to abort backtracking, got: $evil", evil.timedOut)
    }

    @Test
    fun crypto_sha256_vector_and_aes_gcm_roundtrip() {
        // NIST SHA-256 vector for "abc"
        assertEquals(
            "ba7816bf8f01cfea414140de5dae2223b00361a396177a9cb410ff61f20015ad",
            CryptographyEngine.hash("abc", HashAlgorithm.SHA256)
        )
        assertTrue(
            CryptographyEngine.verifyChecksumConstantTime(
                "BA7816BF8F01CFEA414140DE5DAE2223B00361A396177A9CB410FF61F20015AD",
                CryptographyEngine.hash("abc", HashAlgorithm.SHA256)
            )
        )

        val encrypted = CryptographyEngine.encryptAesGcm("Top Secret Config", "passphrase123").getOrThrow()
        assertTrue(encrypted.startsWith("v1:"))
        val decrypted = CryptographyEngine.decryptAesGcm(encrypted, "passphrase123").getOrThrow()
        assertEquals("Top Secret Config", decrypted)
        assertTrue(CryptographyEngine.decryptAesGcm(encrypted, "wrong-pass").isFailure)
    }

    @Test
    fun timestamp_cron_and_base_conversions() {
        val conv = TimestampNumberEngine.convertEpoch("1700000000", "Asia/Kolkata").getOrThrow()
        assertEquals(1700000000L, conv.epochSeconds)
        assertEquals("2023-11-14T22:13:20Z", conv.isoUtc)

        val cron = TimestampNumberEngine.inspectCron("*/15 * * * *", "UTC", count = 5, fromEpochMillis = 1700000000_000L)
        assertTrue(cron.isValid)
        assertEquals(5, cron.nextOccurrences.size)

        val base = TimestampNumberEngine.convertBase("FF", 16)
        assertEquals("255", base.decimal)
        assertEquals("11111111", base.binary)
    }

    @Test
    fun text_case_and_unified_diff() {
        assertEquals("apexDevkit", TextProcessingEngine.convertCase("apex_devkit", CaseStyle.CAMEL))
        assertEquals("APEX_DEVKIT", TextProcessingEngine.convertCase("apexDevkit", CaseStyle.CONSTANT))

        val diff = TextProcessingEngine.computeLineDiff("a\nb\nc", "a\nx\nc")
        assertTrue(diff.any { it.type == DiffLineType.REMOVED && it.content == "b" })
        assertTrue(diff.any { it.type == DiffLineType.ADDED && it.content == "x" })
    }

    @Test
    fun color_wcag_contrast_and_cidr_subnet() {
        val contrast = ColorDesignEngine.contrastRatio(RgbColor(0, 217, 255), RgbColor(8, 12, 20))
        assertTrue(contrast.passAaNormal)
        assertTrue(contrast.passAaaNormal)

        val subnet = NetworkDiagnosticsEngine.calculateIpv4Subnet("192.168.10.42/24")
        assertNull(subnet.error)
        assertEquals("192.168.10.0", subnet.networkAddress)
        assertEquals("192.168.10.255", subnet.broadcastAddress)
        assertEquals(254L, subnet.usableHostCount)
    }

    @Test
    fun project_detector_shields_env_and_redactor_strips_secrets() {
        val summary = ProjectDetectorEngine.detectFromFileNames(
            fileNames = listOf("package.json", ".env", ".env.production", ".env.example", "tsconfig.json"),
            packageJsonText = """{"scripts":{"dev":"vite","build":"vite build"},"dependencies":{"react":"18.3.0"}}"""
        )
        assertEquals("React JS", summary.detectedStack)
        assertEquals(2, summary.protectedEnvFilesFound)
        assertEquals(1, summary.dependencyCount)
        assertTrue(summary.detectedScripts.contains("npm run dev"))

        val redacted = ApexSecretRedactor.redact("Authorization: Bearer eyJhbGciOiJIUzI1NiJ9.eyJzdWIiOiIxIn0.abcdef123456 api_key=sk_live_999")
        assertFalse(redacted.contains("sk_live_999"))
        assertFalse(redacted.contains("abcdef123456"))
    }
}
