package com.example.devkit.core.data

import android.content.Context
import com.example.devkit.core.database.DevKitDatabase
import com.example.devkit.core.database.ProjectWorkspaceEntity
import com.example.devkit.core.database.SavedApiRequestEntity
import com.example.devkit.core.database.ScratchpadEntity
import com.example.devkit.core.database.SnippetEntity
import com.example.devkit.core.database.ToolFavoriteEntity
import com.example.devkit.core.database.ToolHistoryEntity
import com.example.devkit.core.datastore.DevKitPreferences
import com.example.devkit.core.registry.ToolRegistry
import com.example.devkit.core.sdk.ApexEventBus
import com.example.devkit.core.sdk.ApexSecretRedactor
import com.example.devkit.core.security.SecureVaultManager
import kotlinx.coroutines.flow.Flow

class DevKitRepository(
    context: Context,
    val database: DevKitDatabase = DevKitDatabase.getInstance(context),
    val preferences: DevKitPreferences = DevKitPreferences(context),
    val vault: SecureVaultManager = SecureVaultManager(context),
    val eventBus: ApexEventBus = ApexEventBus()
) {
    val snippetsFlow: Flow<List<SnippetEntity>> = database.snippetDao().observeAll()
    val historyFlow: Flow<List<ToolHistoryEntity>> = database.toolHistoryDao().observeRecent(35)
    val favoritesFlow: Flow<List<ToolFavoriteEntity>> = database.toolFavoriteDao().observeFavorites()
    val projectsFlow: Flow<List<ProjectWorkspaceEntity>> = database.projectWorkspaceDao().observeAll()
    val savedApiRequestsFlow: Flow<List<SavedApiRequestEntity>> = database.savedApiRequestDao().observeAll()
    val scratchpadsFlow: Flow<List<ScratchpadEntity>> = database.scratchpadDao().observeAll()
    val settingsFlow = preferences.settingsFlow

    suspend fun ensureSeeded() {
        if (database.toolFavoriteDao().count() == 0) {
            val defaults = ToolRegistry.allTools
                .filter { it.defaultFavorite }
                .mapIndexed { idx, tool -> ToolFavoriteEntity(toolId = tool.id, sortOrder = idx) }
            database.toolFavoriteDao().insertAll(defaults)
        }
        if (database.snippetDao().count() == 0) {
            database.snippetDao().insertAll(BuiltInSnippets.seedList)
        }
        if (database.scratchpadDao().count() == 0) {
            database.scratchpadDao().insert(
                ScratchpadEntity(
                    title = "scratchpad.kt",
                    language = "Kotlin",
                    content = """
                        // Apex DevKit Offline Scratchpad
                        data class ServiceHealth(
                            val service: String,
                            val latencyMs: Long,
                            val healthy: Boolean
                        )

                        fun evaluate(health: ServiceHealth): String =
                            if (health.healthy) "OK (${'$'}{health.latencyMs}ms)" else "DEGRADED"
                    """.trimIndent()
                )
            )
            database.scratchpadDao().insert(
                ScratchpadEntity(
                    title = "payload.json",
                    language = "JSON",
                    content = """
                        {
                          "workspace": "Apex DevKit",
                          "mode": "offline-first",
                          "engines": ["json", "jwt", "regex", "crypto", "api"]
                        }
                    """.trimIndent()
                )
            )
        }
        if (database.savedApiRequestDao().count() == 0) {
            database.savedApiRequestDao().insert(
                SavedApiRequestEntity(
                    name = "HTTPBin Get Inspection",
                    collectionName = "Diagnostics",
                    method = "GET",
                    url = "https://httpbin.org/get",
                    headersJson = """{"Accept":"application/json"}"""
                )
            )
        }
    }

    suspend fun recordToolAction(toolId: String, toolName: String, summary: String) {
        val clean = ApexSecretRedactor.redact(summary).take(140)
        database.toolHistoryDao().insert(
            ToolHistoryEntity(toolId = toolId, toolName = toolName, actionSummary = clean)
        )
        eventBus.publish("devkit.tool.executed", toolId, clean)
    }

    suspend fun toggleFavorite(toolId: String, currentlyFavorite: Boolean) {
        if (currentlyFavorite) {
            database.toolFavoriteDao().remove(toolId)
        } else {
            database.toolFavoriteDao().insert(ToolFavoriteEntity(toolId = toolId, sortOrder = 99))
        }
    }

    suspend fun setFavorites(toolIds: List<String>) {
        val current = ToolRegistry.allTools.map { it.id }
        current.forEach { database.toolFavoriteDao().remove(it) }
        database.toolFavoriteDao().insertAll(
            toolIds.mapIndexed { idx, id -> ToolFavoriteEntity(toolId = id, sortOrder = idx) }
        )
    }

    suspend fun saveSnippet(snippet: SnippetEntity): Long = database.snippetDao().insert(snippet)
    suspend fun deleteSnippet(id: Long) = database.snippetDao().deleteById(id)

    suspend fun saveProject(project: ProjectWorkspaceEntity): Long = database.projectWorkspaceDao().insert(project)
    suspend fun deleteProject(id: Long) = database.projectWorkspaceDao().deleteById(id)

    suspend fun saveApiRequest(req: SavedApiRequestEntity): Long = database.savedApiRequestDao().insert(req)
    suspend fun deleteApiRequest(id: Long) = database.savedApiRequestDao().deleteById(id)

    suspend fun saveScratchpad(pad: ScratchpadEntity): Long = database.scratchpadDao().insert(pad)
    suspend fun deleteScratchpad(id: Long) = database.scratchpadDao().deleteById(id)

    suspend fun clearHistory() = database.toolHistoryDao().clearAll()
}

