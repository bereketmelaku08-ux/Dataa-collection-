package com.example.ui.screens

import android.annotation.SuppressLint
import android.webkit.WebResourceRequest
import android.webkit.WebSettings
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.CloudOff
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material.icons.filled.TextDecrease
import androidx.compose.material.icons.filled.TextIncrease
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import com.example.data.local.OfflinePageEntity
import com.example.util.Formatters
import kotlinx.coroutines.launch
import java.io.File

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ReaderScreen(
    page: OfflinePageEntity?,
    fontSizeSp: Float,
    onBack: () -> Unit,
    onToggleFavorite: (Long) -> Unit,
    onAdjustFontSize: (Float) -> Unit,
    onMarkOpened: (Long) -> Unit,
    onOpenLinkedUrlOffline: suspend (String) -> Long?,
    onNavigateToPage: (Long) -> Unit,
    onLinkNotSavedOffline: () -> Unit
) {
    var showOriginalHtml by rememberSaveable { mutableStateOf(true) }
    val scope = rememberCoroutineScope()

    LaunchedEffect(page?.id) {
        page?.let { onMarkOpened(it.id) }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text(
                            text = page?.title ?: "ንባብ",
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            style = MaterialTheme.typography.titleMedium
                        )
                        if (page != null) {
                            Text(
                                text = "${page.domain} • ${Formatters.formatBytes(page.bytesSize)}",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                },
                navigationIcon = {
                    IconButton(
                        onClick = onBack,
                        modifier = Modifier.testTag("reader_back_button")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "ተመለስ"
                        )
                    }
                },
                actions = {
                    if (page != null) {
                        IconButton(
                            onClick = { onToggleFavorite(page.id) },
                            modifier = Modifier.testTag("reader_favorite_button")
                        ) {
                            Icon(
                                imageVector = if (page.isFavorite) Icons.Filled.Favorite else Icons.Filled.FavoriteBorder,
                                contentDescription = "የተወደደ",
                                tint = if (page.isFavorite) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            )
        }
    ) { innerPadding ->
        if (page == null) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding),
                contentAlignment = Alignment.Center
            ) {
                Text("ገጹ አልተገኘም")
            }
            return@Scaffold
        }

        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            Surface(
                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        FilterChip(
                            selected = showOriginalHtml,
                            onClick = { showOriginalHtml = true },
                            label = { Text("ኦሪጅናል ገጽ") },
                            modifier = Modifier.testTag("reader_html_mode_chip")
                        )
                        FilterChip(
                            selected = !showOriginalHtml,
                            onClick = { showOriginalHtml = false },
                            label = { Text("ንጹህ ንባብ") },
                            modifier = Modifier.testTag("reader_clean_mode_chip")
                        )
                    }

                    if (!showOriginalHtml) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            IconButton(
                                onClick = { onAdjustFontSize(-1.5f) },
                                modifier = Modifier
                                    .size(48.dp)
                                    .testTag("font_decrease_button")
                            ) {
                                Icon(Icons.Filled.TextDecrease, contentDescription = "ፊደል አሳንስ")
                            }
                            IconButton(
                                onClick = { onAdjustFontSize(1.5f) },
                                modifier = Modifier
                                    .size(48.dp)
                                    .testTag("font_increase_button")
                            ) {
                                Icon(Icons.Filled.TextIncrease, contentDescription = "ፊደል አሳድግ")
                            }
                        }
                    }
                }
            }

            if (showOriginalHtml) {
                OfflineHtmlWebView(
                    localHtmlPath = page.localHtmlPath,
                    baseUrl = page.url,
                    onLinkClicked = { clickedUrl ->
                        scope.launch {
                            val savedId = onOpenLinkedUrlOffline(clickedUrl)
                            if (savedId != null) {
                                onNavigateToPage(savedId)
                            } else {
                                onLinkNotSavedOffline()
                            }
                        }
                    },
                    modifier = Modifier.fillMaxSize()
                )
            } else {
                CleanOfflineReaderBody(
                    page = page,
                    fontSizeSp = fontSizeSp,
                    modifier = Modifier.fillMaxSize()
                )
            }
        }
    }
}

@Composable
private fun CleanOfflineReaderBody(
    page: OfflinePageEntity,
    fontSizeSp: Float,
    modifier: Modifier = Modifier
) {
    val paragraphs = remember(page.plainText) {
        page.plainText.split("\n\n").filter { it.isNotBlank() }
    }

    Box(
        modifier = modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 680.dp)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Surface(
                color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.7f),
                shape = RoundedCornerShape(8.dp)
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Filled.CloudOff,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onPrimaryContainer,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = "ያለ ኢንተርኔት ከተከማቸ ማህደር እየተነበበ ነው",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onPrimaryContainer
                    )
                }
            }

            Text(
                text = page.title,
                style = MaterialTheme.typography.headlineMedium,
                color = MaterialTheme.colorScheme.onBackground
            )

            Text(
                text = page.url,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.primary
            )

            Spacer(modifier = Modifier.height(4.dp))

            paragraphs.forEach { block ->
                when {
                    block.startsWith("## ") -> {
                        Text(
                            text = block.removePrefix("## "),
                            style = MaterialTheme.typography.titleLarge.copy(
                                fontSize = (fontSizeSp + 3f).sp,
                                lineHeight = (fontSizeSp + 10f).sp,
                                fontWeight = FontWeight.Bold
                            ),
                            color = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.padding(top = 8.dp)
                        )
                    }
                    block.startsWith("### ") -> {
                        Text(
                            text = block.removePrefix("### "),
                            style = MaterialTheme.typography.titleMedium.copy(
                                fontSize = (fontSizeSp + 1.5f).sp,
                                lineHeight = (fontSizeSp + 8f).sp
                            ),
                            color = MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.padding(top = 4.dp)
                        )
                    }
                    else -> {
                        Text(
                            text = block,
                            style = MaterialTheme.typography.bodyLarge.copy(
                                fontSize = fontSizeSp.sp,
                                lineHeight = (fontSizeSp * 1.55f).sp
                            ),
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(28.dp))
        }
    }
}

@SuppressLint("SetJavaScriptEnabled")
@Composable
private fun OfflineHtmlWebView(
    localHtmlPath: String,
    baseUrl: String,
    onLinkClicked: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val htmlContent = remember(localHtmlPath) {
        runCatching {
            File(localHtmlPath).readText(Charsets.UTF_8)
        }.getOrElse {
            "<html><body><h3>የተከማቸ ፋይል ማንበብ አልተቻለም</h3></body></html>"
        }
    }

    AndroidView(
        modifier = modifier,
        factory = { context ->
            WebView(context).apply {
                settings.apply {
                    javaScriptEnabled = false
                    blockNetworkLoads = true
                    loadsImagesAutomatically = true
                    cacheMode = WebSettings.LOAD_CACHE_ONLY
                    builtInZoomControls = true
                    displayZoomControls = false
                }
                webViewClient = object : WebViewClient() {
                    override fun shouldOverrideUrlLoading(
                        view: WebView?,
                        request: WebResourceRequest?
                    ): Boolean {
                        val target = request?.url?.toString()
                        if (!target.isNullOrBlank()) {
                            onLinkClicked(target)
                        }
                        return true
                    }
                }
                loadDataWithBaseURL(baseUrl, htmlContent, "text/html", "UTF-8", null)
            }
        },
        update = { webView ->
            webView.loadDataWithBaseURL(baseUrl, htmlContent, "text/html", "UTF-8", null)
        }
    )
}
