package com.example.devkit.engine

import java.util.regex.Pattern

data class RegexFlags(
    val global: Boolean = true,
    val ignoreCase: Boolean = false,
    val multiline: Boolean = false,
    val dotAll: Boolean = false
)

data class RegexMatchItem(
    val index: Int,
    val start: Int,
    val end: Int,
    val value: String,
    val groups: List<String>
)

data class RegexEvaluationResult(
    val matches: List<RegexMatchItem>,
    val replacedText: String? = null,
    val executionTimeMs: Long = 0,
    val timedOut: Boolean = false,
    val errorMessage: String? = null
)

data class RegexLibraryPreset(
    val name: String,
    val pattern: String,
    val sampleInput: String,
    val note: String
)

/**
 * Interruptible CharSequence that enforces a strict wall-clock deadline
 * to prevent catastrophic backtracking (ReDoS) from freezing the UI/worker thread.
 */
private class BoundedTimeoutCharSequence(
    private val delegate: CharSequence,
    private val deadlineNanos: Long
) : CharSequence {
    private var stepCounter = 0

    override val length: Int get() = delegate.length

    override fun get(index: Int): Char {
        if ((++stepCounter and 0xFF) == 0 && System.nanoTime() > deadlineNanos) {
            throw RegexTimeoutException("Regex execution exceeded safety timeout (ReDoS protection).")
        }
        return delegate[index]
    }

    override fun subSequence(startIndex: Int, endIndex: Int): CharSequence =
        BoundedTimeoutCharSequence(delegate.subSequence(startIndex, endIndex), deadlineNanos)

    override fun toString(): String = delegate.toString()
}

class RegexTimeoutException(message: String) : RuntimeException(message)

object RegexEngine {
    const val ENGINE_DESCRIPTION =
        "Engine: java.util.regex (JVM/Android). Format matching validates syntax only — not identity, registration, or ownership."

    val libraryPresets: List<RegexLibraryPreset> = listOf(
        RegexLibraryPreset(
            "Email Address",
            "[A-Za-z0-9._%+-]+@[A-Za-z0-9.-]+\\.[A-Za-z]{2,}",
            "Contact dev@apexvision.example or ops+alerts@corp.test",
            "RFC-practical email syntax check."
        ),
        RegexLibraryPreset(
            "Indian PIN Code",
            "\\b[1-9][0-9]{5}\\b",
            "Offices: 560001, 400051, invalid 012345",
            "6-digit postal format (does not verify postal office existence)."
        ),
        RegexLibraryPreset(
            "PAN Format (IN)",
            "\\b[A-Z]{5}[0-9]{4}[A-Z]\\b",
            "Synthetic sample: ABCDE1234F, invalid: 12345ABCD1",
            "Format check only — does not verify registration or identity."
        ),
        RegexLibraryPreset(
            "GSTIN Format (IN)",
            "\\b[0-9]{2}[A-Z]{5}[0-9]{4}[A-Z][1-9A-Z]Z[0-9A-Z]\\b",
            "Synthetic sample: 29ABCDE1234F1Z5",
            "Structural check only — excludes checksum & registry verification."
        ),
        RegexLibraryPreset(
            "IPv4 Address",
            "\\b(?:(?:25[0-5]|2[0-4]\\d|1\\d\\d|[1-9]?\\d)\\.){3}(?:25[0-5]|2[0-4]\\d|1\\d\\d|[1-9]?\\d)\\b",
            "Hosts: 192.168.1.42, 10.0.0.1, bad: 999.1.1.1",
            "Matches dotted-quad 0-255 octets."
        ),
        RegexLibraryPreset(
            "HTTP/HTTPS URL",
            "https?://[\\w.-]+(?::\\d+)?(?:/[\\w./?%&=-]*)?",
            "API: https://api.example.com:8443/v1/health?ok=true",
            "Captures standard web endpoints."
        ),
        RegexLibraryPreset(
            "ISO 8601 Date",
            "\\b(\\d{4})-(0[1-9]|1[0-2])-(0[1-9]|[12]\\d|3[01])\\b",
            "Release dates: 2026-12-10 and 2027-01-15",
            "Captures year, month, and day in groups 1..3."
        ),
        RegexLibraryPreset(
            "Log Error Line",
            "\\[(ERROR|WARN)\\]\\s+(\\d{2}:\\d{2}:\\d{2})\\s+(.+)",
            "[INFO] 10:01:02 Started\n[ERROR] 10:02:11 Connection refused\n[WARN] 10:03:00 Retry #1",
            "Extracts level, timestamp, and message."
        )
    )

