package com.example.devkit.engine

import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import java.util.TimeZone

data class TimestampConversion(
    val epochSeconds: Long,
    val epochMillis: Long,
    val isoUtc: String,
    val istFormatted: String,
    val localFormatted: String,
    val customZoneFormatted: String,
    val customZoneId: String
)

data class CronInspection(
    val isValid: Boolean,
    val summary: String,
    val nextOccurrences: List<String>,
    val error: String? = null
)

data class BaseConversionResult(
    val decimal: String,
    val hexadecimal: String,
    val binary: String,
    val octal: String,
    val error: String? = null
)

object TimestampNumberEngine {
    val commonZones = listOf("Asia/Kolkata", "UTC", "America/New_York", "Europe/London", "Asia/Tokyo", "America/Los_Angeles")

    private fun formatDate(epochMillis: Long, pattern: String, tzId: String): String {
        val sdf = SimpleDateFormat(pattern, Locale.US)
        sdf.timeZone = TimeZone.getTimeZone(tzId)
        return sdf.format(Date(epochMillis))
    }

    fun convertEpoch(input: String, customZone: String = "Asia/Kolkata"): Result<TimestampConversion> = runCatching {
        val cleaned = input.trim()
        val epochMillis = if (cleaned.matches(Regex("^-?\\d+$"))) {
            val num = cleaned.toLong()
            if (kotlin.math.abs(num) >= 100_000_000_000L) num else num * 1000L
        } else {
            parseIsoToMillis(cleaned)
        }

        val displayPattern = "yyyy-MM-dd HH:mm:ss z"
        TimestampConversion(
            epochSeconds = epochMillis / 1000L,
            epochMillis = epochMillis,
            isoUtc = formatDate(epochMillis, "yyyy-MM-dd'T'HH:mm:ss'Z'", "UTC"),
            istFormatted = formatDate(epochMillis, displayPattern, "Asia/Kolkata"),
            localFormatted = formatDate(epochMillis, displayPattern, TimeZone.getDefault().id),
            customZoneFormatted = formatDate(epochMillis, displayPattern, customZone),
            customZoneId = customZone
        )
    }

    private fun parseIsoToMillis(iso: String): Long {
        val normalized = iso.replace("Z", "+0000")
        val patterns = listOf(
            "yyyy-MM-dd'T'HH:mm:ss.SSSZ",
            "yyyy-MM-dd'T'HH:mm:ssZ",
            "yyyy-MM-dd'T'HH:mm:ss",
            "yyyy-MM-dd HH:mm:ss",
            "yyyy-MM-dd"
        )
        for (p in patterns) {
            runCatching {
                val sdf = SimpleDateFormat(p, Locale.US)
                sdf.timeZone = TimeZone.getTimeZone("UTC")
                sdf.parse(normalized)?.time
            }.getOrNull()?.let { return it }
        }
        throw IllegalArgumentException("Unrecognized timestamp or ISO-8601 date: $iso")
    }

