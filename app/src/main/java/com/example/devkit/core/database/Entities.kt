package com.example.devkit.core.database

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(
    tableName = "snippets",
    indices = [Index(value = ["language"]), Index(value = ["isFavorite"])]
)
data class SnippetEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val title: String,
    val language: String,
    val description: String,
    val code: String,
    val tags: String = "",
    val folder: String = "General",
    val isFavorite: Boolean = false,
    val updatedAtMs: Long = System.currentTimeMillis()
)

@Entity(
    tableName = "tool_history",
    indices = [Index(value = ["toolId"]), Index(value = ["executedAtMs"])]
)
data class ToolHistoryEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val toolId: String,
    val toolName: String,
    val actionSummary: String,
    val executedAtMs: Long = System.currentTimeMillis()
)

@Entity(tableName = "tool_favorites")
data class ToolFavoriteEntity(
    @PrimaryKey val toolId: String,
    val sortOrder: Int = 0,
    val pinnedAtMs: Long = System.currentTimeMillis()
)

@Entity(
    tableName = "projects",
    indices = [Index(value = ["updatedAtMs"])]
)
data class ProjectWorkspaceEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val description: String,
    val stackType: String,
    val directoryUri: String? = null,
    val detectedFilesSummary: String = "",
    val scriptsSummary: String = "",
    val dependenciesCount: Int = 0,
    val updatedAtMs: Long = System.currentTimeMillis()
)

@Entity(
    tableName = "api_requests",
    indices = [Index(value = ["collectionName"]), Index(value = ["updatedAtMs"])]
)
data class SavedApiRequestEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val collectionName: String = "Default",
    val method: String = "GET",
    val url: String,
    val headersJson: String = "{}",
    val body: String = "",
    val authType: String = "NONE",
    val vaultSecretRef: String? = null,
    val updatedAtMs: Long = System.currentTimeMillis()
)

@Entity(
    tableName = "scratchpads",
    indices = [Index(value = ["updatedAtMs"])]
)
data class ScratchpadEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val title: String,
    val language: String = "JSON",
    val content: String = "",
    val isSensitive: Boolean = false,
    val updatedAtMs: Long = System.currentTimeMillis()
)
