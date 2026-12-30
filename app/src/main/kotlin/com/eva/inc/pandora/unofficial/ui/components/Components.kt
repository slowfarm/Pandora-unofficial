package com.eva.inc.pandora.unofficial.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.ChevronRight
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.LockOpen
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import kotlinx.coroutines.delay
import kotlinx.coroutines.delay
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.eva.inc.pandora.unofficial.ui.theme.Accent
import com.eva.inc.pandora.unofficial.ui.theme.AccentDim
import com.eva.inc.pandora.unofficial.ui.theme.CardDark
import com.eva.inc.pandora.unofficial.ui.theme.CardDark2
import com.eva.inc.pandora.unofficial.ui.theme.Dimens
import com.eva.inc.pandora.unofficial.ui.theme.Ok
import com.eva.inc.pandora.unofficial.ui.theme.SurfaceStroke
import com.eva.inc.pandora.unofficial.ui.theme.TextPrimary
import com.eva.inc.pandora.unofficial.ui.theme.TextSecondary
import com.eva.inc.pandora.unofficial.ui.theme.TextTertiary

/** Базовая карточка с крупным скруглением — как в Haval-интерфейсе. */
@Composable
fun HavalCard(
    modifier: Modifier = Modifier,
    onClick: (() -> Unit)? = null,
    content: @Composable () -> Unit,
) {
    val shape = RoundedCornerShape(Dimens.cardRadius)
    val base = Modifier
        .fillMaxWidth()
        .clip(shape)
        .background(CardDark)
    val clickable = if (onClick != null) base.clickable(onClick = onClick) else base
    Box(modifier = clickable) { content() }
}

/** Заголовок секции с опциональной кнопкой «Все». */
@Composable
fun SectionHeader(
    title: String,
    modifier: Modifier = Modifier,
    action: String? = null,
    onAction: (() -> Unit)? = null,
) {
    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = title,
            style = MaterialTheme.typography.titleMedium,
            color = TextPrimary,
        )
        if (action != null && onAction != null) {
            Text(
                text = action,
                style = MaterialTheme.typography.labelLarge,
                color = Accent,
                modifier = Modifier
                    .clip(RoundedCornerShape(8.dp))
                    .clickable(onClick = onAction)
                    .padding(horizontal = 4.dp, vertical = 2.dp),
            )
        }
    }
}

/**
 * Плитка быстрого действия.
 *
 * • удержание — плитка заполняется слева направо ровно за [holdMillis];
 *   [onLongPress] срабатывает ТОЛЬКО когда заполнение дошло до 100%,
 *   в тот же момент — короткая вспышка и лёгкое сжатие («эффект нажатия»);
 * • если палец отпущен раньше 100% — действие НЕ применяется (просто
 *   сбрасывается заполнение); [onClick] остаётся для плиток без удержания.
 *
 * Реализация: pointerInput только фиксирует нажатие/отпускание, а прогресс
 * идёт в отдельной корутине по таймеру (иначе без pointer-событий прогресс
 * «замирал» бы на месте).
 */
