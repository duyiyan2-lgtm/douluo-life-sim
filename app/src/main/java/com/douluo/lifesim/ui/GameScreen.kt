package com.douluo.lifesim.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.Send
import androidx.compose.material.icons.outlined.BookmarkBorder
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.douluo.lifesim.GameViewModel
import com.douluo.lifesim.UiState
import com.douluo.lifesim.data.ChatMessage
import com.douluo.lifesim.data.Choice
import com.douluo.lifesim.data.ContentBlock
import com.douluo.lifesim.data.MdTable
import com.douluo.lifesim.data.MessageParser
import com.douluo.lifesim.data.PANEL_ACTIONS
import com.douluo.lifesim.data.Role
import com.douluo.lifesim.ui.theme.Gold
import com.douluo.lifesim.ui.theme.GoldDim
import com.douluo.lifesim.ui.theme.Ink
import com.douluo.lifesim.ui.theme.InkLine
import com.douluo.lifesim.ui.theme.InkRaised
import com.douluo.lifesim.ui.theme.Mute
import com.douluo.lifesim.ui.theme.Paper
import com.douluo.lifesim.ui.theme.Speak

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun GameScreen(state: UiState, vm: GameViewModel) {
    val listState = rememberLazyListState()
    var confirmNew by remember { mutableStateOf(false) }

    LaunchedEffect(state.messages.size, state.messages.lastOrNull()?.raw?.length) {
        if (state.messages.isNotEmpty()) {
            listState.animateScrollToItem(state.messages.lastIndex)
        }
    }

    if (state.showSettings) {
        ModalBottomSheet(
            onDismissRequest = { vm.toggleSettings(false) },
            sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
            containerColor = InkRaised,
        ) {
            SettingsSheet(
                state = state,
                onClose = { vm.toggleSettings(false) },
                onSave = { vm.updateSettings(it); vm.toggleSettings(false) },
                onProvider = vm::switchProvider,
                onNewGame = { confirmNew = true },
                onRestore = vm::restoreSnapshot,
            )
        }
    }

    if (confirmNew) {
        AlertDialog(
            onDismissRequest = { confirmNew = false },
            title = { Text("新开一局") },
            text = { Text("当前对话会清空，回到报名棚。本地存档快照仍保留。") },
            confirmButton = {
                TextButton(onClick = { confirmNew = false; vm.toggleSettings(false); vm.newGame() }) {
                    Text("确定", color = Gold)
                }
            },
            dismissButton = {
                TextButton(onClick = { confirmNew = false }) { Text("取消", color = Mute) }
            },
            containerColor = InkRaised,
        )
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Ink)
            .statusBarsPadding()
            .navigationBarsPadding()
            .imePadding(),
    ) {
        TopBar(
            streaming = state.streaming,
            onSave = { vm.send("存档") },
            onSettings = { vm.toggleSettings(true) },
        )
        ChipRow(
            enabled = !state.streaming,
            onPanel = { vm.send(it) },
        )
        HorizontalDivider(color = InkLine, thickness = 0.6.dp)

        LazyColumn(
            state = listState,
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth(),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            items(state.messages, key = { it.id }) { msg ->
                MessageItem(
                    message = msg,
                    onChoice = { vm.send(it) },
                    streaming = state.streaming && msg.id == state.messages.lastOrNull()?.id,
                )
            }
        }

        state.error?.let {
            Text(
                text = it,
                color = MaterialTheme.colorScheme.error,
                style = MaterialTheme.typography.bodyMedium,
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp),
            )
        }

        InputBar(
            value = state.draft,
            enabled = !state.streaming,
            onChange = vm::updateDraft,
            onSend = { vm.send() },
        )
    }
}

@Composable
private fun TopBar(streaming: Boolean, onSave: () -> Unit, onSettings: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 8.dp, vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(Modifier.padding(start = 8.dp).weight(1f)) {
            Text("斗罗人生", style = MaterialTheme.typography.titleLarge)
            Text("史莱克 · 模拟", style = MaterialTheme.typography.labelSmall)
        }
        if (streaming) {
            CircularProgressIndicator(
                modifier = Modifier.size(16.dp).padding(end = 8.dp),
                strokeWidth = 1.6.dp,
                color = Gold,
            )
        }
        IconButton(onClick = onSave, enabled = !streaming) {
            Icon(Icons.Outlined.BookmarkBorder, contentDescription = "存档", tint = Paper)
        }
        IconButton(onClick = onSettings) {
            Icon(Icons.Outlined.Settings, contentDescription = "设置", tint = Paper)
        }
    }
}

@Composable
private fun ChipRow(enabled: Boolean, onPanel: (String) -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 8.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        PANEL_ACTIONS.forEach { name ->
            Surface(
                onClick = { if (enabled) onPanel(name) },
                shape = RoundedCornerShape(20.dp),
                color = InkRaised,
                border = androidx.compose.foundation.BorderStroke(0.8.dp, InkLine),
                enabled = enabled,
            ) {
                Text(
                    text = name,
                    style = MaterialTheme.typography.labelLarge,
                    color = if (enabled) Paper else Mute,
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                )
            }
        }
    }
}