    /**
     * Evaluates standard 5-field cron expressions: `min hour dom month dow`.
     */
    fun inspectCron(
        expression: String,
        zoneId: String = "Asia/Kolkata",
        count: Int = 5,
        fromEpochMillis: Long = System.currentTimeMillis()
    ): CronInspection {
        val parts = expression.trim().split(Regex("\\s+")).filter { it.isNotEmpty() }
        if (parts.size != 5) {
            return CronInspection(false, "", emptyList(), "Standard cron requires 5 fields: min hour dom month dow")
        }
        return runCatching {
            val mins = parseCronField(parts[0], 0, 59)
            val hours = parseCronField(parts[1], 0, 23)
            val doms = parseCronField(parts[2], 1, 31)
            val months = parseCronField(parts[3], 1, 12)
            val dows = parseCronField(parts[4], 0, 6)

            val tz = TimeZone.getTimeZone(zoneId)
            val sdf = SimpleDateFormat("yyyy-MM-dd HH:mm z", Locale.US).apply { timeZone = tz }
            val cal = Calendar.getInstance(tz).apply {
                timeInMillis = fromEpochMillis
                set(Calendar.SECOND, 0)
                set(Calendar.MILLISECOND, 0)
                add(Calendar.MINUTE, 1)
            }

            val results = mutableListOf<String>()
            val maxIterations = 60 * 24 * 366
            var steps = 0
            while (results.size < count && steps < maxIterations) {
                steps++
                val month1Based = cal.get(Calendar.MONTH) + 1
                if (month1Based !in months) {
                    cal.add(Calendar.MONTH, 1)
                    cal.set(Calendar.DAY_OF_MONTH, 1)
                    cal.set(Calendar.HOUR_OF_DAY, 0)
                    cal.set(Calendar.MINUTE, 0)
                    continue
                }
                val dom = cal.get(Calendar.DAY_OF_MONTH)
                val dowZeroSun = cal.get(Calendar.DAY_OF_WEEK) - 1 // Sunday=1 -> 0
                if (dom !in doms || dowZeroSun !in dows) {
                    cal.add(Calendar.DAY_OF_MONTH, 1)
                    cal.set(Calendar.HOUR_OF_DAY, 0)
                    cal.set(Calendar.MINUTE, 0)
                    continue
                }
                val hour = cal.get(Calendar.HOUR_OF_DAY)
                if (hour !in hours) {
                    cal.add(Calendar.HOUR_OF_DAY, 1)
                    cal.set(Calendar.MINUTE, 0)
                    continue
                }
                val minute = cal.get(Calendar.MINUTE)
                if (minute in mins) {
                    results.add(sdf.format(cal.time))
                }
                cal.add(Calendar.MINUTE, 1)
            }
            val summary = "Min(${parts[0]}) · Hr(${parts[1]}) · DoM(${parts[2]}) · Mon(${parts[3]}) · DoW(${parts[4]})"
            CronInspection(true, summary, results)
        }.getOrElse {
            CronInspection(false, "", emptyList(), it.message ?: "Invalid cron expression")
        }
    }

    private fun parseCronField(field: String, min: Int, max: Int): Set<Int> {
        val result = sortedSetOf<Int>()
        for (segment in field.split(",")) {
            val stepParts = segment.split("/")
            require(stepParts.size <= 2) { "Invalid step syntax: $segment" }
            val step = if (stepParts.size == 2) stepParts[1].toInt().also { require(it > 0) } else 1
            val rangeExpr = stepParts[0]
            when {
                rangeExpr == "*" -> {
                    for (v in min..max step step) result.add(v)
                }
                rangeExpr.contains("-") -> {
                    val bounds = rangeExpr.split("-")
                    require(bounds.size == 2) { "Invalid range: $rangeExpr" }
                    val start = bounds[0].toInt()
                    val end = bounds[1].toInt()
                    require(start in min..max && end in min..max && start <= end) {
                        "Range $rangeExpr outside $min..$max"
                    }
                    for (v in start..end step step) result.add(v)
                }
                else -> {
                    val single = rangeExpr.toInt()
                    val normalized = if (max == 6 && single == 7) 0 else single
                    require(normalized in min..max) { "Value $single outside $min..$max" }
                    result.add(normalized)
                }
            }
        }
        return result
    }

    fun convertBase(value: String, sourceRadix: Int): BaseConversionResult {
        val cleaned = value.trim().replace("_", "").replace(" ", "")
            .removePrefix("0x").removePrefix("0X")
            .removePrefix("0b").removePrefix("0B")
        if (cleaned.isEmpty()) return BaseConversionResult("0", "0", "0", "0")
        return runCatching {
            val parsed = cleaned.toLong(sourceRadix)
            BaseConversionResult(
                decimal = parsed.toString(10),
                hexadecimal = "0x${parsed.toString(16).uppercase()}",
                binary = parsed.toString(2),
                octal = "0o${parsed.toString(8)}"
            )
        }.getOrElse {
            BaseConversionResult("", "", "", "", "Invalid base-$sourceRadix integer")
        }
    }

    fun formatByteSizes(bytes: Long): List<Pair<String, String>> {
        val b = bytes.coerceAtLeast(0).toDouble()
        return listOf(
            "Bytes (B)" to "${bytes.coerceAtLeast(0)} B",
            "KiB (1024)" to "%.3f KiB".format(Locale.US, b / 1024.0),
            "MiB (1024²)" to "%.4f MiB".format(Locale.US, b / (1024.0 * 1024.0)),
            "GiB (1024³)" to "%.5f GiB".format(Locale.US, b / (1024.0 * 1024.0 * 1024.0)),
            "MB (1000²)" to "%.4f MB".format(Locale.US, b / 1_000_000.0),
            "@ 100 Mbps" to "%.2f sec".format(Locale.US, (b * 8.0) / 100_000_000.0)
        )
    }
}