@Composable
fun ActionTile(
    icon: ImageVector,
    title: String,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    highlight: Boolean = false,
    onClick: () -> Unit,
    onLongPress: (() -> Unit)? = null,
    holdMillis: Long = 3000L,
    horizontal: Boolean = false,
    showLabel: Boolean = true,
    tileBg: Color = CardDark2,
) {
    val bg = if (highlight) AccentDim else tileBg
    val iconColor = if (highlight) Accent else if (enabled) TextPrimary else TextTertiary
    val shape = RoundedCornerShape(Dimens.tileRadius)

    var pressed by remember { mutableStateOf(false) }
    var progress by remember { mutableStateOf(0f) }
    var fired by remember { mutableStateOf(false) }

    val currentOnClick by rememberUpdatedState(onClick)
    val currentOnLongPress by rememberUpdatedState(onLongPress)
    val currentEnabled by rememberUpdatedState(enabled)
    val scope = rememberCoroutineScope()

    val pressScale by animateFloatAsState(
        targetValue = if (fired) 0.94f else 1f,
        animationSpec = tween(durationMillis = 120),
        label = "tilePressScale",
    )
    val flashAlpha by animateFloatAsState(
        targetValue = if (fired) 1f else 0f,
        animationSpec = tween(durationMillis = 140),
        label = "tileFlash",
    )

    // Прогресс идёт по таймеру, пока палец на плитке.
    LaunchedEffect(pressed) {
        if (!pressed) {
            // Отпустили палец (в т.ч. на полпути) — сразу сбрасываем заполнение.
            progress = 0f
            return@LaunchedEffect
        }
        val start = System.nanoTime()
        try {
            while (true) {
                val elapsedMs = (System.nanoTime() - start) / 1_000_000f
                progress = (elapsedMs / holdMillis).coerceIn(0f, 1f)
                if (progress >= 1f) {
                    // Заполнение дошло до 100% — только теперь команда и «эффект нажатия».
                    fired = true
                    if (currentEnabled) currentOnLongPress?.invoke()
                    break
                }
                delay(16)
            }
        } finally {
            // Если корутину отменили (отпустили палец / ушли с экрана) — сброс.
            if (!fired) progress = 0f
        }
    }
    // Через 170 мс после срабатывания гасим вспышку/сжатие.
    LaunchedEffect(fired) {
        if (fired) {
            delay(170)
            fired = false
        }
    }

    val holdModifier = if (onLongPress != null) {
        Modifier.pointerInput(Unit) {
            awaitEachGesture {
                val down = awaitFirstDown(requireUnconsumed = false)
                if (!currentEnabled) return@awaitEachGesture
                val pointerId = down.id
                // «Увели палец с плитки» = то же, что отпустили: сброс заполнения.
                fun inside(pos: androidx.compose.ui.geometry.Offset): Boolean =
                    pos.x >= 0f && pos.y >= 0f && pos.x <= size.width.toFloat() && pos.y <= size.height.toFloat()
                pressed = true
                progress = 0f
                var stillPressed = true
                while (stillPressed) {
                    val event = awaitPointerEvent()
                    val change = event.changes.firstOrNull { it.id == pointerId }
                        ?: event.changes.firstOrNull()
                    if (change == null) {
                        stillPressed = false
                    } else if (!change.pressed || !inside(change.position)) {
                        // Отпустили или увели палец за пределы плитки — отпускание.
                        pressed = false
                        progress = 0f
                        stillPressed = false
                    }
                }
                pressed = false
                progress = 0f
            }
        }
    } else if (enabled) {
        Modifier.clickable(onClick = onClick)
    } else {
        Modifier
    }

    Box(
        modifier = modifier
            .graphicsLayer {
                scaleX = pressScale
                scaleY = pressScale
            }
            .clip(shape)
            .background(bg)
            .then(holdModifier),
    ) {
        // Заполнение на всю плитку (под контентом), слева направо.
        if (progress > 0f) {
            Canvas(Modifier.matchParentSize()) {
                drawRect(
                    color = Accent.copy(alpha = 0.42f),
                    size = Size(size.width * progress, size.height),
                )
            }
        }
        // Короткая яркая вспышка в момент срабатывания — «эффект нажатия».
        if (flashAlpha > 0f) {
            Canvas(Modifier.matchParentSize()) {
                drawRect(color = Accent.copy(alpha = 0.55f * flashAlpha))
            }
        }
        if (horizontal) {
            Row(
                modifier = Modifier
                    .align(Alignment.CenterStart)
                    .padding(horizontal = 14.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = title,
                    tint = if (enabled) TextPrimary else TextTertiary,
                    modifier = Modifier.size(22.dp),
                )
                Spacer(Modifier.width(12.dp))
                Text(
                    text = title,
                    style = MaterialTheme.typography.bodyLarge,
                    color = if (enabled) TextPrimary else TextTertiary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        } else {
            Column(
                modifier = Modifier
                    .align(Alignment.Center)
                    .padding(vertical = 16.dp, horizontal = 8.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = title,
                    tint = if (highlight) Ok else if (enabled) TextPrimary else TextTertiary,
                    modifier = Modifier.size(if (showLabel) 28.dp else 36.dp),
                )
                if (showLabel) {
                    Spacer(Modifier.height(8.dp))
                    Text(
                        text = title,
                        style = MaterialTheme.typography.labelMedium.copy(fontSize = 12.sp),
                        color = if (highlight) Accent else if (enabled) TextSecondary else TextTertiary,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                        textAlign = androidx.compose.ui.text.style.TextAlign.Center,
                        lineHeight = 14.sp,
                    )
                }
            }
        }
    }
}

/** Статусная «пилюля»: охрана / двигатель / сеть. */
@Composable
fun StatusPill(
    text: String,
    color: Color,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier
            .clip(RoundedCornerShape(50))
            .background(color.copy(alpha = 0.14f))
            .padding(horizontal = 10.dp, vertical = 5.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            Modifier
                .size(6.dp)
                .clip(CircleShape)
                .background(color),
        )
        Spacer(Modifier.size(6.dp))
        Text(text = text, style = MaterialTheme.typography.labelMedium.copy(fontSize = 12.sp), color = color)
    }
}

/** Строка «метрика — значение» для карточек статуса. */
@Composable
fun MetricCell(
    label: String,
    value: String,
    modifier: Modifier = Modifier,
    valueColor: Color = TextPrimary,
) {
    Column(modifier = modifier) {
        Text(text = label, style = MaterialTheme.typography.labelSmall, color = TextTertiary)
        Spacer(Modifier.height(2.dp))
        Text(
            text = value,
            style = MaterialTheme.typography.titleMedium,
            color = valueColor,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

/** Строка списка с иконкой, заголовком, сабтайтлом и шевроном. */
@Composable
fun SettingRow(
    icon: ImageVector,
    title: String,
    subtitle: String? = null,
    onClick: (() -> Unit)? = null,
    trailing: (@Composable () -> Unit)? = null,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .then(
                if (onClick != null) {
                    Modifier
                        .clip(RoundedCornerShape(16.dp))
                        .clickable(onClick = onClick)
                } else Modifier,
            )
            .padding(horizontal = 16.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            Modifier
                .size(40.dp)
                .clip(RoundedCornerShape(12.dp))
                .background(SurfaceStroke.copy(alpha = 0.5f)),
            contentAlignment = Alignment.Center,
        ) {
            Icon(icon, contentDescription = null, tint = TextSecondary, modifier = Modifier.size(20.dp))
        }
        Spacer(Modifier.size(12.dp))
        Column(Modifier.weight(1f)) {
            Text(text = title, style = MaterialTheme.typography.bodyLarge, color = TextPrimary)
            if (subtitle != null) {
                Spacer(Modifier.height(2.dp))
                Text(text = subtitle, style = MaterialTheme.typography.bodySmall, color = TextTertiary)
            }
        }
        if (trailing != null) trailing()
        else if (onClick != null) {
            Icon(Icons.Outlined.ChevronRight, contentDescription = null, tint = TextTertiary)
        }
    }
}

/** Заглушка пустого состояния. */
@Composable
fun EmptyState(
    icon: ImageVector,
    title: String,
    subtitle: String? = null,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier.fillMaxWidth().padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Box(
            Modifier
                .size(64.dp)
                .clip(CircleShape)
                .background(CardDark),
            contentAlignment = Alignment.Center,
        ) {
            Icon(icon, contentDescription = null, tint = TextSecondary, modifier = Modifier.size(28.dp))
        }
        Spacer(Modifier.height(14.dp))
        Text(text = title, style = MaterialTheme.typography.titleMedium, color = TextPrimary)
        if (subtitle != null) {
            Spacer(Modifier.height(4.dp))
            Text(text = subtitle, style = MaterialTheme.typography.bodyMedium, color = TextSecondary)
        }
    }
}

/** Градиентная подложка карточки авто. */
fun vehicleGradient(): Brush = Brush.verticalGradient(
    colors = listOf(Color(0xFFEFF3F7), Color(0xFFF7F9FB)),
)

@Composable
fun LockBadge(locked: Boolean, modifier: Modifier = Modifier) {
    Surface(
        modifier = modifier,
        shape = CircleShape,
        color = if (locked) Ok.copy(alpha = 0.15f) else Accent.copy(alpha = 0.15f),
        border = BorderStroke(1.dp, SurfaceStroke),
    ) {
        Icon(
            imageVector = if (locked) Icons.Outlined.Lock else Icons.Outlined.LockOpen,
            contentDescription = if (locked) "На охране" else "Снято с охраны",
            tint = if (locked) Ok else Accent,
            modifier = Modifier.padding(10.dp).size(22.dp),
        )
    }
}
