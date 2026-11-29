package top.yogiczy.mytv.ui.screens.leanback.settings.components

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import okhttp3.HttpUrl.Companion.toHttpUrlOrNull

@Composable
internal fun TabletSourceAddressDialog(
    title: String,
    addressLabel: String,
    currentAddress: String,
    defaultAddress: String,
    history: Set<String>,
    onDismiss: () -> Unit,
    onApply: (String) -> Unit,
    onRemoveHistory: (String) -> Unit,
) {
    var input by rememberSaveable(currentAddress) {
        mutableStateOf(currentAddress.takeUnless { it == defaultAddress }.orEmpty())
    }
    val address = input.trim()
    val valid = address.toHttpUrlOrNull() != null
    val canSave = valid && address != currentAddress
    val savedAddresses = remember(history, defaultAddress) {
        history.filter { it != defaultAddress }.sorted()
    }
    val submit: () -> Unit = { if (canSave) onApply(address) }

    AlertDialog(
        modifier = Modifier.widthIn(max = 560.dp),
        onDismissRequest = onDismiss,
        title = { Text(title) },
        text = {
            LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                item {
                    OutlinedTextField(
                        modifier = Modifier.fillMaxWidth(),
                        value = input,
                        onValueChange = { input = it },
                        label = { Text(addressLabel) },
                        placeholder = { Text("https://") },
                        singleLine = true,
                        isError = address.isNotEmpty() && !valid,
                        supportingText = if (address.isNotEmpty() && !valid) {
                            { Text("请输入有效的 HTTP 或 HTTPS 地址") }
                        } else null,
                        keyboardOptions = KeyboardOptions(
                            keyboardType = KeyboardType.Uri,
                            imeAction = ImeAction.Done,
                        ),
                        keyboardActions = KeyboardActions(onDone = { submit() }),
                    )
                }
                if (currentAddress != defaultAddress) {
                    item {
                        TextButton(onClick = { onApply(defaultAddress) }) { Text("使用默认") }
                    }
                }
                if (savedAddresses.isNotEmpty()) {
                    item {
                        Text("历史地址", style = MaterialTheme.typography.labelLarge)
                    }
                    items(savedAddresses, key = { it }) { saved ->
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            TextButton(onClick = { input = saved }, modifier = Modifier.weight(1f)) {
                                Text(
                                    saved,
                                    modifier = Modifier.fillMaxWidth(),
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                            IconButton(onClick = { onRemoveHistory(saved) }) {
                                Icon(Icons.Default.Delete, contentDescription = "删除历史地址")
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = submit, enabled = canSave) { Text("保存") }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("取消") }
        },
    )
}