@Composable
private fun MessageItem(
    message: ChatMessage,
    onChoice: (String) -> Unit,
    streaming: Boolean,
) {
    if (message.role == Role.User) {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
            Text(
                text = message.raw,
                style = MaterialTheme.typography.bodyMedium,
                color = Ink,
                modifier = Modifier
                    .widthIn(max = 280.dp)
                    .clip(RoundedCornerShape(16.dp))
                    .background(Gold)
                    .padding(horizontal = 12.dp, vertical = 8.dp),
            )
        }
        return
    }

    val blocks = remember(message.raw) { MessageParser.parse(message.raw) }
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        blocks.forEach { block ->
            when (block) {
                is ContentBlock.Narration -> {
                    Text(block.text, style = MaterialTheme.typography.bodyLarge)
                }
                is ContentBlock.Dialogue -> DialogueCard(block.speaker, block.text)
                is ContentBlock.Panel -> PanelCard(block.title, block.tables)
                is ContentBlock.Notice -> {
                    Text(
                        text = block.text,
                        style = MaterialTheme.typography.bodyMedium,
                        color = Gold,
                    )
                }
                is ContentBlock.Choices -> ChoiceList(block.items, enabled = !streaming, onChoice = onChoice)
            }
        }
    }
}

@Composable
private fun DialogueCard(speaker: String, text: String) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(10.dp))
            .background(InkRaised)
            .padding(horizontal = 12.dp, vertical = 10.dp),
    ) {
        Box(
            Modifier
                .width(2.dp)
                .height(36.dp)
                .align(Alignment.CenterVertically)
                .background(Speak, RoundedCornerShape(1.dp)),
        )
        Spacer(Modifier.width(10.dp))
        Column {
            Text(speaker, style = MaterialTheme.typography.labelSmall, color = Speak)
            Spacer(Modifier.height(2.dp))
            Text(text, style = MaterialTheme.typography.bodyLarge)
        }
    }
}

@Composable
private fun PanelCard(title: String, tables: List<MdTable>) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .border(0.8.dp, InkLine, RoundedCornerShape(12.dp))
            .background(InkRaised)
            .padding(12.dp),
    ) {
        Text(title, style = MaterialTheme.typography.titleMedium, color = Gold)
        Spacer(Modifier.height(8.dp))
        tables.forEachIndexed { index, table ->
            if (index > 0) Spacer(Modifier.height(10.dp))
            table.caption?.let {
                Text(it, style = MaterialTheme.typography.labelSmall, color = GoldDim)
                Spacer(Modifier.height(4.dp))
            }
            TableView(table)
        }
    }
}

@Composable
private fun TableView(table: MdTable) {
    val cols = table.headers.size.coerceAtLeast(1)
    Column {
        if (table.headers.any { it.isNotBlank() && it != "内容" }) {
            Row(Modifier.fillMaxWidth()) {
                table.headers.forEach { h ->
                    Text(
                        text = h,
                        style = MaterialTheme.typography.labelSmall,
                        color = Mute,
                        modifier = Modifier.weight(1f),
                    )
                }
            }
            Spacer(Modifier.height(4.dp))
        }
        table.rows.forEach { row ->
            Row(
                Modifier
                    .fillMaxWidth()
                    .padding(vertical = 3.dp),
            ) {
                repeat(cols) { i ->
                    Text(
                        text = row.getOrNull(i).orEmpty(),
                        style = MaterialTheme.typography.bodyMedium,
                        modifier = Modifier.weight(1f),
                        lineHeight = 20.sp,
                    )
                }
            }
        }
    }
}

@Composable
private fun ChoiceList(items: List<Choice>, enabled: Boolean, onChoice: (String) -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        items.forEach { choice ->
            Surface(
                onClick = { if (enabled) onChoice(choice.label) },
                enabled = enabled,
                shape = RoundedCornerShape(10.dp),
                color = Ink,
                border = androidx.compose.foundation.BorderStroke(0.8.dp, InkLine),
            ) {
                Column(Modifier.padding(horizontal = 12.dp, vertical = 10.dp).fillMaxWidth()) {
                    Text(choice.label, style = MaterialTheme.typography.bodyMedium)
                    choice.cost?.let {
                        Text(it, style = MaterialTheme.typography.labelSmall, color = Mute)
                    }
                }
            }
        }
    }
}

@Composable
private fun InputBar(
    value: String,
    enabled: Boolean,
    onChange: (String) -> Unit,
    onSend: () -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 12.dp, vertical = 10.dp)
            .clip(RoundedCornerShape(24.dp))
            .background(InkRaised)
            .padding(start = 16.dp, end = 4.dp, top = 4.dp, bottom = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        BasicTextField(
            value = value,
            onValueChange = onChange,
            enabled = enabled,
            textStyle = MaterialTheme.typography.bodyLarge.copy(color = Paper),
            cursorBrush = SolidColor(Gold),
            singleLine = true,
            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Send),
            keyboardActions = KeyboardActions(onSend = { onSend() }),
            modifier = Modifier.weight(1f).padding(vertical = 8.dp),
            decorationBox = { inner ->
                if (value.isEmpty()) {
                    Text("报上名字，或写下行动…", style = MaterialTheme.typography.bodyMedium, color = Mute)
                }
                inner()
            },
        )
        IconButton(
            onClick = onSend,
            enabled = enabled && value.isNotBlank(),
            modifier = Modifier
                .size(40.dp)
                .clip(CircleShape)
                .background(if (enabled && value.isNotBlank()) Gold else InkLine),
        ) {
            Icon(
                Icons.AutoMirrored.Outlined.Send,
                contentDescription = "发送",
                tint = if (enabled && value.isNotBlank()) Ink else Mute,
                modifier = Modifier.size(18.dp),
            )
        }
    }
}
