package com.example.devkit.ui.screens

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
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Terminal
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.devkit.core.registry.ToolRegistry
import com.example.devkit.ui.components.DevCard
import com.example.devkit.ui.components.StatusPill
import com.example.ui.theme.DevKitThemes
import com.example.ui.theme.LocalDevKitTheme

private val developerProfiles = listOf(
    "Full-Stack Developer",
    "Android Developer",
    "React Native Developer",
    "Frontend Developer",
    "Backend Developer",
    "Database Developer",
    "DevOps Engineer",
    "Freelancer",
    "Custom"
)

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun OnboardingScreen(
    currentThemeId: String,
    onPreviewTheme: (String) -> Unit,
    onComplete: (profile: String, themeId: String, favorites: List<String>) -> Unit
) {
    val theme = LocalDevKitTheme.current
    var step by remember { mutableIntStateOf(0) }
    var selectedProfile by remember { mutableStateOf(developerProfiles.first()) }
    var selectedThemeId by remember { mutableStateOf(currentThemeId) }
    var selectedFavorites by remember {
        mutableStateOf(ToolRegistry.allTools.filter { it.defaultFavorite }.map { it.id }.toSet())
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    colors = listOf(
                        theme.background,
                        theme.surface,
                        theme.background
                    )
                )
            )
            .statusBarsPadding()
            .navigationBarsPadding()
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(20.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    Box(
                        modifier = Modifier
                            .size(40.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(theme.primaryAccent.copy(alpha = 0.16f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(Icons.Filled.Terminal, contentDescription = null, tint = theme.primaryAccent)
                    }
                    Column {
                        Text("Apex DevKit", style = MaterialTheme.typography.titleLarge, color = theme.textPrimary)
                        Text("Step ${step + 1} of 3 · No account required", style = MaterialTheme.typography.labelSmall, color = theme.textSecondary)
                    }
                }
                TextButton(
                    onClick = { onComplete(selectedProfile, selectedThemeId, selectedFavorites.toList()) },
                    modifier = Modifier.testTag("onboarding_skip_button")
                ) {
                    Text("Skip")
                }
            }

            Spacer(Modifier.height(16.dp))

            Column(
                modifier = Modifier
                    .weight(1f)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                when (step) {
                    0 -> {
                        Text(
                            "Portable Developer Workstation",
                            style = MaterialTheme.typography.displaySmall,
                            color = theme.textPrimary
                        )
                        Text(
                            "Offline-first native engines for JSON, JWT, Regex, Crypto, REST APIs, Code Editing, and TLS diagnostics — engineered with zero tracking and hardware-backed secret storage.",
                            style = MaterialTheme.typography.bodyLarge,
                            color = theme.textSecondary
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            StatusPill("100% Offline Core", theme.success)
                            StatusPill("Zero Ads", theme.primaryAccent)
                            StatusPill("AES-256-GCM Vault", theme.secondaryAccent)
                        }

                        DevCard {
                            Text("Select Developer Profile", style = MaterialTheme.typography.titleMedium, color = theme.textPrimary)
                            Spacer(Modifier.height(10.dp))
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                developerProfiles.forEach { prof ->
                                    FilterChip(
                                        selected = selectedProfile == prof,
                                        onClick = { selectedProfile = prof },
                                        label = { Text(prof) }
                                    )
                                }
                            }
                        }

                        DevCard(elevated = true) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                Icon(Icons.Filled.Lock, contentDescription = null, tint = theme.success)
                                Column {
                                    Text("Privacy & Security Guarantee", style = MaterialTheme.typography.titleSmall, color = theme.textPrimary)
                                    Text(
                                        "JWTs, hashes, regex, and JSON never leave your device. Secrets are encrypted with Android Keystore.",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = theme.textSecondary
                                    )
                                }
                            }
                        }
                    }

                    1 -> {
                        Text("Choose Workstation Theme", style = MaterialTheme.typography.headlineMedium, color = theme.textPrimary)
                        Text(
                            "All 15 developer palettes update live with JetBrains Mono & Inter typography.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = theme.textSecondary
                        )
                        DevKitThemes.all.forEach { t ->
                            val active = t.id == selectedThemeId
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = t.surface,
                                border = BorderStroke(if (active) 2.dp else 1.dp, if (active) t.primaryAccent else t.border),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable {
                                        selectedThemeId = t.id
                                        onPreviewTheme(t.id)
                                    }
                            ) {
                                Row(
                                    modifier = Modifier.padding(12.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Column {
                                        Text(t.name, style = MaterialTheme.typography.titleSmall, color = t.textPrimary, fontWeight = FontWeight.SemiBold)
                                        Text(if (t.isDark) "Dark Palette" else "Light Palette", style = MaterialTheme.typography.labelSmall, color = t.textSecondary)
                                    }
                                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                                        listOf(t.background, t.primaryAccent, t.secondaryAccent, t.success).forEach { c ->
                                            Box(
                                                modifier = Modifier
                                                    .size(18.dp)
                                                    .clip(CircleShape)
                                                    .background(c)
                                            )
                                        }
                                        if (active) {
                                            Icon(Icons.Filled.Check, contentDescription = "Selected", tint = t.primaryAccent)
                                        }
                                    }
                                }
                            }
                        }
                    }

                    else -> {
                        Text("Pin Your Favorite Tools", style = MaterialTheme.typography.headlineMedium, color = theme.textPrimary)
                        Text(
                            "Pinned tools appear right at the top of your developer dashboard.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = theme.textSecondary
                        )
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            ToolRegistry.allTools.forEach { tool ->
                                val pinned = tool.id in selectedFavorites
                                FilterChip(
                                    selected = pinned,
                                    onClick = {
                                        selectedFavorites = if (pinned) selectedFavorites - tool.id else selectedFavorites + tool.id
                                    },
                                    label = { Text(tool.shortName) }
                                )
                            }
                        }
                    }
                }
            }

            Spacer(Modifier.height(12.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                if (step > 0) {
                    OutlinedButton(
                        onClick = { step-- },
                        modifier = Modifier.weight(1f)
                    ) {
                        Text("Back")
                    }
                }
                Button(
                    onClick = {
                        if (step < 2) step++
                        else onComplete(selectedProfile, selectedThemeId, selectedFavorites.toList())
                    },
                    modifier = Modifier
                        .weight(1.4f)
                        .testTag("onboarding_next_button")
                ) {
                    Text(if (step < 2) "Continue" else "Launch Workstation")
                }
            }
        }
    }
}
