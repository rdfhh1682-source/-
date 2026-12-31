package com.example.util

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.print.PrintAttributes
import android.print.PrintManager
import android.webkit.WebResourceRequest
import android.webkit.WebView
import android.webkit.WebViewClient
import android.widget.Toast
import androidx.core.content.FileProvider
import com.example.data.findActivity
import java.io.File

data class ExportableDocument(
    val title: String,
    val author: String,
    val category: String,
    val abstractText: String = "",
    val body: String,
    val referencesText: String = "",
    val dateLabel: String = "",
)

fun copyToClipboard(context: Context, label: String, text: String) {
    val cb = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
    cb?.setPrimaryClip(ClipData.newPlainText(label, text))
    Toast.makeText(context, "تم النسخ إلى الحافظة", Toast.LENGTH_SHORT).show()
}

fun buildPlainTextExport(doc: ExportableDocument): String = buildString {
    appendLine("حُماة المنهج — وثيقة علمية موثّقة")
    appendLine("════════════════════════════════════")
    appendLine("العنوان: ${doc.title}")
    if (doc.author.isNotBlank()) appendLine("الباحث / المؤلف: ${doc.author}")
    if (doc.category.isNotBlank()) appendLine("التصنيف: ${doc.category}")
    if (doc.dateLabel.isNotBlank()) appendLine("التاريخ: ${doc.dateLabel}")
    appendLine()

    val headings = extractHeadings(doc.body)
    if (headings.isNotEmpty()) {
        appendLine("الفهرس:")
        headings.forEachIndexed { i, h -> appendLine("  ${i + 1}. $h") }
        appendLine()
    }
    if (doc.abstractText.isNotBlank()) {
        appendLine("الملخص:")
        appendLine(doc.abstractText.trim())
        appendLine()
    }
    appendLine("المتن:")
    appendLine(doc.body.trim())
    if (doc.referencesText.isNotBlank()) {
        appendLine()
        appendLine("────────────────────────────────────")
        appendLine("المصادر والحواشي:")
        appendLine(doc.referencesText.trim())
    }
}

fun buildRtlHtmlDocument(doc: ExportableDocument): String {
    fun escape(s: String): String = s
        .replace("&", "&amp;")
        .replace("<", "&lt;")
        .replace(">", "&gt;")
        .replace("\"", "&quot;")

    val headings = extractHeadings(doc.body)
    val tocHtml = if (headings.isNotEmpty()) {
        buildString {
            append("<div class='toc'><h3>فهرس المحتويات</h3><ol>")
            headings.forEach { append("<li>${escape(it)}</li>") }
            append("</ol></div>")
        }
    } else ""

    val bodyHtml = doc.body.lines().joinToString("\n") { line ->
        val trimmed = line.trim()
        when {
            trimmed.isEmpty() -> "<br/>"
            trimmed.endsWith(":") && trimmed.length <= 70 -> "<h2>${escape(trimmed)}</h2>"
            else -> "<p>${escape(trimmed)}</p>"
        }
    }

    val refsHtml = if (doc.referencesText.isNotBlank()) {
        val items = doc.referencesText.lines()
            .filter { it.isNotBlank() }
            .joinToString("") { "<li>${escape(it.trim())}</li>" }
        "<div class='refs'><h3>المصادر والحواشي</h3><ol>$items</ol></div>"
    } else ""

    return """
        <!DOCTYPE html>
        <html dir="rtl" lang="ar">
        <head>
          <meta charset="utf-8" />
          <title>${escape(doc.title)}</title>
          <style>
            body {
              font-family: "Noto Naskh Arabic", "Droid Arabic Naskh", Georgia, serif;
              direction: rtl;
              text-align: right;
              color: #161A1D;
              line-height: 1.9;
              padding: 32px;
              font-size: 14pt;
            }
            .brand {
              color: #0B4F4A;
              font-size: 11pt;
              border-bottom: 2px solid #0B4F4A;
              padding-bottom: 8px;
              margin-bottom: 24px;
            }
            h1 { font-size: 22pt; color: #0B4F4A; margin-bottom: 8px; }
            .meta { color: #52606A; font-size: 11pt; margin-bottom: 20px; }
            .toc {
              background: #F4F7F7;
              border-right: 4px solid #0B4F4A;
              padding: 12px 20px;
              margin: 18px 0;
            }
            .toc h3, .refs h3 { color: #0B4F4A; margin-top: 0; font-size: 14pt; }
            h2 { font-size: 15pt; color: #10504F; margin-top: 20px; }
            p { margin: 8px 0; text-align: justify; }
            .abstract {
              background: #FAFAFB;
              border: 1px solid #D8DFE4;
              padding: 12px 16px;
              margin-bottom: 18px;
            }
            .refs {
              margin-top: 28px;
              padding-top: 14px;
              border-top: 1px solid #9AA5AE;
              font-size: 12pt;
            }
          </style>
        </head>
        <body>
          <div class="brand">منصة حُماة المنهج — توثيق علمي</div>
          <h1>${escape(doc.title)}</h1>
          <div class="meta">
            ${if (doc.author.isNotBlank()) "الباحث: ${escape(doc.author)} &nbsp;|&nbsp; " else ""}
            ${if (doc.category.isNotBlank()) "التصنيف: ${escape(doc.category)} &nbsp;|&nbsp; " else ""}
            ${if (doc.dateLabel.isNotBlank()) "التاريخ: ${escape(doc.dateLabel)}" else ""}
          </div>
          ${if (doc.abstractText.isNotBlank()) "<div class='abstract'><strong>الملخص:</strong><p>${escape(doc.abstractText)}</p></div>" else ""}
          $tocHtml
          $bodyHtml
          $refsHtml
        </body>
        </html>
    """.trimIndent()
}

