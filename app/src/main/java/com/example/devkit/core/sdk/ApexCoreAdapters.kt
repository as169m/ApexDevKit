package com.example.devkit.core.sdk

import android.app.ActivityManager
import android.content.Context
import android.os.Build
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.asSharedFlow

/**
 * Compatibility adapter layer for the Apex Core SDK.
 *
 * When Apex Core SDK modules are not bundled in this standalone build,
 * DevKit provides self-contained, zero-dependency adapters implementing
 * identical contracts so future SDK migration requires only swapping bindings.
 */
enum class SdkModuleStatus {
    ADAPTER_ACTIVE,
    SDK_NATIVE,
    PLANNED
}

data class ApexSdkModuleInfo(
    val moduleName: String,
    val status: SdkModuleStatus,
    val notes: String
)

data class ApexDevEvent(
    val eventName: String,
    val sourceToolId: String,
    val summary: String,
    val timestampMs: Long = System.currentTimeMillis()
)

data class ApexCapabilityContract(
    val capabilityId: String,
    val description: String,
    val requiresExplicitAuth: Boolean = true,
    val enabledByDefault: Boolean = false
)

object ApexSecretRedactor {
    private val secretPatterns = listOf(
        Regex("(?i)(bearer\\s+)[A-Za-z0-9\\-._~+/]+=*"),
        Regex("(?i)(authorization\\s*[:=]\\s*)[^\\s,;\"']+"),
        Regex("(?i)((?:api[_-]?key|secret|token|password|passwd|pwd|private[_-]?key)\\s*[:=]\\s*[\"']?)[^\\s,;\"'&]+"),
        Regex("eyJ[A-Za-z0-9_-]{8,}\\.[A-Za-z0-9_-]{8,}\\.[A-Za-z0-9_-]{6,}")
    )

    fun redact(input: String): String {
        var output = input
        secretPatterns.forEachIndexed { idx, regex ->
            output = if (idx == 3) {
                regex.replace(output, "[REDACTED_JWT]")
            } else {
                regex.replace(output) { match ->
                    val prefix = match.groupValues.getOrElse(1) { "" }
                    "${prefix}[REDACTED]"
                }
            }
        }
        return output
    }
}

class ApexEventBus {
    private val _events = MutableSharedFlow<ApexDevEvent>(extraBufferCapacity = 64)
    val events: SharedFlow<ApexDevEvent> = _events.asSharedFlow()

    fun publish(eventName: String, sourceToolId: String, summary: String) {
        _events.tryEmit(
            ApexDevEvent(
                eventName = eventName,
                sourceToolId = sourceToolId,
                summary = ApexSecretRedactor.redact(summary)
            )
        )
    }
}

object ApexCoreRegistry {
    val sdkModules: List<ApexSdkModuleInfo> = listOf(
        ApexSdkModuleInfo("apex-core-common", SdkModuleStatus.ADAPTER_ACTIVE, "Local Kotlin utilities & redaction"),
        ApexSdkModuleInfo("apex-core-designsystem", SdkModuleStatus.ADAPTER_ACTIVE, "15 DevKit M3 themes & JetBrains Mono"),
        ApexSdkModuleInfo("apex-core-security", SdkModuleStatus.ADAPTER_ACTIVE, "Android Keystore AES-256-GCM vault"),
        ApexSdkModuleInfo("apex-core-database", SdkModuleStatus.ADAPTER_ACTIVE, "Room SQLite local persistence"),
        ApexSdkModuleInfo("apex-core-networking", SdkModuleStatus.ADAPTER_ACTIVE, "OkHttp TLS-verified client"),
        ApexSdkModuleInfo("apex-core-eventbus", SdkModuleStatus.ADAPTER_ACTIVE, "In-process Kotlin SharedFlow bus"),
        ApexSdkModuleInfo("apex-core-ipc", SdkModuleStatus.PLANNED, "Requires installed Apex ecosystem apps"),
        ApexSdkModuleInfo("apex-core-ai", SdkModuleStatus.PLANNED, "Optional user-configured AI provider")
    )

    val capabilities: List<ApexCapabilityContract> = listOf(
        ApexCapabilityContract("devkit.json.transform", "Offline JSON formatting, validation & conversion", requiresExplicitAuth = false, enabledByDefault = true),
        ApexCapabilityContract("devkit.regex.evaluate", "Bounded offline regex evaluation", requiresExplicitAuth = false, enabledByDefault = true),
        ApexCapabilityContract("devkit.file.checksum", "SHA-256/512 digest computation", requiresExplicitAuth = false, enabledByDefault = true),
        ApexCapabilityContract("devkit.http.request", "Execute user-approved HTTP request", requiresExplicitAuth = true, enabledByDefault = false),
        ApexCapabilityContract("devkit.certificate.inspect", "Inspect remote TLS certificate chain", requiresExplicitAuth = true, enabledByDefault = false)
    )
}

data class DeviceDevInfo(
    val manufacturer: String,
    val model: String,
    val androidVersion: String,
    val sdkInt: Int,
    val primaryAbi: String,
    val cpuCores: Int,
    val availableMemoryMb: Long,
    val totalMemoryMb: Long
)

object ApexDeviceInspector {
    fun inspect(context: Context): DeviceDevInfo {
        val am = context.getSystemService(Context.ACTIVITY_SERVICE) as? ActivityManager
        val memInfo = ActivityManager.MemoryInfo()
        am?.getMemoryInfo(memInfo)
        val availMb = if (memInfo.availMem > 0) memInfo.availMem / (1024L * 1024L) else 0L
        val totalMb = if (memInfo.totalMem > 0) memInfo.totalMem / (1024L * 1024L) else 0L

        return DeviceDevInfo(
            manufacturer = Build.MANUFACTURER.replaceFirstChar { it.uppercase() },
            model = Build.MODEL,
            androidVersion = Build.VERSION.RELEASE ?: "Unknown",
            sdkInt = Build.VERSION.SDK_INT,
            primaryAbi = Build.SUPPORTED_ABIS.firstOrNull() ?: "unknown",
            cpuCores = Runtime.getRuntime().availableProcessors(),
            availableMemoryMb = availMb,
            totalMemoryMb = totalMb
        )
    }
}
