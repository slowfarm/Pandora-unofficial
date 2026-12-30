package com.eva.inc.pandora.unofficial.ui.events

import androidx.compose.foundation.background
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AccessTime
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.eva.inc.pandora.unofficial.core.LentaEvent
import com.eva.inc.pandora.unofficial.core.demoEvents
import com.eva.inc.pandora.unofficial.core.LentaItem
import com.eva.inc.pandora.unofficial.core.LentaPaging
import com.eva.inc.pandora.unofficial.core.PandoraRepository
import com.eva.inc.pandora.unofficial.ui.components.EmptyState
import com.eva.inc.pandora.unofficial.ui.components.HavalCard
import com.eva.inc.pandora.unofficial.ui.components.rememberPagedState
import com.eva.inc.pandora.unofficial.ui.components.PagedLazyColumn
import com.eva.inc.pandora.unofficial.ui.theme.Accent
import com.eva.inc.pandora.unofficial.ui.theme.Danger
import com.eva.inc.pandora.unofficial.ui.theme.Graphite
import com.eva.inc.pandora.unofficial.ui.theme.Info
import com.eva.inc.pandora.unofficial.ui.theme.Ok
import com.eva.inc.pandora.unofficial.ui.theme.TextPrimary
import com.eva.inc.pandora.unofficial.ui.theme.TextSecondary
import com.eva.inc.pandora.unofficial.ui.theme.TextTertiary
import com.eva.inc.pandora.unofficial.ui.theme.Warn
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * События: лента /api/lenta, постранично по-оригинальному (HistoryViewModel):
 * from=0, limit=20, следующая страница — to = время самого старого события - 1.
 * Расшифровка eventid1/eventid2 — как в официальном приложении (EventTitles).
 */
@Composable
fun EventsScreen(
    repository: PandoraRepository,
    deviceId: Long?,
    preview: Boolean,
) {
    // Ключи: демо ↔ реальный режим и выбранное устройство. При их смене
    // состояние пересоздаётся — демо-лента не остаётся в реальном аккаунте.
    val state = rememberPagedState(
        preview, deviceId, repository,
        keyOf = { item: LentaItem -> LentaPaging.key(item) },
        fetchPage = { to: Long? ->
            if (preview) demoEvents(to)
            else if (deviceId == null) emptyList()
            else repository.lenta(deviceId, to = to)
        },
        nextCursor = { page, cursor -> LentaPaging.nextTo(page, cursor) },
    )

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Graphite)
            .padding(horizontal = 20.dp),
    ) {
        Spacer(Modifier.height(16.dp))
        Text("События", style = MaterialTheme.typography.headlineSmall, color = TextPrimary)
        Spacer(Modifier.height(4.dp))
        Text("История тревог и действий сигнализации", style = MaterialTheme.typography.bodySmall, color = TextTertiary)
        Spacer(Modifier.height(16.dp))

        when {
            state.loadingFirst -> Box(Modifier.fillMaxWidth().padding(32.dp), contentAlignment = Alignment.Center) {
                CircularProgressIndicator(color = Accent)
            }
            state.error != null -> EmptyState(Icons.Outlined.Info, "Не удалось загрузить", state.error)
            state.items.isEmpty() && state.endReached ->
                EmptyState(Icons.Outlined.AccessTime, "Событий нет", "Здесь появятся тревоги и команды")
            else -> PagedLazyColumn(
                state = state,
                endLabel = "Больше событий нет",
                modifier = Modifier.fillMaxSize(),
            ) { item -> EventRow(item) }
        }
    }
}

@Composable
internal fun EventRow(item: LentaItem) {
    val e = item.obj
    val time = e?.dtime ?: e?.time ?: item.time ?: 0L
    val isService = item.type == 1
    val id1 = if (isService) e?.type else e?.eventId1
    val id2 = if (isService) {
        if (e?.type == 5) e.values?.direction else e?.values?.event
    } else {
        e?.eventId2
    }
    val title = EventTitles.sessionTitle(item.type, id1, e?.sessionText) ?: EventTitles.UNKNOWN
    val subtitle = EventTitles.subtitle(item.type, id1, id2)
    val color = eventColor(item.type, id1)

    HavalCard {
        Row(
            modifier = Modifier.padding(14.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(
                Modifier
                    .size(40.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(color.copy(alpha = 0.14f)),
                contentAlignment = Alignment.Center,
            ) {
                Box(
                    Modifier
                        .size(10.dp)
                        .clip(RoundedCornerShape(50))
                        .background(color),
                )
            }
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleSmall,
                    color = TextPrimary,
                )
                if (subtitle != null) {
                    Spacer(Modifier.height(2.dp))
                    Text(
                        text = subtitle,
                        style = MaterialTheme.typography.bodySmall,
                        color = TextSecondary,
                    )
                }
                if (!isService) {
                    telemetryLine(e)?.let {
                        Spacer(Modifier.height(2.dp))
                        Text(
                            text = it,
                            style = MaterialTheme.typography.bodySmall,
                            color = TextSecondary,
                        )
                    }
                }
            }
            Text(
                text = if (time > 0) formatTime(time) else "",
                style = MaterialTheme.typography.bodySmall,
                color = TextTertiary,
            )
        }
    }
}

private fun telemetryLine(e: LentaEvent?): String? {
    if (e == null) return null
    val parts = buildList {
        e.speed?.takeIf { it > 0f }?.let { add("%.0f км/ч".format(it)) }
        e.voltage?.let { add("%.1f В".format(it)) }
        e.fuel?.let { add("топливо $it%") }
        e.cabinTemp?.let { add("салон $it°") }
        e.outTemp?.let { add("улица $it°") }
    }
    return parts.takeIf { it.isNotEmpty() }?.joinToString(" · ")
}

private fun eventColor(type: Int?, id1: Int?): Color = when {
    type == 1 -> Info
    id1 == 3 || id1 == 10 || id1 == 34 || id1 == 16 || id1 == 6 -> Danger
    id1 == 2 || id1 == 17 || id1 == 19 || id1 == 13 -> Warn
    id1 == 1 || id1 == 4 || id1 == 32 -> Ok
    else -> Info
}

internal fun formatTime(ts: Long): String {
    // dtime в API — секунды или миллисекунды: нормализуем.
    val millis = if (ts < 10_000_000_000L) ts * 1000 else ts
    return SimpleDateFormat("dd.MM HH:mm", Locale("ru")).format(Date(millis))
}


