package com.eva.inc.pandora.unofficial.ui.main

import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.SwapVert
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.unit.dp
import com.eva.inc.pandora.unofficial.core.DeviceState
import com.eva.inc.pandora.unofficial.ui.components.ActionTile
import com.eva.inc.pandora.unofficial.ui.theme.Accent
import com.eva.inc.pandora.unofficial.ui.theme.AccentDim
import com.eva.inc.pandora.unofficial.ui.theme.CardDark2
import com.eva.inc.pandora.unofficial.ui.theme.TextPrimary

/**
 * «Панель быстрого доступа» с редактированием раскладки (без drag):
 *  1-й клик по плитке — выбор («откуда»), 2-й клик по другой плитке — СВАП (обмен местами).
 *  - верхний ряд (первые 4) — компактные плитки (только иконка);
 *  - нижние ряды — широкие плитки (иконка + подпись), по две в ряд;
 *  - выбранная плитка выделяется рамкой и галочкой, остальные плавно сдвигаются.
 */
@Composable
fun QuickAccessGrid(
    state: DeviceState?,
    sending: Int?,
    online: Boolean,
    order: List<String>,
    editing: Boolean,
    onReorder: (List<String>) -> Unit,
    onCommand: (Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    val items = remember(order) {
        val valid = order.mapNotNull { k -> QuickItems.all.firstOrNull { it.key == k } }
        if (valid.isEmpty()) QuickItems.all else valid
    }
    val top = items.take(4)
    val rest = items.drop(4)
    val enabled = online && sending == null

    // Выбранная плитка (первый клик в режиме редактирования).
    var picked by remember { mutableStateOf<String?>(null) }
    // Сброс выбора при выходе из редактирования.
    if (!editing && picked != null) picked = null

    fun onClickItem(key: String) {
        if (!editing) return
        val cur = picked
        if (cur == null) {
            picked = key
        } else {
            if (cur != key) {
                val from = order.indexOf(cur)
                val to = order.indexOf(key)
                if (from >= 0 && to >= 0) {
                    // Свап: меняем две плитки местами.
                    val list = order.toMutableList()
                    val tmp = list[from]
                    list[from] = list[to]
                    list[to] = tmp
                    onReorder(list)
                }
            }
            picked = null
        }
    }

    Column(modifier.animateContentSize(spring())) {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            top.forEach { item ->
                QuickItemTile(
                    key = item.key,
                    editing = editing,
                    picked = picked == item.key,
                    state = state,
                    compact = true,
                    enabled = enabled,
                    item = item,
                    onCommand = onCommand,
                    onSelect = { onClickItem(item.key) },
                    modifier = Modifier.weight(1f),
                )
            }
        }
        rest.chunked(2).forEach { rowItems ->
            Row(
                Modifier.fillMaxWidth().padding(top = 10.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                rowItems.forEach { item ->
                    QuickItemTile(
                        key = item.key,
                        editing = editing,
                        picked = picked == item.key,
                        state = state,
                        compact = false,
                        enabled = enabled,
                        item = item,
                        onCommand = onCommand,
                        onSelect = { onClickItem(item.key) },
                        modifier = Modifier.weight(1f),
                    )
                }
                if (rowItems.size == 1) Box(Modifier.weight(1f))
            }
        }
    }
}

/** Плитка с визуальным выделением выбранной и плавным «подъёмом». */
@Composable
private fun QuickItemTile(
    key: String,
    editing: Boolean,
    picked: Boolean,
    state: DeviceState?,
    compact: Boolean,
    enabled: Boolean,
    item: QuickItem,
    onCommand: (Int) -> Unit,
    onSelect: () -> Unit,
    modifier: Modifier = Modifier,
) {
    // Масштаб не используем: выбранная плитка подсвечивается рамкой внутри
    // своих же границ, поэтому ничего не выходит за край и не обрезается.
    val borderWidth by androidx.compose.animation.core.animateDpAsState(
        targetValue = if (picked) 2.dp else 0.dp,
        animationSpec = spring(),
        label = "pickBorder",
    )

    Box(
        modifier = modifier
            .clip(RoundedCornerShape(16.dp))
            .then(
                if (editing) Modifier.clickable { onSelect() } else Modifier
            ),
    ) {
        if (compact) {
            ActionTile(
                icon = item.iconFor(state),
                title = item.titleFor(state),
                modifier = Modifier.fillMaxWidth().height(60.dp),
                enabled = enabled && !editing,
                highlight = item.activeFor(state) || picked,
                onClick = { },
                onLongPress = if (editing) null else { { onCommand(item.command(state)) } },
                showLabel = false,
                tileBg = CardDark2,
            )
        } else {
            ActionTile(
                icon = item.iconFor(state),
                title = item.titleFor(state),
                modifier = Modifier.fillMaxWidth().height(64.dp),
                enabled = enabled && !editing,
                highlight = item.activeFor(state) || picked,
                horizontal = true,
                onClick = { },
                onLongPress = if (editing) null else { { onCommand(item.command(state)) } },
                tileBg = CardDark2,
            )
        }
        if (editing && borderWidth > 0.dp) {
            // Рамка-подсветка ровно по границе плитки (внутри клипа).
            Box(
                Modifier
                    .matchParentSize()
                    .border(
                        width = borderWidth,
                        color = Accent,
                        shape = RoundedCornerShape(16.dp),
                    ),
            )
        }
        if (editing) {
            // Значок «выбрано» в правом верхнем углу — компактно и без обрезки.
            Box(
                Modifier
                    .align(Alignment.TopEnd)
                    .padding(6.dp)
                    .size(22.dp)
                    .clip(RoundedCornerShape(50))
                    .background(if (picked) Accent else AccentDim),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = Icons.Outlined.SwapVert,
                    contentDescription = if (picked) "выбрано" else "переместить",
                    tint = if (picked) TextPrimary else Accent,
                    modifier = Modifier.size(14.dp),
                )
            }
        }
    }
}
