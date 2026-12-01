package com.example.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.DeleteForever
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Storage
import androidx.compose.material.icons.filled.WifiLock
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.ui.VaultUiState
import com.example.util.Formatters

@Composable
fun SettingsScreen(
    uiState: VaultUiState,
    onToggleWifiOnly: (Boolean) -> Unit,
    onClearAll: () -> Unit,
    modifier: Modifier = Modifier
) {
    var showConfirmClear by rememberSaveable { mutableStateOf(false) }

    if (showConfirmClear) {
        AlertDialog(
            onDismissRequest = { showConfirmClear = false },
            title = { Text("ሁሉንም የተከማቸ ዳታ ይሰረዝ?") },
            text = {
                Text(
                    "በስልክዎ ውስጥ የተቀመጡት ${uiState.totalSavedPages} ገጾች (${Formatters.formatBytes(uiState.totalStoredBytes)}) በሙሉ ይሰረዛሉ።"
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        showConfirmClear = false
                        onClearAll()
                    },
                    modifier = Modifier.testTag("confirm_clear_all_button")
                ) {
                    Text("አጥፋ", color = MaterialTheme.colorScheme.error)
                }
            },
            dismissButton = {
                TextButton(onClick = { showConfirmClear = false }) {
                    Text("ተወው")
                }
            }
        )
    }

    Box(
        modifier = modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter
    ) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 600.dp),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            item {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    shape = MaterialTheme.shapes.large
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(18.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            modifier = Modifier
                                .weight(1f)
                                .padding(end = 12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Filled.WifiLock,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary
                            )
                            Column {
                                Text(
                                    text = "በዋይፋይ ብቻ ሰብስብ",
                                    style = MaterialTheme.typography.titleMedium
                                )
                                Text(
                                    text = "ሲበራ የሞባይል ብር/ዳታ እንዳይቆረጥ በዋይፋይ ብቻ ያወርዳል",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }

                        Switch(
                            checked = uiState.wifiOnlyCollection,
                            onCheckedChange = onToggleWifiOnly,
                            modifier = Modifier.testTag("wifi_only_switch")
                        )
                    }
                }
            }

            item {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    shape = MaterialTheme.shapes.large
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(18.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Storage,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary
                            )
                            Text(
                                text = "የስልክ ማከማቻ መጠን",
                                style = MaterialTheme.typography.titleMedium
                            )
                        }

                        Text(
                            text = "ጠቅላላ የተከማቸ ዳታ: ${Formatters.formatBytes(uiState.totalStoredBytes)} (${uiState.totalSavedPages} ገጾች)",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )

                        OutlinedButton(
                            onClick = { showConfirmClear = true },
                            enabled = uiState.totalSavedPages > 0,
                            colors = ButtonDefaults.outlinedButtonColors(
                                contentColor = MaterialTheme.colorScheme.error
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                                .testTag("clear_all_button")
                        ) {
                            Icon(imageVector = Icons.Filled.DeleteForever, contentDescription = null)
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("ሁሉንም የተከማቸ ዳታ አጥፋ")
                        }
                    }
                }
            }

            item {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f)
                    ),
                    shape = MaterialTheme.shapes.large
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(18.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Info,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary
                            )
                            Text(
                                text = "ስለ አፕሊኬሽኑ እና እውነታው",
                                style = MaterialTheme.typography.titleMedium
                            )
                        }
                        Text(
                            text = "• ይህ አፕሊኬሽን በዋይፋይ (Wi-Fi) ላይ እያሉ የመረጡትን የድረ-ገጽ ሊንክ (URL) በስልክዎ ውስጥ በእውነታ ያከማቻል።",
                            style = MaterialTheme.typography.bodySmall
                        )
                        Text(
                            text = "• ወደ ቤት ሲገቡና ኢንተርኔት ወይም ብር ሲጠፋ 'ዳታ አብራ' ን በመጫን ያከማቹትን ገጽ ያለ ኢንተርኔት ማንበብ ይችላሉ።",
                            style = MaterialTheme.typography.bodySmall
                        )
                        Text(
                            text = "• ማሳሰቢያ: የዋይፋይ ዳታን አከማችቶ ለውጭ ሶሻል ሚዲያ አፖች (TikTok, Facebook, Telegram, YouTube) ያለ ሲግናል ወይም ያለ ቴሌኮም ጥቅል ቀጥታ ኢንተርኔት መስጠት በቴክኒክ አይቻልም።",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }
    }
}
