package com.eva.inc.pandora.unofficial.ui.tracks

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
import androidx.compose.material.icons.outlined.Map
import androidx.compose.material.icons.outlined.Route
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.unit.dp
import com.eva.inc.pandora.unofficial.core.DemoTracks
import com.eva.inc.pandora.unofficial.core.PandoraRepository
import com.eva.inc.pandora.unofficial.core.TrackListItem
import com.eva.inc.pandora.unofficial.core.TracksPaging
import com.eva.inc.pandora.unofficial.ui.components.EmptyState
import com.eva.inc.pandora.unofficial.ui.components.HavalCard
import com.eva.inc.pandora.unofficial.ui.components.PagedLazyColumn
import com.eva.inc.pandora.unofficial.ui.components.rememberPagedState
import com.eva.inc.pandora.unofficial.ui.theme.Accent
import com.eva.inc.pandora.unofficial.ui.theme.Graphite
import com.eva.inc.pandora.unofficial.ui.theme.Ok
import com.eva.inc.pandora.unofficial.ui.theme.TextPrimary
import com.eva.inc.pandora.unofficial.ui.theme.TextSecondary
import com.eva.inc.pandora.unofficial.ui.theme.TextTertiary

/**
 * Треки: список поездок из /api/tracks/list (id, start/end ISO-строки, len в км,
 * speed, start_x/start_y/end_x/end_y в градусах * 1e6). Сервер отдаёт весь список
 * сразу, поэтому он режется на страницы по 20 здесь (TracksPaging), а список
 * подгружается по мере прокрутки. Точки маршрута /api/tracks/data сейчас не
 * отдаются сервером (500), поэтому рисуем линию start→end по координатам поездки.
 */
@Composable
fun TracksScreen(
    repository: PandoraRepository,
    deviceId: Long?,
    preview: Boolean,
) {
    // Ключи: демо ↔ реальный режим и устройство; при смене состояние пересоздаётся.
    val state = rememberPagedState(
        preview, deviceId, repository,
        keyOf = { t: TrackListItem -> TracksPaging.key(t) },
        fetchPage = { to: Long? ->
            when {
                preview -> DemoTracks.page(to)
                deviceId == null -> emptyList()
                else -> repository.trackListPage(deviceId, to)
            }
        },
        nextCursor = { page, cursor ->
            if (preview) DemoTracks.nextTo(page, cursor) else TracksPaging.nextTo(page, cursor)
        },
    )

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Graphite)
            .padding(horizontal = 20.dp),
    ) {
        Spacer(Modifier.height(16.dp))
        Text("Треки", style = MaterialTheme.typography.headlineSmall, color = TextPrimary)
        Spacer(Modifier.height(4.dp))
        Text("История перемещений автомобиля", style = MaterialTheme.typography.bodySmall, color = TextTertiary)
        Spacer(Modifier.height(16.dp))

        when {
            state.loadingFirst -> Box(Modifier.fillMaxWidth().padding(32.dp), contentAlignment = Alignment.Center) {
                CircularProgressIndicator(color = Accent)
            }
            state.error != null -> EmptyState(Icons.Outlined.Map, "Не удалось загрузить", state.error)
            state.items.isEmpty() && state.endReached ->
                EmptyState(Icons.Outlined.Route, "Треков нет", "Здесь появятся поездки автомобиля")
            else -> PagedLazyColumn(
                state = state,
                endLabel = "Больше треков нет",
                modifier = Modifier.fillMaxSize(),
            ) { t -> TrackCard(t) }
        }
    }
}

@Composable
private fun TrackCard(track: TrackListItem) {
    HavalCard {
        Column(Modifier.padding(16.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    Modifier
                        .size(40.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(Ok.copy(alpha = 0.14f)),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(Icons.Outlined.Route, contentDescription = null, tint = Ok, modifier = Modifier.size(20.dp))
                }
                Spacer(Modifier.width(12.dp))
                Column(Modifier.weight(1f)) {
                    Text(
                        text = trackTitle(track.start, track.end),
                        style = MaterialTheme.typography.titleSmall,
                        color = TextPrimary,
                    )
                    Text(
                        text = listOfNotNull(
                            track.len?.let { "%.1f км".format(it) },
                            track.speed?.let { "макс %.0f км/ч".format(it) },
                        ).joinToString(" · "),
                        style = MaterialTheme.typography.bodySmall,
                        color = TextSecondary,
                    )
                }
                Text(
                    text = track.points?.takeIf { it > 0 }?.let { "$it тчк" } ?: "",
                    style = MaterialTheme.typography.bodySmall,
                    color = TextTertiary,
                )
            }
            if (track.startX != null && track.startY != null && track.endX != null && track.endY != null) {
                Spacer(Modifier.height(12.dp))
                TrackRouteLine(track)
            }
        }
    }
}

/** Линия маршрута: нормализуем start/end координаты (градусы * 1e6) в прямоугольник. */
@Composable
private fun TrackRouteLine(track: TrackListItem) {
    val sx = (track.startX ?: return) / 1e6
    val sy = (track.startY ?: return) / 1e6
    val ex = (track.endX ?: return) / 1e6
    val ey = (track.endY ?: return) / 1e6
    val minX = minOf(sx, ex)
    val maxX = maxOf(sx, ex)
    val minY = minOf(sy, ey)
    val maxY = maxOf(sy, ey)
    val spanX = (maxX - minX).takeIf { it > 1e-9 } ?: 1e-9
    val spanY = (maxY - minY).takeIf { it > 1e-9 } ?: 1e-9

    androidx.compose.foundation.Canvas(
        modifier = Modifier
            .fillMaxWidth()
            .height(96.dp)
            .clip(RoundedCornerShape(14.dp))
            .background(com.eva.inc.pandora.unofficial.ui.theme.CardDark),
    ) {
        val w = size.width
        val h = size.height
        val pad = 16f
        fun px(x: Double) = pad + ((x - minX) / spanX).toFloat() * (w - 2 * pad)
        fun py(y: Double) = pad + (1f - ((y - minY) / spanY).toFloat()) * (h - 2 * pad)
        val p1 = androidx.compose.ui.geometry.Offset(px(sx), py(sy))
        val p2 = androidx.compose.ui.geometry.Offset(px(ex), py(ey))
        drawLine(color = Accent, start = p1, end = p2, strokeWidth = 4f)
        drawCircle(color = Ok, radius = 7f, center = p1)
        drawCircle(color = Accent, radius = 7f, center = p2)
    }
}

private fun trackTitle(start: String?, end: String?): String {
    fun fmt(s: String?): String? {
        if (s.isNullOrBlank()) return null
        // "2025-04-03T17:18:56Z" -> "03.04 17:18"
        val d = s.take(10).split("-")
        val t = s.substringAfter('T').take(5)
        return if (d.size == 3) "${d[2]}.${d[1]} $t" else s
    }
    val a = fmt(start)
    val b = fmt(end)
    return when {
        a != null && b != null -> "$a — $b"
        a != null -> a
        else -> "Поездка"
    }
}
