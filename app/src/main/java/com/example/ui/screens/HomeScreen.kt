package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.MenuBook
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.CloudOff
import androidx.compose.material.icons.filled.ContentPaste
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Language
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.SignalCellularAlt
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material.icons.filled.Storage
import androidx.compose.material.icons.filled.WarningAmber
import androidx.compose.material.icons.filled.Wifi
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.InputChip
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.network.ConnectionType
import com.example.ui.VaultUiState
import com.example.ui.theme.StatusOffline
import com.example.ui.theme.StatusSuccess
import com.example.ui.theme.StatusWarning
import com.example.util.Formatters

@Composable
fun HomeScreen(
    uiState: VaultUiState,
    onStartCollecting: () -> Unit,
    onStopCollecting: () -> Unit,
    onCustomUrlChanged: (String) -> Unit,
    onAddUrlToQueue: () -> Unit,
    onRemoveQueuedUrl: (String) -> Unit,
    onToggleIncludeLinkedPages: (Boolean) -> Unit,
    onToggleOfflineDataMode: (Boolean) -> Unit,
    onOpenLibrary: () -> Unit,
    onShowClipboardEmpty: () -> Unit,
    modifier: Modifier = Modifier
) {
    var showHowItWorksDialog by rememberSaveable { mutableStateOf(false) }

    if (showHowItWorksDialog) {
        HowItWorksDialog(onDismiss = { showHowItWorksDialog = false })
    }

    Box(
        modifier = modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter
    ) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 600.dp),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            item {
                HeroVaultCard(
                    uiState = uiState,
                    onShowInfo = { showHowItWorksDialog = true }
                )
            }

            item {
                PasteAndCollectCard(
                    uiState = uiState,
                    onUrlChanged = onCustomUrlChanged,
                    onAddToQueue = onAddUrlToQueue,
                    onRemoveQueuedUrl = onRemoveQueuedUrl,
                    onToggleIncludeLinked = onToggleIncludeLinkedPages,
                    onStart = onStartCollecting,
                    onStop = onStopCollecting,
                    onShowClipboardEmpty = onShowClipboardEmpty
                )
            }

            item {
                OfflineDataModeCard(
                    isActive = uiState.offlineDataModeActive,
                    savedCount = uiState.totalSavedPages,
                    savedBytes = uiState.totalStoredBytes,
                    onToggle = onToggleOfflineDataMode,
                    onOpenLibrary = onOpenLibrary
                )
            }

            item {
                HonestCapabilityNoticeCard()
            }

            item {
                Spacer(modifier = Modifier.height(12.dp))
            }
        }
    }
}

