package com.example.data.network

import android.content.Context
import android.net.Uri
import android.util.Base64
import androidx.core.text.HtmlCompat
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.HttpUrl.Companion.toHttpUrlOrNull
import okhttp3.OkHttpClient
import okhttp3.Request
import java.io.File
import java.net.URI
import java.security.MessageDigest
import java.util.concurrent.TimeUnit

data class CollectedPageData(
    val url: String,
    val title: String,
    val domain: String,
    val category: String,
    val summary: String,
    val plainText: String,
    val localHtmlPath: String,
    val bytesSize: Long,
    val discoveredLinks: List<String> = emptyList()
)

class WebPageCollector(private val context: Context) {

    private val client: OkHttpClient = OkHttpClient.Builder()
        .connectTimeout(15, TimeUnit.SECONDS)
        .readTimeout(25, TimeUnit.SECONDS)
        .followRedirects(true)
        .followSslRedirects(true)
        .build()

    private val imageClient: OkHttpClient = client.newBuilder()
        .connectTimeout(6, TimeUnit.SECONDS)
        .readTimeout(8, TimeUnit.SECONDS)
        .build()

    private val pagesDir: File by lazy {
        File(context.filesDir, "offline_pages").apply {
            if (!exists()) mkdirs()
        }
    }

    suspend fun collectUrl(
        rawUrl: String,
        fallbackLabel: String? = null,
        category: String = StarterPacks.CATEGORY_WEB,
        discoverSubLinks: Boolean = false
    ): Result<CollectedPageData> = withContext(Dispatchers.IO) {
        runCatching {
            val normalizedUrl = normalizeUrl(rawUrl)
            val request = Request.Builder()
                .url(normalizedUrl)
                .header(
                    "User-Agent",
                    "Mozilla/5.0 (Linux; Android 14) AppleWebKit/537.36 (KHTML, like Gecko) DataSebsabi/1.0"
                )
                .header("Accept", "text/html,application/xhtml+xml,application/xml;q=0.9,*/*;q=0.8")
                .header("Accept-Language", "am,en-US;q=0.9,en;q=0.8")
                .build()

            client.newCall(request).execute().use { response ->
                if (!response.isSuccessful) {
                    error("HTTP ${response.code}: ${response.message}")
                }
                val bodyBytes = response.body?.bytes()
                    ?: error("Empty response body")
                val finalUrl = response.request.url.toString()
                val htmlString = bodyBytes.toString(Charsets.UTF_8)

                val domain = runCatching { Uri.parse(finalUrl).host ?: "" }
                    .getOrDefault("")
                    .removePrefix("www.")

                val title = extractTitle(htmlString)
                    ?: fallbackLabel
                    ?: domain.ifBlank { finalUrl }

                val plainText = extractReadableText(htmlString)
                val summary = extractMetaDescription(htmlString)
                    ?: plainText.lineSequence()
                        .firstOrNull { it.length > 40 }
                        ?.take(180)
                    ?: title

                val discoveredLinks = if (discoverSubLinks) {
                    extractSameDomainLinks(htmlString, finalUrl, maxLinks = 15)
                } else {
                    emptyList()
                }

                val htmlWithInlineImages = inlineTopImages(htmlString, finalUrl)
                val styledHtml = injectOfflineWrapper(htmlWithInlineImages, finalUrl)
                val savedBytes = styledHtml.toByteArray(Charsets.UTF_8)
                val fileName = "${sha256(finalUrl)}.html"
                val outFile = File(pagesDir, fileName)
                outFile.writeBytes(savedBytes)

                val measuredBytes = maxOf(bodyBytes.size.toLong(), savedBytes.size.toLong())

                CollectedPageData(
                    url = finalUrl,
                    title = title,
                    domain = domain.ifBlank { "web" },
                    category = category,
                    summary = summary,
                    plainText = plainText.ifBlank { summary },
                    localHtmlPath = outFile.absolutePath,
                    bytesSize = measuredBytes,
                    discoveredLinks = discoveredLinks
                )
            }
        }
    }

    fun deleteLocalFile(path: String) {
        runCatching {
            val file = File(path)
            if (file.exists()) file.delete()
        }
    }

    fun clearAllFiles() {
        runCatching {
            pagesDir.listFiles()?.forEach { it.delete() }
        }
    }

    private fun normalizeUrl(input: String): String {
        val trimmed = input.trim()
        val withScheme = if (
            trimmed.startsWith("http://", ignoreCase = true) ||
            trimmed.startsWith("https://", ignoreCase = true)
        ) {
            trimmed
        } else {
            "https://$trimmed"
        }
        return runCatching {
            val uri = URI(withScheme)
            uri.toASCIIString()
        }.getOrElse { withScheme }
    }