object BuiltInSnippets {
    val seedList: List<SnippetEntity> = listOf(
        SnippetEntity(
            title = "PHP Procedural mysqli Prepared SELECT",
            language = "PHP",
            description = "Parameterized mysqli query preventing SQL injection with env-sourced credentials.",
            tags = "php,mysqli,mysql,security",
            folder = "PHP Toolkit",
            isFavorite = true,
            code = """
                <?php
                declare(strict_types=1);

                ${'$'}conn = mysqli_connect(
                    getenv('DB_HOST') ?: '127.0.0.1',
                    getenv('DB_USER') ?: '',
                    getenv('DB_PASS') ?: '',
                    '{{database_name}}'
                );
                mysqli_set_charset(${'$'}conn, 'utf8mb4');

                ${'$'}stmt = mysqli_prepare(${'$'}conn, 'SELECT id, email FROM {{table_name}} WHERE status = ? LIMIT ?');
                ${'$'}status = '{{status_value}}';
                ${'$'}limit = 25;
                mysqli_stmt_bind_param(${'$'}stmt, 'si', ${'$'}status, ${'$'}limit);
                mysqli_stmt_execute(${'$'}stmt);
                ${'$'}rows = mysqli_fetch_all(mysqli_stmt_get_result(${'$'}stmt), MYSQLI_ASSOC);

                header('Content-Type: application/json');
                echo json_encode(['data' => ${'$'}rows], JSON_THROW_ON_ERROR);
            """.trimIndent()
        ),
        SnippetEntity(
            title = "Kotlin Flow StateIn ViewModel",
            language = "Kotlin",
            description = "Lifecycle-aware StateFlow pattern for Jetpack Compose screens.",
            tags = "kotlin,android,compose,flow",
            folder = "Android Toolkit",
            isFavorite = true,
            code = """
                val {{state_name}}: StateFlow<List<{{item_type}}>> = repository.observeItems()
                    .stateIn(
                        scope = viewModelScope,
                        started = SharingStarted.WhileSubscribed(5_000),
                        initialValue = emptyList()
                    )
            """.trimIndent()
        ),
        SnippetEntity(
            title = "React TypeScript Custom Fetch Hook",
            language = "TypeScript",
            description = "AbortController-safe React hook for authenticated JSON endpoints.",
            tags = "react,typescript,hooks,api",
            folder = "React Toolkit",
            code = """
                export function use{{hook_name}}<T>(url: string) {
                  const [data, setData] = useState<T | null>(null);
                  const [error, setError] = useState<string | null>(null);

                  useEffect(() => {
                    const controller = new AbortController();
                    fetch(url, { signal: controller.signal })
                      .then((res) => (res.ok ? res.json() : Promise.reject(res.statusText)))
                      .then(setData)
                      .catch((err) => { if (err.name !== 'AbortError') setError(String(err)); });
                    return () => controller.abort();
                  }, [url]);

                  return { data, error };
                }
            """.trimIndent()
        ),
        SnippetEntity(
            title = "Python FastAPI Health & JSON Endpoint",
            language = "Python",
            description = "Typed FastAPI route with Pydantic validation and explicit status response.",
            tags = "python,fastapi,api,backend",
            folder = "Python Toolkit",
            code = """
                from fastapi import FastAPI
                from pydantic import BaseModel

                app = FastAPI(title="{{service_name}}")

                class HealthResponse(BaseModel):
                    status: str
                    version: str

                @app.get("/health", response_model=HealthResponse)
                async def health_check() -> HealthResponse:
                    return HealthResponse(status="ok", version="{{version}}")
            """.trimIndent()
        ),
        SnippetEntity(
            title = "SQL Window Function Ranking",
            language = "SQL",
            description = "Dialect-friendly DENSE_RANK partition query for analytics.",
            tags = "sql,window,analytics,postgres,mysql",
            folder = "Database",
            code = """
                SELECT
                    {{group_col}},
                    {{metric_col}},
                    DENSE_RANK() OVER (
                        PARTITION BY {{group_col}}
                        ORDER BY {{metric_col}} DESC
                    ) AS rank_in_group
                FROM {{table_name}}
                WHERE created_at >= '{{since_date}}';
            """.trimIndent()
        ),
        SnippetEntity(
            title = "Nginx TLS Reverse Proxy Block",
            language = "Nginx",
            description = "Hardened Nginx HTTPS reverse proxy with security headers.",
            tags = "nginx,devops,tls,proxy",
            folder = "DevOps",
            code = """
                server {
                    listen 443 ssl http2;
                    server_name {{domain_name}};

                    add_header X-Frame-Options "SAMEORIGIN" always;
                    add_header X-Content-Type-Options "nosniff" always;
                    add_header Referrer-Policy "strict-origin-when-cross-origin" always;

                    location / {
                        proxy_pass http://127.0.0.1:{{upstream_port}};
                        proxy_set_header Host ${'$'}host;
                        proxy_set_header X-Forwarded-Proto ${'$'}scheme;
                    }
                }
            """.trimIndent()
        )
    )
}