@Composable
private fun HeroVaultCard(
    uiState: VaultUiState,
    onShowInfo: () -> Unit
) {
    val (netLabel, netColor, netIcon) = when (uiState.networkStatus.connectionType) {
        ConnectionType.WIFI -> Triple("ዋይፋይ ተገናኝቷል", StatusSuccess, Icons.Filled.Wifi)
        ConnectionType.ETHERNET -> Triple("ኔትወርክ ተገናኝቷል", StatusSuccess, Icons.Filled.Wifi)
        ConnectionType.CELLULAR -> Triple("ሞባይል ዳታ", StatusWarning, Icons.Filled.SignalCellularAlt)
        ConnectionType.OFFLINE -> Triple("ኢንተርኔት የለም (ኦፍላይን)", StatusOffline, Icons.Filled.CloudOff)
    }

    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.large,
        elevation = CardDefaults.cardElevation(defaultElevation = 4.dp)
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(198.dp)
        ) {
            Image(
                painter = painterResource(id = R.drawable.img_vault_hero_1795444072490),
                contentDescription = "የዳታ ሰብሳቢ ማከማቻ ባነር",
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.verticalGradient(
                            colors = listOf(
                                Color(0xCC072422),
                                Color(0xAA082C29),
                                Color(0xEB051B19)
                            )
                        )
                    )
            )

            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(18.dp),
                verticalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Surface(
                        color = netColor.copy(alpha = 0.22f),
                        shape = RoundedCornerShape(50),
                        border = androidx.compose.foundation.BorderStroke(1.dp, netColor.copy(alpha = 0.6f))
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(
                                imageVector = netIcon,
                                contentDescription = netLabel,
                                tint = Color.White,
                                modifier = Modifier.size(16.dp)
                            )
                            Text(
                                text = netLabel,
                                style = MaterialTheme.typography.labelMedium,
                                color = Color.White,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    }

                    IconButton(
                        onClick = onShowInfo,
                        modifier = Modifier
                            .size(48.dp)
                            .testTag("how_it_works_button")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Info,
                            contentDescription = "እንዴት ይሰራል?",
                            tint = Color.White
                        )
                    }
                }

                Column {
                    Text(
                        text = "በስልክዎ ውስጥ የተከማቸ ዳታ",
                        style = MaterialTheme.typography.bodyMedium,
                        color = Color(0xFFBFE7DF)
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Row(
                        verticalAlignment = Alignment.Bottom,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Text(
                            text = Formatters.formatBytes(uiState.totalStoredBytes),
                            style = MaterialTheme.typography.displaySmall,
                            color = Color.White,
                            fontWeight = FontWeight.Bold
                        )
                        Surface(
                            color = Color.White.copy(alpha = 0.14f),
                            shape = RoundedCornerShape(8.dp)
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(5.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.Storage,
                                    contentDescription = null,
                                    tint = Color(0xFFFFD480),
                                    modifier = Modifier.size(15.dp)
                                )
                                Text(
                                    text = "${uiState.totalSavedPages} ገጾች",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = Color(0xFFFFE7B8)
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun PasteAndCollectCard(
    uiState: VaultUiState,
    onUrlChanged: (String) -> Unit,
    onAddToQueue: () -> Unit,
    onRemoveQueuedUrl: (String) -> Unit,
    onToggleIncludeLinked: (Boolean) -> Unit,
    onStart: () -> Unit,
    onStop: () -> Unit,
    onShowClipboardEmpty: () -> Unit
) {
    val clipboardManager = LocalClipboardManager.current
    val keyboardController = LocalSoftwareKeyboardController.current
    val progress = uiState.progress

    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        shape = MaterialTheme.shapes.large,
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    imageVector = Icons.Filled.Language,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary
                )
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "ከጎግል ሊንክ ለጥፈው ይሰብስቡ",
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = "ሊንኩን ለጥፈው 'ጀምር' ይንኩ፤ ከጨረሰ በኋላ 'አቁም' ማለት ይችላሉ",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            OutlinedTextField(
                value = uiState.customUrlInput,
                onValueChange = onUrlChanged,
                placeholder = { Text("https://... ሊንኩን እዚህ ያስገቡ") },
                singleLine = true,
                enabled = !progress.isCollecting,
                keyboardOptions = KeyboardOptions(
                    keyboardType = KeyboardType.Uri,
                    imeAction = ImeAction.Done
                ),
                keyboardActions = KeyboardActions(
                    onDone = {
                        keyboardController?.hide()
                        onStart()
                    }
                ),
                trailingIcon = {
                    if (uiState.customUrlInput.isNotEmpty() && !progress.isCollecting) {
                        IconButton(onClick = { onUrlChanged("") }) {
                            Icon(Icons.Filled.Close, contentDescription = "አጽዳ")
                        }
                    }
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("custom_url_input"),
                shape = MaterialTheme.shapes.small
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedButton(
                    onClick = {
                        val pasted = clipboardManager.getText()?.text?.trim().orEmpty()
                        if (pasted.isNotBlank()) {
                            onUrlChanged(pasted)
                        } else {
                            onShowClipboardEmpty()
                        }
                    },
                    enabled = !progress.isCollecting,
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .testTag("paste_url_button"),
                    shape = MaterialTheme.shapes.small
                ) {
                    Icon(
                        imageVector = Icons.Filled.ContentPaste,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("ለጥፍ (Paste)")
                }

                FilledTonalButton(
                    onClick = {
                        keyboardController?.hide()
                        onAddToQueue()
                    },
                    enabled = !progress.isCollecting && uiState.customUrlInput.isNotBlank(),
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .testTag("add_to_queue_button"),
                    shape = MaterialTheme.shapes.small
                ) {
                    Icon(
                        imageVector = Icons.Filled.Add,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("ዝርዝር ጨምር")
                }
            }

            if (uiState.queuedUrls.isNotEmpty()) {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        text = "ለመውረድ የተዘጋጁ ሊንኮች (${uiState.queuedUrls.size})",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.primary
                    )
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        uiState.queuedUrls.forEach { url ->
                            InputChip(
                                selected = true,
                                onClick = { if (!progress.isCollecting) onRemoveQueuedUrl(url) },
                                label = {
                                    Text(
                                        text = url.removePrefix("https://").removePrefix("http://"),
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.widthIn(max = 220.dp)
                                    )
                                },
                                trailingIcon = {
                                    Icon(
                                        imageVector = Icons.Filled.Close,
                                        contentDescription = "አስወግድ",
                                        modifier = Modifier.size(16.dp)
                                    )
                                }
                            )
                        }
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
                    Text(
                        text = "ተያያዥ ገጾችንም አብሮ ሰብስብ",
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = "በሊንኩ ውስጥ ያሉ ተጨማሪ ገጾችንም (እስከ 20) አብሮ ያወርዳል",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Switch(
                    checked = uiState.includeLinkedPages,
                    onCheckedChange = onToggleIncludeLinked,
                    enabled = !progress.isCollecting,
                    modifier = Modifier.testTag("include_linked_pages_switch")
                )
            }

            if (progress.isCollecting) {
                val fraction = if (progress.totalCount > 0) {
                    progress.completedCount.toFloat() / progress.totalCount.toFloat()
                } else {
                    0f
                }

                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    LinearProgressIndicator(
                        progress = { fraction },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(8.dp)
                            .clip(RoundedCornerShape(4.dp))
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = "በመሰብሰብ ላይ: ${progress.currentTitle}",
                            style = MaterialTheme.typography.bodySmall,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "${progress.completedCount}/${progress.totalCount} (${Formatters.formatBytes(progress.sessionBytesCollected)})",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                }

                Button(
                    onClick = onStop,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(52.dp)
                        .testTag("stop_collect_button"),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.error,
                        contentColor = MaterialTheme.colorScheme.onError
                    ),
                    shape = MaterialTheme.shapes.medium
                ) {
                    Icon(imageVector = Icons.Filled.Stop, contentDescription = null)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("አቁም (Stop)", style = MaterialTheme.typography.labelLarge)
                }
            } else {
                Button(
                    onClick = {
                        keyboardController?.hide()
                        onStart()
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(54.dp)
                        .testTag("start_collect_button"),
                    shape = MaterialTheme.shapes.medium
                ) {
                    Icon(imageVector = Icons.Filled.PlayArrow, contentDescription = null)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("ጀምር — ዳታ ሰብስብ", style = MaterialTheme.typography.titleMedium)
                }
            }
        }
    }
}

@Composable
private fun OfflineDataModeCard(
    isActive: Boolean,
    savedCount: Int,
    savedBytes: Long,
    onToggle: (Boolean) -> Unit,
    onOpenLibrary: () -> Unit
) {
    val containerColor by animateColorAsState(
        targetValue = if (isActive) {
            MaterialTheme.colorScheme.secondaryContainer
        } else {
            MaterialTheme.colorScheme.surface
        },
        label = "offlineCardColor"
    )

    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = containerColor),
        shape = MaterialTheme.shapes.large,
        elevation = CardDefaults.cardElevation(defaultElevation = if (isActive) 4.dp else 1.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    modifier = Modifier.weight(1f),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(46.dp)
                            .clip(CircleShape)
                            .background(
                                if (isActive) MaterialTheme.colorScheme.secondary
                                else MaterialTheme.colorScheme.surfaceVariant
                            ),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Bolt,
                            contentDescription = null,
                            tint = if (isActive) MaterialTheme.colorScheme.onSecondary
                            else MaterialTheme.colorScheme.primary
                        )
                    }

                    Column {
                        Text(
                            text = "ዳታ አብራ (ኦፍላይን)",
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = if (isActive) {
                                "ያለ ኢንተርኔት ያስቀመጡትን ገጽ እየተጠቀሙ ነው"
                            } else {
                                "ከቤት ሆነው ያለ ኢንተርኔት ለማየት ያብሩ"
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                Switch(
                    checked = isActive,
                    onCheckedChange = onToggle,
                    modifier = Modifier.testTag("data_on_switch"),
                    colors = SwitchDefaults.colors(
                        checkedThumbColor = MaterialTheme.colorScheme.onSecondary,
                        checkedTrackColor = MaterialTheme.colorScheme.secondary
                    )
                )
            }

            AnimatedVisibility(visible = isActive) {
                Surface(
                    color = MaterialTheme.colorScheme.surface.copy(alpha = 0.72f),
                    shape = MaterialTheme.shapes.medium,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(12.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = if (savedCount > 0) {
                                    "$savedCount ገጾች (${Formatters.formatBytes(savedBytes)}) ዝግጁ ናቸው"
                                } else {
                                    "ገና የተከማቸ ገጽ የለም"
                                },
                                style = MaterialTheme.typography.labelLarge,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = "በስልኩ ውስጥ የወረዱትን ገጾች ብቻ ያሳያል",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        if (savedCount > 0) {
                            FilledTonalButton(
                                onClick = onOpenLibrary,
                                modifier = Modifier.testTag("open_vault_library_button")
                            ) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Filled.MenuBook,
                                    contentDescription = null,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("ክፈት")
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun HonestCapabilityNoticeCard() {
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f)
        ),
        shape = MaterialTheme.shapes.medium
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalAlignment = Alignment.Top
        ) {
            Icon(
                imageVector = Icons.Filled.WarningAmber,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.secondary,
                modifier = Modifier.size(20.dp)
            )
            Text(
                text = "ማሳሰቢያ፡ ከቤት ሆነው ያለ ኢንተርኔት የሚከፈቱት እዚህ ውስጥ በዋይፋይ ለጥፈው ያወረዷቸው ገጾች ብቻ ናቸው። ያልተሰበሰቡ አዳዲስ የውጭ ሊንኮች ወይም የሶሻል ሚዲያ አፖች ያለ ኔትወርክ አይከፈቱም።",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
private fun HowItWorksDialog(onDismiss: () -> Unit) {
    AlertDialog(
        onDismissRequest = onDismiss,
        icon = {
            Icon(
                imageVector = Icons.Filled.Info,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary
            )
        },
        title = {
            Text(
                text = "አፕሊኬሽኑ እንዴት ይሰራል?",
                style = MaterialTheme.typography.titleLarge
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = "1. ከጎግል የፈለጉትን ሊንክ ኮፒ (Copy) አድርገው እዚህ 'ለጥፍ' ይበሉና 'ጀምር' ን ይንኩ።",
                    style = MaterialTheme.typography.bodyMedium
                )
                Text(
                    text = "2. በቂ ገጾች ከሰበሰበ በኋላ 'አቁም' ማለት ወይም እስኪጨርስ መጠበቅ ይችላሉ።",
                    style = MaterialTheme.typography.bodyMedium
                )
                Text(
                    text = "3. ቤት ሆነው ኢንተርኔት በሌለበት ሰዓት 'ዳታ አብራ' ን ነክተው የወረዱትን ገጾች በሙሉ ያለ ኢንተርኔት ማንበብ ይችላሉ።",
                    style = MaterialTheme.typography.bodyMedium
                )
            }
        },
        confirmButton = {
            TextButton(
                onClick = onDismiss,
                modifier = Modifier.testTag("close_how_it_works")
            ) {
                Text("ገባኝ")
            }
        }
    )
}