    private fun extractSameDomainLinks(html: String, baseUrl: String, maxLinks: Int): List<String> {
        val baseHttpUrl = baseUrl.toHttpUrlOrNull() ?: return emptyList()
        val baseHost = baseHttpUrl.host.removePrefix("www.")
        val hrefRegex = Regex(
            "<a[^>]+href=[\"']([^\"'#]+)[\"']",
            setOf(RegexOption.IGNORE_CASE)
        )
        val skipExtensions = listOf(
            ".png", ".jpg", ".jpeg", ".gif", ".webp", ".svg",
            ".css", ".js", ".pdf", ".zip", ".mp4", ".mp3", ".ico"
        )

        val collected = LinkedHashSet<String>()
        for (match in hrefRegex.findAll(html)) {
            if (collected.size >= maxLinks) break
            val rawHref = match.groupValues[1].trim()
            if (rawHref.isBlank() ||
                rawHref.startsWith("javascript:", ignoreCase = true) ||
                rawHref.startsWith("mailto:", ignoreCase = true) ||
                rawHref.startsWith("tel:", ignoreCase = true)
            ) {
                continue
            }
            val resolved = baseHttpUrl.resolve(rawHref) ?: continue
            if (resolved.scheme != "http" && resolved.scheme != "https") continue
            val host = resolved.host.removePrefix("www.")
            if (host != baseHost) continue
            val pathLower = resolved.encodedPath.lowercase()
            if (skipExtensions.any { pathLower.endsWith(it) }) continue
            val cleanUrl = resolved.newBuilder().fragment(null).build().toString()
            if (cleanUrl != baseUrl) {
                collected.add(cleanUrl)
            }
        }
        return collected.toList()
    }

    private fun inlineTopImages(html: String, baseUrl: String): String {
        val baseHttpUrl = baseUrl.toHttpUrlOrNull() ?: return html
        val imgRegex = Regex(
            "<img[^>]+src=[\"']([^\"']+)[\"'][^>]*>",
            setOf(RegexOption.IGNORE_CASE)
        )
        var updatedHtml = html
        var embeddedCount = 0
        val processedSrcs = HashSet<String>()

        for (match in imgRegex.findAll(html)) {
            if (embeddedCount >= 5) break
            val rawSrc = match.groupValues[1].trim()
            if (rawSrc.isBlank() || rawSrc.startsWith("data:") || !processedSrcs.add(rawSrc)) {
                continue
            }
            val resolved = baseHttpUrl.resolve(rawSrc) ?: continue
            val encodedDataUri = fetchImageAsDataUri(resolved.toString()) ?: continue
            updatedHtml = updatedHtml.replace(rawSrc, encodedDataUri)
            embeddedCount++
        }
        return updatedHtml
    }

    private fun fetchImageAsDataUri(imageUrl: String): String? {
        return runCatching {
            val req = Request.Builder()
                .url(imageUrl)
                .header("User-Agent", "DataSebsabiOfflineVault/1.0")
                .build()
            imageClient.newCall(req).execute().use { resp ->
                if (!resp.isSuccessful) return@use null
                val contentType = resp.header("Content-Type")?.substringBefore(";")?.trim()
                    ?: return@use null
                if (!contentType.startsWith("image/")) return@use null
                if (contentType.contains("svg")) return@use null
                val bytes = resp.body?.bytes() ?: return@use null
                if (bytes.isEmpty() || bytes.size > 250 * 1024) return@use null
                val b64 = Base64.encodeToString(bytes, Base64.NO_WRAP)
                "data:$contentType;base64,$b64"
            }
        }.getOrNull()
    }

    private fun extractTitle(html: String): String? {
        val match = Regex(
            "<title[^>]*>(.*?)</title>",
            setOf(RegexOption.IGNORE_CASE, RegexOption.DOT_MATCHES_ALL)
        ).find(html) ?: return null
        val decoded = HtmlCompat.fromHtml(match.groupValues[1], HtmlCompat.FROM_HTML_MODE_LEGACY)
            .toString()
            .replace(Regex("\\s+"), " ")
            .trim()
        return decoded
            .removeSuffix(" - ዊኪፒዲያ")
            .removeSuffix(" - Wikipedia")
            .trim()
            .takeIf { it.isNotBlank() }
    }

