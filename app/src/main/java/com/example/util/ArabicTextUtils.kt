package com.example.util

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import com.google.firebase.Timestamp
import java.text.SimpleDateFormat
import java.util.Locale

private val ARABIC_DIACRITICS_REGEX = Regex("[\u0610-\u061A\u064B-\u065F\u0670\u06D6-\u06DC\u06DF-\u06E8\u06EA-\u06ED\u0640]")

fun normalizeArabic(text: String): String {
    if (text.isEmpty()) return ""
    val stripped = text.replace(ARABIC_DIACRITICS_REGEX, "")
    val sb = StringBuilder(stripped.length)
    for (ch in stripped) {
        sb.append(
            when (ch) {
                'أ', 'إ', 'آ', 'ٱ' -> 'ا'
                'ى' -> 'ي'
                'ة' -> 'ه'
                'ؤ' -> 'و'
                'ئ' -> 'ي'
                else -> ch.lowercaseChar()
            }
        )
    }
    return sb.toString()
}

fun countOccurrences(haystack: String, query: String): Int {
    val normQ = normalizeArabic(query.trim())
    if (normQ.isEmpty()) return 0
    val normH = normalizeArabic(haystack)
    var count = 0
    var idx = 0
    while (true) {
        val found = normH.indexOf(normQ, idx)
        if (found == -1) break
        count++
        idx = found + normQ.length
    }
    return count
}

fun buildSnippetWithContext(text: String, query: String, radius: Int = 90): String {
    val clean = text.replace('\n', ' ').trim()
    if (clean.isEmpty()) return ""
    val normQ = normalizeArabic(query.trim())
    if (normQ.isEmpty()) return clean.take(180)
    val normClean = normalizeArabic(clean)
    val matchIdx = normClean.indexOf(normQ)
    if (matchIdx == -1) return clean.take(180)
    val start = (matchIdx - radius).coerceAtLeast(0)
    val end = (matchIdx + normQ.length + radius).coerceAtMost(clean.length)
    val prefix = if (start > 0) "…" else ""
    val suffix = if (end < clean.length) "…" else ""
    return prefix + clean.substring(start, end) + suffix
}

fun highlightArabicMatches(
    text: String,
    query: String,
    highlightBg: Color,
    highlightText: Color,
): AnnotatedString {
    val q = normalizeArabic(query.trim())
    if (q.isEmpty() || text.isEmpty()) return AnnotatedString(text)

    // Map each original index to normalized string so diacritics stay intact while highlighting
    val origStarts = mutableListOf<Int>()
    val normBuilder = StringBuilder()
    for (i in text.indices) {
        val ch = text[i]
        val isDiacritic = ch.toString().matches(ARABIC_DIACRITICS_REGEX)
        if (!isDiacritic) {
            origStarts.add(i)
            normBuilder.append(
                when (ch) {
                    'أ', 'إ', 'آ', 'ٱ' -> 'ا'
                    'ى' -> 'ي'
                    'ة' -> 'ه'
                    'ؤ' -> 'و'
                    'ئ' -> 'ي'
                    else -> ch.lowercaseChar()
                }
            )
        }
    }
    val normStr = normBuilder.toString()

    return buildAnnotatedString {
        append(text)
        var searchIdx = 0
        while (true) {
            val found = normStr.indexOf(q, searchIdx)
            if (found == -1) break
            val startOrig = origStarts[found]
            val endNormIdx = found + q.length - 1
            var endOrig = origStarts[endNormIdx] + 1
            while (endOrig < text.length && text[endOrig].toString().matches(ARABIC_DIACRITICS_REGEX)) {
                endOrig++
            }
            addStyle(
                style = SpanStyle(
                    background = highlightBg,
                    color = highlightText,
                    fontWeight = FontWeight.Bold,
                ),
                start = startOrig,
                end = endOrig.coerceAtMost(text.length),
            )
            searchIdx = found + q.length
        }
    }
}

fun formatTimestampArabic(ts: Timestamp?): String {
    if (ts == null) return "قيد الحفظ…"
    return try {
        val sdf = SimpleDateFormat("yyyy/MM/dd – HH:mm", Locale("ar"))
        sdf.format(ts.toDate())
    } catch (_: Exception) {
        ""
    }
}

fun formatDateOnlyArabic(ts: Timestamp?): String {
    if (ts == null) return "الآن"
    return try {
        val sdf = SimpleDateFormat("yyyy/MM/dd", Locale("ar"))
        sdf.format(ts.toDate())
    } catch (_: Exception) {
        ""
    }
}

fun sanitizeFirestoreId(raw: String): String {
    val cleaned = raw.trim().uppercase(Locale.ROOT)
        .replace(Regex("[^A-Z0-9_\\-]"), "")
    return cleaned.take(64)
}

fun computeLineDiff(oldText: String, newText: String): List<DiffLine> {
    val oldLines = oldText.lines()
    val newLines = newText.lines()
    val maxLen = maxOf(oldLines.size, newLines.size)
    val result = mutableListOf<DiffLine>()
    for (i in 0 until maxLen) {
        val o = oldLines.getOrNull(i)
        val n = newLines.getOrNull(i)
        when {
            o == n && o != null -> result.add(DiffLine(DiffKind.UNCHANGED, o, i + 1))
            o != null && n == null -> result.add(DiffLine(DiffKind.REMOVED, o, i + 1))
            o == null && n != null -> result.add(DiffLine(DiffKind.ADDED, n, i + 1))
            o != null && n != null -> {
                result.add(DiffLine(DiffKind.REMOVED, o, i + 1))
                result.add(DiffLine(DiffKind.ADDED, n, i + 1))
            }
        }
    }
    return result
}

enum class DiffKind { UNCHANGED, ADDED, REMOVED }
data class DiffLine(val kind: DiffKind, val text: String, val lineNumber: Int)
