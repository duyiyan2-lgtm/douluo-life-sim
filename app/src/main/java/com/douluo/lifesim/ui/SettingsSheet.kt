package com.douluo.lifesim.ui

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import com.douluo.lifesim.UiState
import com.douluo.lifesim.data.AppSettings
import com.douluo.lifesim.data.LlmProvider
import com.douluo.lifesim.ui.theme.Gold
import com.douluo.lifesim.ui.theme.Ink
import com.douluo.lifesim.ui.theme.InkLine
import com.douluo.lifesim.ui.theme.Mute
import com.douluo.lifesim.ui.theme.Paper

@Composable
fun SettingsSheet(
    state: UiState,
    onClose: () -> Unit,
    onSave: (AppSettings) -> Unit,
    onProvider: (String) -> Unit,
    onNewGame: () -> Unit,
    onRestore: (String) -> Unit,
) {
    val context = LocalContext.current
    var key by remember(state.settings.apiKey) { mutableStateOf(state.settings.apiKey) }
    var showKey by remember { mutableStateOf(false) }
    var importText by remember { mutableStateOf("") }
    var copied by remember { mutableStateOf(false) }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp)
            .padding(bottom = 32.dp),
    ) {
        Text("设置", style = MaterialTheme.typography.titleLarge)
        Spacer(Modifier.height(4.dp))
        Text("Key 只存在本机，不会上传到别处。", style = MaterialTheme.typography.labelSmall)
        Spacer(Modifier.height(16.dp))

        Text("接口", style = MaterialTheme.typography.labelSmall)
        Spacer(Modifier.height(8.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            LlmProvider.all.forEach { p ->
                val selected = state.settings.providerId == p.id
                FilterChip(
                    selected = selected,
                    onClick = { onProvider(p.id) },
                    label = { Text(p.label) },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = Gold,
                        selectedLabelColor = Ink,
                    ),
                )
            }
        }
        Spacer(Modifier.height(6.dp))
        Text(state.settings.provider.keyHint, style = MaterialTheme.typography.labelSmall)

        Spacer(Modifier.height(14.dp))
        Text("模型", style = MaterialTheme.typography.labelSmall)
        Spacer(Modifier.height(8.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            state.settings.provider.models.forEach { m ->
                val selected = state.settings.model == m
                FilterChip(
                    selected = selected,
                    onClick = { onSave(state.settings.copy(model = m, apiKey = key)) },
                    label = { Text(m, style = MaterialTheme.typography.labelLarge) },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = Gold,
                        selectedLabelColor = Ink,
                    ),
                )
            }
        }

        Spacer(Modifier.height(14.dp))
        OutlinedTextField(
            value = key,
            onValueChange = { key = it },
            modifier = Modifier.fillMaxWidth(),
            label = { Text("API Key") },
            singleLine = true,
            visualTransformation = if (showKey) VisualTransformation.None else PasswordVisualTransformation(),
            trailingIcon = {
                TextButton(onClick = { showKey = !showKey }) {
                    Text(if (showKey) "隐藏" else "显示", color = Gold)
                }
            },
            colors = fieldColors(),
            shape = RoundedCornerShape(12.dp),
        )

        Spacer(Modifier.height(12.dp))
        Button(
            onClick = { onSave(state.settings.copy(apiKey = key.trim())) },
            modifier = Modifier.fillMaxWidth(),
            colors = ButtonDefaults.buttonColors(containerColor = Gold, contentColor = Ink),
            shape = RoundedCornerShape(12.dp),
        ) {
            Text("保存并开始")
        }

        Spacer(Modifier.height(20.dp))
        Text("存档", style = MaterialTheme.typography.labelSmall)
        Spacer(Modifier.height(6.dp))
        Text(
            if (state.lastSnapshot.isBlank()) "还没有本地快照。点顶栏书签，或输入「存档」。"
            else state.lastSnapshot.take(160) + if (state.lastSnapshot.length > 160) "…" else "",
            style = MaterialTheme.typography.bodyMedium,
            color = Mute,
        )
        Row {
            TextButton(
                onClick = {
                    if (state.lastSnapshot.isNotBlank()) {
                        copy(context, state.lastSnapshot)
                        copied = true
                    }
                },
                enabled = state.lastSnapshot.isNotBlank(),
            ) { Text(if (copied) "已复制" else "复制快照", color = Gold) }
            TextButton(onClick = onNewGame) { Text("新开一局", color = Paper) }
        }

        OutlinedTextField(
            value = importText,
            onValueChange = { importText = it },
            modifier = Modifier.fillMaxWidth().height(120.dp),
            label = { Text("粘贴存档后读取") },
            colors = fieldColors(),
            shape = RoundedCornerShape(12.dp),
        )
        TextButton(
            onClick = {
                if (importText.isNotBlank()) {
                    onRestore(importText)
                    importText = ""
                    onClose()
                }
            },
            enabled = importText.isNotBlank(),
        ) { Text("读取存档", color = Gold) }
    }
}

@Composable
private fun fieldColors() = OutlinedTextFieldDefaults.colors(
    focusedBorderColor = Gold,
    unfocusedBorderColor = InkLine,
    focusedLabelColor = Gold,
    cursorColor = Gold,
)

private fun copy(context: Context, text: String) {
    val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
    cm.setPrimaryClip(ClipData.newPlainText("douluo-save", text))
}
