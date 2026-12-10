package com.example.devkit.ui

import android.app.Application
import android.net.Uri
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.devkit.core.data.DevKitRepository
import com.example.devkit.core.database.ProjectWorkspaceEntity
import com.example.devkit.core.database.SavedApiRequestEntity
import com.example.devkit.core.database.ScratchpadEntity
import com.example.devkit.core.database.SnippetEntity
import com.example.devkit.core.database.ToolFavoriteEntity
import com.example.devkit.core.database.ToolHistoryEntity
import com.example.devkit.core.datastore.DevKitUserSettings
import com.example.devkit.core.sdk.ApexDeviceInspector
import com.example.devkit.core.sdk.DeviceDevInfo
import com.example.devkit.core.security.VaultSecretMeta
import com.example.devkit.engine.ProjectDetectorEngine
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class DevKitViewModel(application: Application) : AndroidViewModel(application) {
    val repository = DevKitRepository(application.applicationContext)

    val settings: StateFlow<DevKitUserSettings> = repository.settingsFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), DevKitUserSettings())

    val favorites: StateFlow<List<ToolFavoriteEntity>> = repository.favoritesFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val recentHistory: StateFlow<List<ToolHistoryEntity>> = repository.historyFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val snippets: StateFlow<List<SnippetEntity>> = repository.snippetsFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val projects: StateFlow<List<ProjectWorkspaceEntity>> = repository.projectsFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val savedApiRequests: StateFlow<List<SavedApiRequestEntity>> = repository.savedApiRequestsFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val scratchpads: StateFlow<List<ScratchpadEntity>> = repository.scratchpadsFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    private val _vaultSecrets = MutableStateFlow<List<VaultSecretMeta>>(emptyList())
    val vaultSecrets: StateFlow<List<VaultSecretMeta>> = _vaultSecrets.asStateFlow()

    val deviceInfo: DeviceDevInfo = ApexDeviceInspector.inspect(application.applicationContext)

    init {
        viewModelScope.launch(Dispatchers.IO) {
            repository.ensureSeeded()
            refreshVault()
        }
    }

    fun refreshVault() {
        viewModelScope.launch(Dispatchers.IO) {
            _vaultSecrets.value = repository.vault.listMetadata()
        }
    }

    fun addVaultSecret(label: String, category: String, refKey: String, value: String, onDone: (Result<Unit>) -> Unit) {
        viewModelScope.launch(Dispatchers.IO) {
            val result = runCatching {
                repository.vault.putSecret(label, category, refKey, value)
                _vaultSecrets.value = repository.vault.listMetadata()
                repository.recordToolAction("credential_vault", "Secure Credential Vault", "Stored encrypted secret ref: $refKey")
            }
            onDone(result)
        }
    }

    fun deleteVaultSecret(id: String) {
        viewModelScope.launch(Dispatchers.IO) {
            repository.vault.deleteSecret(id)
            _vaultSecrets.value = repository.vault.listMetadata()
        }
    }

    fun readVaultSecret(id: String): String? = repository.vault.readSecretValue(id)

    fun completeOnboarding(profile: String, themeId: String, favoriteToolIds: List<String>) {
        viewModelScope.launch(Dispatchers.IO) {
            if (favoriteToolIds.isNotEmpty()) {
                repository.setFavorites(favoriteToolIds)
            }
            repository.preferences.completeOnboarding(profile, themeId)
        }
    }

    fun setTheme(themeId: String) {
        viewModelScope.launch { repository.preferences.setTheme(themeId) }
    }

    fun setDeveloperProfile(profile: String) {
        viewModelScope.launch { repository.preferences.setDeveloperProfile(profile) }
    }

    fun updateEditorPrefs(fontSize: Int, tabSize: Int, wordWrap: Boolean) {
        viewModelScope.launch { repository.preferences.updateEditorPrefs(fontSize, tabSize, wordWrap) }
    }

    fun updateDashboardVisibility(quickActions: Boolean, favorites: Boolean, history: Boolean, device: Boolean) {
        viewModelScope.launch {
            repository.preferences.updateDashboardVisibility(quickActions, favorites, history, device)
        }
    }

    fun resetOnboarding() {
        viewModelScope.launch { repository.preferences.resetOnboarding() }
    }

    fun toggleFavorite(toolId: String) {
        viewModelScope.launch(Dispatchers.IO) {
            val isFav = favorites.value.any { it.toolId == toolId }
            repository.toggleFavorite(toolId, isFav)
        }
    }

    fun logToolUsage(toolId: String, toolName: String, summary: String) {
        viewModelScope.launch(Dispatchers.IO) {
            repository.recordToolAction(toolId, toolName, summary)
        }
    }

    fun clearHistory() {
        viewModelScope.launch(Dispatchers.IO) { repository.clearHistory() }
    }

    fun saveSnippet(snippet: SnippetEntity) {
        viewModelScope.launch(Dispatchers.IO) {
            repository.saveSnippet(snippet.copy(updatedAtMs = System.currentTimeMillis()))
            repository.recordToolAction("snippet_manager", "Code Snippet Manager", "Saved snippet: ${snippet.title}")
        }
    }

    fun deleteSnippet(id: Long) {
        viewModelScope.launch(Dispatchers.IO) { repository.deleteSnippet(id) }
    }

    fun saveScratchpad(pad: ScratchpadEntity) {
        viewModelScope.launch(Dispatchers.IO) {
            repository.saveScratchpad(pad.copy(updatedAtMs = System.currentTimeMillis()))
        }
    }

    fun deleteScratchpad(id: Long) {
        viewModelScope.launch(Dispatchers.IO) { repository.deleteScratchpad(id) }
    }

    fun saveApiRequest(req: SavedApiRequestEntity) {
        viewModelScope.launch(Dispatchers.IO) {
            repository.saveApiRequest(req.copy(updatedAtMs = System.currentTimeMillis()))
        }
    }

    fun deleteApiRequest(id: Long) {
        viewModelScope.launch(Dispatchers.IO) { repository.deleteApiRequest(id) }
    }

    fun createProjectWorkspace(name: String, description: String, stack: String) {
        viewModelScope.launch(Dispatchers.IO) {
            repository.saveProject(
                ProjectWorkspaceEntity(
                    name = name.trim(),
                    description = description.trim(),
                    stackType = stack
                )
            )
            repository.recordToolAction("projects", "Project Workspace", "Created workspace: $name")
        }
    }

    fun importSafProject(uri: Uri) {
        viewModelScope.launch(Dispatchers.IO) {
            val summary = ProjectDetectorEngine.inspectSafDirectory(getApplication(), uri)
            val displayName = uri.lastPathSegment?.substringAfterLast(':')?.substringAfterLast('/') ?: "SAF Project"
            val envNote = if (summary.protectedEnvFilesFound > 0) {
                " · ${summary.protectedEnvFilesFound} .env file(s) shielded"
            } else ""
            repository.saveProject(
                ProjectWorkspaceEntity(
                    name = displayName,
                    description = "Authorized via Storage Access Framework$envNote",
                    stackType = summary.detectedStack,
                    directoryUri = uri.toString(),
                    detectedFilesSummary = summary.manifestFiles.joinToString(", "),
                    scriptsSummary = summary.detectedScripts.joinToString(" • "),
                    dependenciesCount = summary.dependencyCount
                )
            )
            repository.recordToolAction("projects", "Project Detection", "Detected ${summary.detectedStack} in $displayName")
        }
    }

    fun deleteProject(id: Long) {
        viewModelScope.launch(Dispatchers.IO) { repository.deleteProject(id) }
    }
}
