package com.example.devkit.engine

import android.content.Context
import android.net.Uri
import android.provider.DocumentsContract
import org.json.JSONObject

data class ProjectDetectionSummary(
    val detectedStack: String,
    val manifestFiles: List<String>,
    val detectedScripts: List<String>,
    val dependencyCount: Int,
    val protectedEnvFilesFound: Int
)

/**
 * Inspects Storage Access Framework (SAF) directories or manifest file names
 * to identify technology stacks without executing any project scripts or reading secret .env values.
 */
object ProjectDetectorEngine {

    private val knownConfigFiles = setOf(
        "package.json", "app.json", "app.config.js", "eas.json", "tsconfig.json", "vite.config.js",
        "composer.json", "requirements.txt", "pyproject.toml", "manage.py",
        "build.gradle", "build.gradle.kts", "settings.gradle.kts", "AndroidManifest.xml",
        "Dockerfile", "docker-compose.yml", "README.md", ".gitignore", ".env.example"
    )

    fun detectFromFileNames(
        fileNames: List<String>,
        packageJsonText: String? = null,
        composerJsonText: String? = null
    ): ProjectDetectionSummary {
        val set = fileNames.toSet()
        val envProtectedCount = fileNames.count { name ->
            name == ".env" || (name.startsWith(".env.") && !name.endsWith(".example") && !name.endsWith(".sample"))
        }
        val manifests = fileNames.filter { it in knownConfigFiles }.sorted()

        val scripts = mutableListOf<String>()
        var depCount = 0

        if (!packageJsonText.isNullOrBlank()) {
            runCatching {
                val pkg = JSONObject(packageJsonText)
                pkg.optJSONObject("scripts")?.keys()?.forEachRemaining { scripts.add("npm run $it") }
                depCount += pkg.optJSONObject("dependencies")?.length() ?: 0
                depCount += pkg.optJSONObject("devDependencies")?.length() ?: 0
            }
        }
        if (!composerJsonText.isNullOrBlank()) {
            runCatching {
                val comp = JSONObject(composerJsonText)
                comp.optJSONObject("scripts")?.keys()?.forEachRemaining { scripts.add("composer $it") }
                depCount += comp.optJSONObject("require")?.length() ?: 0
            }
        }

        val stack = when {
            "eas.json" in set || "app.config.js" in set -> "Expo / React Native"
            "build.gradle.kts" in set || "build.gradle" in set || "AndroidManifest.xml" in set -> "Native Android / Kotlin"
            "composer.json" in set -> if (composerJsonText?.contains("laravel", ignoreCase = true) == true) "Laravel (PHP)" else "PHP"
            "manage.py" in set -> "Django (Python)"
            "pyproject.toml" in set || "requirements.txt" in set -> "Python"
            "package.json" in set -> when {
                packageJsonText?.contains("react-native") == true -> "React Native"
                packageJsonText?.contains("\"react\"") == true -> "React JS"
                packageJsonText?.contains("express") == true -> "Node.js / Express"
                else -> "Node.js / JavaScript"
            }
            "Dockerfile" in set || "docker-compose.yml" in set -> "Docker / DevOps"
            else -> "Custom Workspace"
        }

        return ProjectDetectionSummary(
            detectedStack = stack,
            manifestFiles = manifests,
            detectedScripts = scripts.take(12),
            dependencyCount = depCount,
            protectedEnvFilesFound = envProtectedCount
        )
    }

    fun inspectSafDirectory(context: Context, treeUri: Uri): ProjectDetectionSummary {
        val fileNames = mutableListOf<String>()
        var packageJson: String? = null
        var composerJson: String? = null

        runCatching {
            val docId = DocumentsContract.getTreeDocumentId(treeUri)
            val childrenUri = DocumentsContract.buildChildDocumentsUriUsingTree(treeUri, docId)
            val projection = arrayOf(
                DocumentsContract.Document.COLUMN_DOCUMENT_ID,
                DocumentsContract.Document.COLUMN_DISPLAY_NAME
            )
            context.contentResolver.query(childrenUri, projection, null, null, null)?.use { cursor ->
                val idIdx = cursor.getColumnIndex(DocumentsContract.Document.COLUMN_DOCUMENT_ID)
                val nameIdx = cursor.getColumnIndex(DocumentsContract.Document.COLUMN_DISPLAY_NAME)
                while (cursor.moveToNext() && fileNames.size < 200) {
                    val name = if (nameIdx >= 0) cursor.getString(nameIdx) else continue
                    val childId = if (idIdx >= 0) cursor.getString(idIdx) else continue
                    fileNames.add(name)
                    // Never read .env or credential files; only parse safe manifest files
                    if (name == "package.json" || name == "composer.json") {
                        val fileUri = DocumentsContract.buildDocumentUriUsingTree(treeUri, childId)
                        val text = runCatching {
                            context.contentResolver.openInputStream(fileUri)?.bufferedReader()?.use { r ->
                                val buf = CharArray(65536)
                                val read = r.read(buf)
                                if (read > 0) String(buf, 0, read) else ""
                            }
                        }.getOrNull()
                        if (name == "package.json") packageJson = text
                        if (name == "composer.json") composerJson = text
                    }
                }
            }
        }
        return detectFromFileNames(fileNames, packageJson, composerJson)
    }
}
