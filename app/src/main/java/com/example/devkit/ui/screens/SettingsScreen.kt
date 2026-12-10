package com.example.devkit.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.DeleteSweep
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.devkit.core.datastore.DevKitUserSettings
import com.example.devkit.core.sdk.ApexCoreRegistry
import com.example.devkit.core.sdk.SdkModuleStatus
import com.example.devkit.ui.components.DevCard
import com.example.devkit.ui.components.SectionHeader
import com.example.devkit.ui.components.StatusPill
import com.example.ui.theme.DevKitThemes
import com.example.ui.theme.LocalDevKitTheme

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SettingsScreen(
    settings: DevKitUserSettings,
    isHardwareKeystoreAvailable: Boolean,
    onSelectTheme: (String) -> Unit,
    onSelectProfile: (String) -> Unit,
    onUpdateEditorPrefs: (Int, Int, Boolean) -> Unit,
    onOpenVault: () -> Unit,
    onClearHistory: () -> Unit,
    onResetOnboarding: () -> Unit
) {
    val theme = LocalDevKitTheme.current
    val profiles = listOf(
        "Full-Stack Developer", "Android Developer", "React Native Developer",
        "Frontend Developer", "Backend Developer", "Database Developer", "DevOps Engineer", "Freelancer"
    )

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(theme.background),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item {
            Text("Workstation Settings", style = MaterialTheme.typography.headlineSmall, color = theme.textPrimary)
            Text("Themes, editor ergonomics, security vault & Apex SDK status", style = MaterialTheme.typography.bodySmall, color = theme.textSecondary)
        }

        // 15-Theme Gallery
        item {
            DevCard {
                SectionHeader("15 Professional Developer Themes", "Active: ${DevKitThemes.byId(settings.themeId).name}")
                Spacer(Modifier.height(10.dp))
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    DevKitThemes.all.forEach { t ->
                        val active = t.id == settings.themeId
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = t.surface,
                            border = BorderStroke(if (active) 2.dp else 1.dp, if (active) t.primaryAccent else t.border),
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { onSelectTheme(t.id) }
                                .testTag("theme_item_${t.id}")
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(t.name, style = MaterialTheme.typography.labelLarge, color = t.textPrimary)
                                Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                                    listOf(t.background, t.primaryAccent, t.secondaryAccent, t.success).forEach { c ->
                                        Box(modifier = Modifier.size(16.dp).clip(CircleShape).background(c))
                                    }
                                    if (active) Icon(Icons.Filled.Check, contentDescription = "Active", tint = t.primaryAccent, modifier = Modifier.size(18.dp))
                                }
                            }
                        }
                    }
                }
            }
        }

        // Developer Profile
        item {
            DevCard {
                SectionHeader("Developer Profile")
                Spacer(Modifier.height(8.dp))
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    profiles.forEach { p ->
                        FilterChip(
                            selected = settings.developerProfile == p,
                            onClick = { onSelectProfile(p) },
                            label = { Text(p) }
                        )
                    }
                }
            }
        }

        // Editor Ergonomics
        item {
            DevCard {
                SectionHeader("Code Editor Ergonomics", "JetBrains Mono font size & wrapping")
                Spacer(Modifier.height(8.dp))
                Text("Font Size: ${settings.editorFontSizeSp} sp", style = MaterialTheme.typography.labelLarge, color = theme.primaryAccent)
                Slider(
                    value = settings.editorFontSizeSp.toFloat(),
                    onValueChange = { onUpdateEditorPrefs(it.toInt(), settings.editorTabSize, settings.editorWordWrap) },
                    valueRange = 10f..20f,
                    steps = 9
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Word Wrap in Code Previews", style = MaterialTheme.typography.bodyMedium, color = theme.textPrimary)
                    Switch(
                        checked = settings.editorWordWrap,
                        onCheckedChange = { onUpdateEditorPrefs(settings.editorFontSizeSp, settings.editorTabSize, it) }
                    )
                }
            }
        }

        // Security & Privacy Controls
        item {
            DevCard {
                SectionHeader("Security & Privacy", "Android Keystore + zero-telemetry posture")
                Spacer(Modifier.height(8.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    StatusPill(
                        text = if (isHardwareKeystoreAvailable) "Android Keystore Active" else "Local AES-GCM Active",
                        color = theme.success
                    )
                    StatusPill("Cleartext Disabled", theme.primaryAccent)
                }
                Spacer(Modifier.height(10.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                    OutlinedButton(onClick = onOpenVault, modifier = Modifier.weight(1f)) {
                        Icon(Icons.Filled.Lock, contentDescription = null, modifier = Modifier.size(16.dp))
                        Text(" Secret Vault")
                    }
                    OutlinedButton(onClick = onClearHistory, modifier = Modifier.weight(1f)) {
                        Icon(Icons.Filled.DeleteSweep, contentDescription = null, modifier = Modifier.size(16.dp))
                        Text(" Clear History")
                    }
                }
            }
        }

        // Apex Core SDK Compatibility Matrix
        item {
            DevCard(elevated = true) {
                SectionHeader("Apex Core SDK Modules", "Adapter readiness & migration tracking")
                Spacer(Modifier.height(8.dp))
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    ApexCoreRegistry.sdkModules.forEach { mod ->
                        val color = when (mod.status) {
                            SdkModuleStatus.SDK_NATIVE -> theme.success
                            SdkModuleStatus.ADAPTER_ACTIVE -> theme.primaryAccent
                            SdkModuleStatus.PLANNED -> theme.textSecondary
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(mod.moduleName, style = MaterialTheme.typography.labelMedium, color = theme.textPrimary, fontWeight = FontWeight.SemiBold)
                                Text(mod.notes, style = MaterialTheme.typography.bodySmall, color = theme.textSecondary)
                            }
                            StatusPill(mod.status.name.replace('_', ' '), color)
                        }
                    }
                }
                Spacer(Modifier.height(12.dp))
                OutlinedButton(onClick = onResetOnboarding, modifier = Modifier.fillMaxWidth()) {
                    Text("Replay First-Launch Onboarding")
                }
            }
        }
    }
}