    private val regexExecutor = java.util.concurrent.Executors.newCachedThreadPool { r ->
        Thread(r, "devkit-regex-worker").apply { isDaemon = true }
    }

    fun evaluate(
        patternText: String,
        input: String,
        flags: RegexFlags = RegexFlags(),
        replacement: String? = null,
        timeoutMs: Long = 500L,
        maxMatches: Int = 500
    ): RegexEvaluationResult {
        if (patternText.isEmpty()) {
            return RegexEvaluationResult(matches = emptyList(), replacedText = replacement?.let { input })
        }
        val startNs = System.nanoTime()
        val deadlineNs = startNs + timeoutMs * 1_000_000L

        val task = java.util.concurrent.Callable<RegexEvaluationResult> {
            var bitmask = 0
            if (flags.ignoreCase) bitmask = bitmask or Pattern.CASE_INSENSITIVE
            if (flags.multiline) bitmask = bitmask or Pattern.MULTILINE
            if (flags.dotAll) bitmask = bitmask or Pattern.DOTALL

            val compiled = Pattern.compile(patternText, bitmask)
            val bounded = BoundedTimeoutCharSequence(input, deadlineNs)
            val matcher = compiled.matcher(bounded)

            val matches = mutableListOf<RegexMatchItem>()
            var idx = 0
            while (matcher.find()) {
                if (Thread.currentThread().isInterrupted || System.nanoTime() > deadlineNs) {
                    throw RegexTimeoutException("Regex execution exceeded safety timeout (ReDoS protection).")
                }
                val groups = (1..matcher.groupCount()).map { g -> matcher.group(g) ?: "" }
                matches.add(
                    RegexMatchItem(
                        index = idx++,
                        start = matcher.start(),
                        end = matcher.end(),
                        value = matcher.group() ?: "",
                        groups = groups
                    )
                )
                if (!flags.global || matches.size >= maxMatches) break
                if (matcher.start() == matcher.end() && matcher.end() < input.length && matches.size >= 100) {
                    break
                }
            }

            val replaced = if (replacement != null) {
                val rMatcher = compiled.matcher(BoundedTimeoutCharSequence(input, System.nanoTime() + timeoutMs * 1_000_000L))
                if (flags.global) rMatcher.replaceAll(replacement) else rMatcher.replaceFirst(replacement)
            } else null

            val elapsedMs = (System.nanoTime() - startNs) / 1_000_000L
            RegexEvaluationResult(matches = matches, replacedText = replaced, executionTimeMs = elapsedMs)
        }

        val future = regexExecutor.submit(task)
        return try {
            future.get(timeoutMs, java.util.concurrent.TimeUnit.MILLISECONDS)
        } catch (_: java.util.concurrent.TimeoutException) {
            future.cancel(true)
            RegexEvaluationResult(
                matches = emptyList(),
                executionTimeMs = timeoutMs,
                timedOut = true,
                errorMessage = "Regex execution exceeded ${timeoutMs}ms safety timeout (ReDoS protection)."
            )
        } catch (execErr: java.util.concurrent.ExecutionException) {
            val cause = execErr.cause
            if (cause is RegexTimeoutException) {
                RegexEvaluationResult(
                    matches = emptyList(),
                    executionTimeMs = timeoutMs,
                    timedOut = true,
                    errorMessage = cause.message
                )
            } else {
                RegexEvaluationResult(
                    matches = emptyList(),
                    errorMessage = cause?.message ?: "Invalid regular expression"
                )
            }
        } catch (err: Exception) {
            RegexEvaluationResult(
                matches = emptyList(),
                errorMessage = err.message ?: "Invalid regular expression"
            )
        }
    }
}