    private fun extractMetaDescription(html: String): String? {
        val match = Regex(
            "<meta[^>]*name=[\"']description[\"'][^>]*content=[\"'](.*?)[\"'][^>]*>",
            setOf(RegexOption.IGNORE_CASE, RegexOption.DOT_MATCHES_ALL)
        ).find(html) ?: return null
        return HtmlCompat.fromHtml(match.groupValues[1], HtmlCompat.FROM_HTML_MODE_LEGACY)
            .toString()
            .replace(Regex("\\s+"), " ")
            .trim()
            .take(200)
            .takeIf { it.isNotBlank() }
    }

    private fun extractReadableText(html: String): String {
        val cleaned = html
            .replace(Regex("<script[^>]*>.*?</script>", setOf(RegexOption.IGNORE_CASE, RegexOption.DOT_MATCHES_ALL)), " ")
            .replace(Regex("<style[^>]*>.*?</style>", setOf(RegexOption.IGNORE_CASE, RegexOption.DOT_MATCHES_ALL)), " ")
            .replace(Regex("<nav[^>]*>.*?</nav>", setOf(RegexOption.IGNORE_CASE, RegexOption.DOT_MATCHES_ALL)), " ")
            .replace(Regex("<footer[^>]*>.*?</footer>", setOf(RegexOption.IGNORE_CASE, RegexOption.DOT_MATCHES_ALL)), " ")
            .replace(Regex("<svg[^>]*>.*?</svg>", setOf(RegexOption.IGNORE_CASE, RegexOption.DOT_MATCHES_ALL)), " ")
            .replace(Regex("<noscript[^>]*>.*?</noscript>", setOf(RegexOption.IGNORE_CASE, RegexOption.DOT_MATCHES_ALL)), " ")

        val blockPattern = Regex(
            "<(h1|h2|h3|h4|p|li)[^>]*>(.*?)</\\1>",
            setOf(RegexOption.IGNORE_CASE, RegexOption.DOT_MATCHES_ALL)
        )
        val extractedBlocks = blockPattern.findAll(cleaned)
            .mapNotNull { match ->
                val tag = match.groupValues[1].lowercase()
                val inner = HtmlCompat.fromHtml(match.groupValues[2], HtmlCompat.FROM_HTML_MODE_LEGACY)
                    .toString()
                    .replace(Regex("\\[\\d+]"), "")
                    .replace(Regex("\\s+"), " ")
                    .trim()
                when {
                    inner.length < 18 && !tag.startsWith("h") -> null
                    inner.isBlank() -> null
                    tag == "h1" || tag == "h2" -> "\n## $inner\n"
                    tag == "h3" || tag == "h4" -> "\n### $inner"
                    tag == "li" -> "• $inner"
                    else -> inner
                }
            }
            .distinct()
            .take(160)
            .toList()

        if (extractedBlocks.isNotEmpty()) {
            return extractedBlocks.joinToString(separator = "\n\n").trim()
        }

        return HtmlCompat.fromHtml(cleaned, HtmlCompat.FROM_HTML_MODE_LEGACY)
            .toString()
            .replace(Regex("\\n{3,}"), "\n\n")
            .trim()
            .take(15_000)
    }

    private fun injectOfflineWrapper(rawHtml: String, baseUrl: String): String {
        val offlineHeadInjection = """
            <meta charset="UTF-8">
            <meta name="viewport" content="width=device-width, initial-scale=1.0">
            <base href="$baseUrl">
            <style>
              body {
                font-family: -apple-system, BlinkMacSystemFont, "Noto Sans Ethiopic", "Segoe UI", Roboto, sans-serif !important;
                line-height: 1.65 !important;
                padding: 16px !important;
                max-width: 780px !important;
                margin: 0 auto !important;
                color: #13201D !important;
                background: #F6FAF8 !important;
                word-wrap: break-word !important;
              }
              img, video, table { max-width: 100% !important; height: auto !important; border-radius: 8px; }
              nav, .mw-jump-link, .vector-header-container, .vector-column-start, .mw-editsection { display: none !important; }
              a { color: #0A6B5C !important; text-decoration: underline !important; }
            </style>
        """.trimIndent()

        return if (rawHtml.contains("<head>", ignoreCase = true)) {
            rawHtml.replaceFirst(
                Regex("<head>", RegexOption.IGNORE_CASE),
                "<head>\n$offlineHeadInjection"
            )
        } else {
            "<!DOCTYPE html><html><head>$offlineHeadInjection</head><body>$rawHtml</body></html>"
        }
    }

    private fun sha256(value: String): String {
        val digest = MessageDigest.getInstance("SHA-256").digest(value.toByteArray(Charsets.UTF_8))
        return digest.joinToString("") { "%02x".format(it) }.take(24)
    }
}