private fun extractHeadings(body: String): List<String> =
    body.lines()
        .map { it.trim() }
        .filter { it.length in 3..65 && it.endsWith(":") }
        .map { it.removeSuffix(":").trim() }
        .distinct()
        .take(20)

fun printOrExportPdf(context: Context, doc: ExportableDocument) {
    val activity = context.findActivity() ?: run {
        Toast.makeText(context, "تعذّر فتح أداة الطباعة/PDF", Toast.LENGTH_SHORT).show()
        return
    }
    try {
        val webView = WebView(activity)
        webView.webViewClient = object : WebViewClient() {
            override fun shouldOverrideUrlLoading(view: WebView?, request: WebResourceRequest?): Boolean = false
            override fun onPageFinished(view: WebView?, url: String?) {
                val printManager = activity.getSystemService(Context.PRINT_SERVICE) as? PrintManager
                val jobName = "حُماة_المنهج_${doc.title.take(24)}"
                val adapter = webView.createPrintDocumentAdapter(jobName)
                printManager?.print(
                    jobName,
                    adapter,
                    PrintAttributes.Builder()
                        .setMediaSize(PrintAttributes.MediaSize.ISO_A4)
                        .build()
                )
            }
        }
        webView.loadDataWithBaseURL(null, buildRtlHtmlDocument(doc), "text/html", "utf-8", null)
    } catch (_: Exception) {
        Toast.makeText(context, "تعذّر تجهيز ملف PDF للطباعة", Toast.LENGTH_SHORT).show()
    }
}

fun shareTextExport(context: Context, doc: ExportableDocument) {
    val sendIntent = Intent(Intent.ACTION_SEND).apply {
        type = "text/plain"
        putExtra(Intent.EXTRA_SUBJECT, doc.title)
        putExtra(Intent.EXTRA_TEXT, buildPlainTextExport(doc))
    }
    context.startActivity(Intent.createChooser(sendIntent, "تصدير ومشاركة النص (TXT)"))
}

fun shareWordDocExport(context: Context, doc: ExportableDocument) {
    try {
        val html = buildRtlHtmlDocument(doc)
        val exportsDir = File(context.cacheDir, "exports").apply { mkdirs() }
        val safeName = doc.title.replace(Regex("[^\\p{L}\\p{N}_\\-]+"), "_").take(32).ifBlank { "document" }
        val file = File(exportsDir, "$safeName.doc")
        file.writeText(html, Charsets.UTF_8)
        val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
        val shareIntent = Intent(Intent.ACTION_SEND).apply {
            type = "application/msword"
            putExtra(Intent.EXTRA_STREAM, uri)
            putExtra(Intent.EXTRA_SUBJECT, doc.title)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        context.startActivity(Intent.createChooser(shareIntent, "تصدير بصيغة Word (.doc)"))
    } catch (_: Exception) {
        // Safe fallback to plain text sharing if FileProvider is unavailable
        shareTextExport(context, doc)
    }
}
