package com.eva.inc.pandora.unofficial.ui.main

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Bolt
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.Remove
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.MyLocation
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.ChevronRight
import androidx.compose.material.icons.outlined.DirectionsCar
import androidx.compose.material.icons.outlined.ExpandLess
import androidx.compose.material.icons.outlined.ExpandMore
import androidx.compose.material.icons.outlined.LightMode
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.LockOpen
import androidx.compose.material.icons.outlined.NearMe
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material.icons.outlined.SwapHoriz
import androidx.compose.material.icons.outlined.Logout
import androidx.compose.material.icons.outlined.PowerSettingsNew
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.Thermostat
import androidx.compose.material.icons.outlined.VolumeUp
import androidx.compose.material.icons.outlined.VerifiedUser
import androidx.compose.material.icons.outlined.Security
import androidx.compose.material.icons.outlined.Build
import androidx.compose.material.icons.outlined.GppGood
import androidx.compose.material.icons.outlined.BatterySaver
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import kotlinx.coroutines.flow.distinctUntilChanged
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.foundation.Image
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.res.imageResource
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.sp
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.window.Dialog
import kotlin.math.roundToInt
import kotlin.math.log2
import kotlin.math.pow
import coil3.compose.AsyncImage
import com.eva.inc.pandora.unofficial.R
import com.eva.inc.pandora.unofficial.core.Commands
import com.eva.inc.pandora.unofficial.core.DeviceDto
import com.eva.inc.pandora.unofficial.core.DeviceState
import com.eva.inc.pandora.unofficial.core.StatusDto
import com.eva.inc.pandora.unofficial.ui.components.ActionTile
import com.eva.inc.pandora.unofficial.ui.components.EmptyState
import com.eva.inc.pandora.unofficial.ui.components.StatusPill
import com.eva.inc.pandora.unofficial.ui.theme.Accent
import com.eva.inc.pandora.unofficial.ui.theme.AccentDim
import com.eva.inc.pandora.unofficial.ui.theme.CardDark
import com.eva.inc.pandora.unofficial.ui.theme.CardDark2
import com.eva.inc.pandora.unofficial.ui.theme.Danger
import com.eva.inc.pandora.unofficial.ui.theme.Graphite
import com.eva.inc.pandora.unofficial.ui.theme.Ok
import com.eva.inc.pandora.unofficial.ui.theme.SurfaceStroke
import com.eva.inc.pandora.unofficial.ui.theme.TextPrimary
import com.eva.inc.pandora.unofficial.ui.theme.TextSecondary
import com.eva.inc.pandora.unofficial.ui.theme.TextTertiary
import com.eva.inc.pandora.unofficial.ui.theme.Warn

/**
 * Главный экран, повторяющий композицию GWM:
 *  1) шапка: имя авто капсом + иконка «состояние авто» + кнопка;
 *  2) hero: крупное «фото» авто (реальные фото Pandora по device.photo, иначе градиент);
 *  3) крупная метрика (топливо / пробег);
 *  4) строка-состояние с числом в чёрном кружке;
 *  5) «Панель быстрого доступа» с рядом 4 плиток и «Больше» — доп. плитки + «Редактировать»;
 *  6) 2-колоночные карточки (местоположение → карта, телеметрия);
 *  7) toast по центру после команды.
 *
 * Внутри — только функции Pandora: команды, статус, телеметрия, карта.
 */
@Composable
fun HomeScreen(
    state: MainUiState,
    onRefresh: () -> Unit,
    onCommand: (Int) -> Unit,
    onSelectDevice: (DeviceDto) -> Unit,
    onLogout: () -> Unit,
    carImage: String? = null,
    onChangeCarImage: (String?) -> Unit = {},
    quickOrder: List<String> = QuickItems.defaultOrder,
    onQuickOrderChange: (List<String>) -> Unit = {},
) {
    var showMap by remember { mutableStateOf(false) }
    var showCarState by remember { mutableStateOf(false) }
    // Локальный порядок плиток; ключ не привязан к параметру, иначе сохранение
    // в сессию (пересборка) сбрасывало бы раскладку и режим редактирования.
    var orderState by remember { mutableStateOf(quickOrder) }
    // Диалог со списком событий счётчика (нижний лист). Сама строка-состояние
    // теперь прокручивается вместе со списком.
    var showStateEvents by remember { mutableStateOf(false) }
    // Тулбар (шапка + «машина») сворачивается при прокрутке вниз и
    // разворачивается при возврате к началу списка — кнопка «Больше» его
    // больше не трогает.
    var toolbarCollapsed by remember { mutableStateOf(false) }
    // Раскрыта ли «Панель быстрого доступа» (кнопка «Больше») — на тулбар не влияет.
    var quickPanelExpanded by remember { mutableStateOf(false) }
    val listScroll = rememberScrollState()
    // Без порогов: любая прокрутка вниз (offset > 0) сворачивает тулбар,
    // возврат к верху списка (offset == 0) — разворачивает.
    LaunchedEffect(listScroll) {
        snapshotFlow { listScroll.value }
            .distinctUntilChanged()
            .collect { offset -> toolbarCollapsed = offset > 0 }
    }

    Box(Modifier.fillMaxSize().background(Graphite)) {
        Column(Modifier.fillMaxSize()) {
            // Тулбар закреплён сверху и не скроллится вместе со списком.
            TopHeader(
                deviceName = state.currentDevice?.name ?: state.currentDevice?.model,
                demo = state.demo,
                wsConnected = state.wsConnected,
                collapsed = toolbarCollapsed,
                onInfo = { showCarState = true },
                onLogout = onLogout,
            )
            // «Тулбар» (заголовок + контейнер с машиной) закреплён сверху,
            // скроллится только список под ним.
            state.currentDevice?.let { device ->
                if (!(state.loading && state.devices.isEmpty()) &&
                    state.error == null && state.devices.isNotEmpty()
                ) {
                    Hero(
                        device = device,
                        status = state.status,
                        state = state.state,
                        synced = state.lastSync > 0,
                        carImage = carImage,
                        onChangeCarImage = onChangeCarImage,
                        collapsed = toolbarCollapsed,
                        events = state.events,
                    )
                }
            }
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
                    .verticalScroll(listScroll),
            ) {
                // Отступ от «тулбара» (шапка + машина) до строки состояния/панели:
                // в свёрнутом тулбаре он больше, чтобы строка «На охране» не
                // прилипала к карточке машины.
                Spacer(Modifier.height(if (toolbarCollapsed) 16.dp else 12.dp))
            when {
                state.loading && state.devices.isEmpty() -> LoadingBlock()
                state.error != null && state.devices.isEmpty() -> EmptyState(
                    icon = Icons.Outlined.DirectionsCar,
                    title = "Не удалось загрузить",
                    subtitle = state.error,
                )
                state.devices.isEmpty() -> EmptyState(
                    icon = Icons.Outlined.DirectionsCar,
                    title = "Нет автомобилей",
                    subtitle = "Автомобили не найдены в аккаунте",
                )
                else -> {
                    val device = state.currentDevice
                    if (device != null) {
                                                // Строка-состояние с числом, как «(1) Дверь багажника открыта» в GWM.
                        // Нажатие открывает диалог со списком событий своей сессии.
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp)
                                .clip(RoundedCornerShape(16.dp))
                                .background(CardDark)
                                .border(1.dp, SurfaceStroke, RoundedCornerShape(16.dp))
                                .clickable { showStateEvents = true }
                                .padding(horizontal = 14.dp, vertical = 14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            val (_, summary) = stateOpenings(state.state)
                            val eventCount = state.events.size
                            Box(
                                Modifier.size(26.dp).background(
                                    if (state.state?.alarm == true) Danger else TextPrimary, CircleShape
                                ),
                                contentAlignment = Alignment.Center,
                            ) {
                                Text(
                                    text = eventCount.toString(),
                                    color = Color.White,
                                    style = MaterialTheme.typography.labelMedium,
                                )
                            }
                            Spacer(Modifier.width(12.dp))
                            Text(
                                text = summary.ifEmpty { "События" },
                                style = MaterialTheme.typography.titleMedium,
                                color = TextPrimary,
                                modifier = Modifier.weight(1f),
                            )
                            if (state.state?.alarm == true) {
                                StatusPill(text = "Тревога", color = Danger)
                            }
                        }
                        Spacer(Modifier.height(12.dp))
                        QuickAccess(
                            state = state.state,
                            sending = state.commandSending,
                            online = isOnline(state.status),
                            onCommand = onCommand,
                            order = orderState,
                            onReorder = { orderState = it; onQuickOrderChange(it) },
                            expanded = quickPanelExpanded,
                            onExpandedChange = { quickPanelExpanded = it },
                        )
                        Spacer(Modifier.height(18.dp))
                        CardsRow(
                            status = state.status,
                            state = state.state,
                            onOpenMap = { showMap = true },
                        )
                        // Давление в шинах по CAN — как в оригинальной Pandora: карточка
                        // видна всегда, без данных показывает «--» (как TPMS-экран оригинала).
                        Spacer(Modifier.height(10.dp))
                        TirePressureCard(can = state.status?.canData)
                    }
                    if (state.devices.size > 1) {
                        Spacer(Modifier.height(18.dp))
                        Text(
                            "Мой автопарк",
                            style = MaterialTheme.typography.titleMedium,
                            color = TextPrimary,
                            modifier = Modifier.padding(horizontal = 20.dp),
                        )
                        Spacer(Modifier.height(8.dp))
                        state.devices.forEach { d ->
                            DeviceRow(
                                device = d,
                                selected = d.id == state.currentDevice?.id,
                                onClick = { onSelectDevice(d) },
                            )
                            Spacer(Modifier.height(8.dp))
                        }
                    }
                    Spacer(Modifier.height(24.dp))
                }
            }
            }
        }

        if (showStateEvents) {
            EventsBottomSheet(events = state.events, onDismiss = { showStateEvents = false })
        }

        // GWM-стиль: всплывающее сообщение по центру экрана после команды.
        state.commandResult?.let { text ->
            Box(
                modifier = Modifier.fillMaxSize().padding(horizontal = 32.dp),
                contentAlignment = Alignment.Center,
            ) {
                Box(
                    modifier = Modifier
                        .background(Color(0xFF3A3F47).copy(alpha = 0.92f), RoundedCornerShape(14.dp))
                        .padding(horizontal = 24.dp, vertical = 16.dp),
                ) {
                    Text(
                        text = text,
                        style = MaterialTheme.typography.titleMedium,
                        color = Color.White,
                        textAlign = TextAlign.Center,
                    )
                }
            }
        }
    }

    if (showCarState) {
        CarStateDialog(status = state.status, device = state.currentDevice, state = state.state, onDismiss = { showCarState = false })
    }

    if (showMap) {
        val st = state.status
        val lat = st?.x
        val lon = st?.y
        if (lat != null && lon != null) {
            MapDialog(lat = lat, lon = lon, onDismiss = { showMap = false })
        } else {
            showMap = false
        }
    }
}

/** Шапка GWM: «HAVAL DARGO» + иконка состояния + кнопка справа. */
@Composable
private fun TopHeader(
    deviceName: String?,
    demo: Boolean,
    wsConnected: Boolean,
    onInfo: () -> Unit,
    onLogout: () -> Unit,
    collapsed: Boolean = false,
) {
    // Toolbar как в GWM: остаётся на месте всегда (при «Больше» сворачивается
    // не он, а hero с машиной), см. Hero(collapsed=...).
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(60.dp)
            .padding(start = 20.dp, end = 16.dp, top = 4.dp, bottom = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = (deviceName ?: "PANDORA").uppercase(),
            style = MaterialTheme.typography.titleLarge.copy(
                fontWeight = FontWeight.SemiBold,
                fontSize = 21.sp,
                letterSpacing = 0.6.sp,
            ),
            color = TextPrimary,
            maxLines = 1,
            modifier = Modifier.weight(1f),
        )
        // Иконка «состояние автомобиля» в мягкой круглой подложке.
        Box(
            modifier = Modifier
                .size(40.dp)
                .clip(CircleShape)
                .background(CardDark)
                .border(1.dp, SurfaceStroke, CircleShape)
                .clickable(onClick = onInfo),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                imageVector = Icons.Outlined.DirectionsCar,
                contentDescription = "Состояние автомобиля",
                tint = if (wsConnected || demo) Accent else TextTertiary,
                modifier = Modifier.size(22.dp),
            )
        }
        Spacer(Modifier.width(10.dp))
        // Правая кнопка как в GWM — текст в рамке, автоподстройка по тексту.
        Box(
            modifier = Modifier
                .clip(RoundedCornerShape(50))
                .clickable(onClick = onLogout)
                .border(1.dp, TextPrimary.copy(alpha = 0.35f), RoundedCornerShape(50))
                .padding(horizontal = 14.dp, vertical = 8.dp),
        ) {
            Text(
                text = if (demo) "Выйти из демо-режима" else "Выйти",
                style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Medium),
                color = TextPrimary,
                maxLines = 1,
            )
        }
    }
}

/** Hero: «фото» авто + крупная метрика + строка состояния + место. */
@Composable
private fun Hero(
    device: DeviceDto,
    status: StatusDto?,
    state: DeviceState?,
    synced: Boolean,
    carImage: String? = null,
    onChangeCarImage: (String?) -> Unit = {},
    collapsed: Boolean = false,
    events: List<com.eva.inc.pandora.unofficial.core.LentaItem> = emptyList(),
) {
    val fuel = status?.fuel?.takeIf { it > 0 }
    val bigValue = fuel ?: status?.mileage?.toInt()
    var showSkinPicker by remember { mutableStateOf(false) }

    // Панель «Панель быстрого доступа» свёрнута (collapsed = false) — hero
    // развёрнут: высокий, машина крупная по центру под блоком топлива, кнопка
    // смены авто видна. Панель раскрыта (collapsed = true) — hero сжат: машина
    // меньше, у правого края карточки, на уровне показателей топлива, кнопки нет.
    // Высота блока показателей (число + иконки + шкала), измеряется на лету.
    var metricHeightPx by remember { mutableStateOf(0) }
    // Высота блока показателей вместе с чипом «Парковка» — при сжатии он
    // остаётся видимым, поэтому сворачиваемся до этой высоты, а не только шкалы.
    var metricWithChipPx by remember { mutableStateOf(0) }
    // Отступ блока от верха карточки — одинаковый в обоих состояниях (прибит к верху).
    val heroTopPadding = 14.dp
    // Свёрнутая карточка сжимается ровно до высоты блока (с чипом) + отступы сверху и снизу.
    val collapsedHeight = with(LocalDensity.current) {
        val h = if (metricWithChipPx > 0) metricWithChipPx else metricHeightPx
        h / density + heroTopPadding.value * 2
    }.dp
    val heroHeight by androidx.compose.animation.core.animateDpAsState(
        targetValue = if (collapsed) collapsedHeight else 256.dp,
        animationSpec = androidx.compose.animation.core.tween(300),
        label = "heroHeight",
    )
    val heroCarSize by androidx.compose.animation.core.animateDpAsState(
        targetValue = if (collapsed) 70.dp else 184.dp,
        animationSpec = androidx.compose.animation.core.tween(300),
        label = "heroCarSize",
    )
    // Блок показателей (число, иконки, шкала) НЕ меняет размер при сворачивании
    // карточки — фиксированные размеры, блок только переезжает по вертикали.
    val heroValueSize = 44f
    val heroLabelSize = 14f
    val barWidth = 72.dp
    val heroIconScale = 1f
    // Сжатое состояние: машина (70dp) по высоте подогнана под блок топлива,
    // который остаётся стандартного размера (22sp / 11sp / шкала 56dp / иконки).
    // 1 — свёрнуто (машина справа), 0 — развёрнуто (машина по центру).
    val carCollapsed by androidx.compose.animation.core.animateFloatAsState(
        targetValue = if (collapsed) 1f else 0f,
        animationSpec = androidx.compose.animation.core.tween(300),
        label = "carCollapsed",
    )

    Column(Modifier.fillMaxWidth()) {
        // «Тулбар»-карточка: скруглённый градиентный блок с машиной.
        // Фон рисуется скруглённым, содержимое клипуется по карточке — машина
        // при сжатии уезжает вправо, но не выходит за её пределы.
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(heroHeight)
                .drawWithContent {
                    clipPath(
                        androidx.compose.ui.graphics.Path().apply {
                            addRoundRect(
                                androidx.compose.ui.geometry.RoundRect(
                                    androidx.compose.ui.geometry.Rect(
                                        left = 16.dp.toPx(), top = 0f,
                                        right = size.width - 16.dp.toPx(), bottom = size.height,
                                    ),
                                    androidx.compose.ui.geometry.CornerRadius(24.dp.toPx()),
                                )
                            )
                        }
                    ) { this@drawWithContent.drawContent() }
                }
                .drawBehind {
                    val inset = 16.dp.toPx()
                    val rounded = androidx.compose.ui.geometry.CornerRadius(24.dp.toPx())
                    val rect = androidx.compose.ui.geometry.Rect(
                        left = inset, top = 0f, right = size.width - inset, bottom = size.height,
                    )
                    drawRoundRect(
                        brush = Brush.linearGradient(
                            colors = listOf(
                                Color(0xFFE4EEFF),
                                Color(0xFFEFF5FF),
                                Color(0xFFF7FAFF),
                            ),
                            start = Offset.Zero,
                            end = Offset(1400f, 900f),
                        ),
                        topLeft = rect.topLeft,
                        size = rect.size,
                        cornerRadius = rounded,
                    )
                    drawRoundRect(
                        color = Color(0x1A2F6BFF),
                        topLeft = rect.topLeft,
                        size = rect.size,
                        cornerRadius = rounded,
                        style = androidx.compose.ui.graphics.drawscope.Stroke(width = 1.dp.toPx()),
                    )
                },
            contentAlignment = Alignment.Center,
        ) {
            // Мягкое световое пятно под машиной.
            Box(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp)
                    .height(72.dp)
                    .clip(RoundedCornerShape(bottomStart = 24.dp, bottomEnd = 24.dp))
                    .background(
                        Brush.verticalGradient(
                            listOf(Color.Transparent, Color(0x142F6BFF))
                        )
                    ),
            )
            val photo = device.photo?.takeIf { it.isNotBlank() && it != "default" }
            if (photo != null) {
                // Реальное фото машины Pandora поверх градиента как у GWM.
                AsyncImage(
                    model = "https://pro.p-on.ru/images/avatars/$photo.jpg",
                    contentDescription = null,
                    modifier = Modifier.fillMaxSize(),
                )
            } else {
                // Скин машины из оригинального Pandora (как SkinTypes), можно сменить.
                val skin = CarSkin.byKey(carImage)
                val skinRes = skin.res
                if (skinRes != null) {
                    val bitmap = androidx.compose.ui.graphics.ImageBitmap.imageResource(id = skinRes)
                    val car = heroCarSize
                    val carPx = with(LocalDensity.current) { car.toPx() }
                    // Позиция машины в координатах карточки (отступ карточки от краёв
                    // экрана — 16dp):
                    //  • развёрнуто — по центру карточки, нижний край у низа карточки,
                    //    под всем блоком статистики топлива;
                    //  • свёрнуто — у правого края карточки (с тем же отступом 16dp),
                    //    по вертикали на уровне показателей топлива (верхняя часть).
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .drawBehind {
                                val insetPx = 16.dp.toPx()
                                val gapPx = 12.dp.toPx()
                                val xCenter = (size.width - carPx) / 2f
                                val xRight = size.width - insetPx - gapPx - carPx
                                val x = xCenter + (xRight - xCenter) * carCollapsed
                                val yBottom = size.height - carPx - 6.dp.toPx()
                                // Сжато: машина по центру карточки — отступы сверху и
                                // снизу одинаковые (блок топлива сверху и машина снизу
                                // соответственно).
                                val yMiddle = (size.height - carPx) / 2f
                                val y = yBottom + (yMiddle - yBottom) * carCollapsed
                                drawImage(
                                    image = bitmap,
                                    dstOffset = IntOffset(x.roundToInt(), y.roundToInt()),
                                    dstSize = IntSize(carPx.roundToInt(), carPx.roundToInt()),
                                    filterQuality = FilterQuality.High,
                                )
                            },
                    )
                }
                // «Без скина» — картинку не показываем вовсе.
                // Кнопка выбора скина — только в развёрнутом hero (свёрнутый тулбар её прячет).
                if (!collapsed) {
                    Box(
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .padding(top = 10.dp, end = 26.dp)
                            .size(36.dp)
                            .clip(CircleShape)
                            .background(Color(0xF2FFFFFF))
                            .border(1.dp, Color(0x1A2F6BFF), CircleShape)
                            .clickable { showSkinPicker = true },
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            Icons.Outlined.SwapHoriz,
                            contentDescription = "Сменить вид автомобиля",
                            tint = Accent,
                            modifier = Modifier.size(20.dp),
                        )
                    }
                }
            }

            // Крупная метрика слева сверху, как «254 км Запас хода» в GWM.
            // Прибита к верхнему углу карточки в обоих состояниях; при сворачивании
            // карточка сжимается до высоты блока + одинаковые отступы сверху и снизу,
            // поэтому блок остаётся по центру по вертикали.
            Column(
                modifier = Modifier
                    .align(Alignment.TopStart)
                    .padding(start = 34.dp, top = heroTopPadding)
                    .onSizeChanged { metricWithChipPx = it.height },
            ) {
                Row(verticalAlignment = Alignment.Bottom) {
                    Text(
                        text = bigValue?.toString() ?: "—",
                        style = MaterialTheme.typography.displaySmall.copy(
                            fontSize = heroValueSize.sp,
                            fontWeight = FontWeight.SemiBold,
                        ),
                        color = TextPrimary,
                    )
                    Spacer(Modifier.width(8.dp))
                    Column(Modifier.padding(bottom = 10.dp)) {
                        Text(
                            text = if (fuel != null) "Топливо" else "Пробег",
                            style = MaterialTheme.typography.bodyMedium.copy(fontSize = heroLabelSize.sp),
                            color = TextSecondary,
                        )
                        Text(
                            text = if (fuel != null) "%" else "км",
                            style = MaterialTheme.typography.bodyMedium.copy(fontSize = heroLabelSize.sp),
                            color = TextSecondary,
                        )
                    }
                }
                Spacer(Modifier.height(2.dp))
                // Индикатор как в GWM: полоски связи + капля топлива + шкала уровня.
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Image(
                        painter = painterResource(id = R.drawable.ic_signal_bars),
                        contentDescription = "Связь",
                        modifier = Modifier.size(width = 20.dp * heroIconScale, height = 16.dp * heroIconScale),
                    )
                    Spacer(Modifier.width(8.dp))
                    Image(
                        painter = painterResource(id = R.drawable.ic_fuel_drop),
                        contentDescription = "Топливо",
                        modifier = Modifier.size(16.dp * heroIconScale),
                    )
                    Spacer(Modifier.width(8.dp))
                    Box(
                        Modifier
                            .width(barWidth)
                            .height(4.dp * heroIconScale)
                            .background(SurfaceStroke, RoundedCornerShape(2.dp)),
                    ) {
                        Box(
                            Modifier
                                .fillMaxWidth((fuel ?: (status?.gsmLevel?.let { it * 20 } ?: 0)) / 100f)
                                .height(4.dp * heroIconScale)
                                .background(Accent, RoundedCornerShape(2.dp)),
                        )
                    }
                }
                // Чип «Парковка» — сразу под шкалой топлива, внутри тулбар-карточки,
                // слева (тот же отступ 34dp, что у иконки со ступеньками связи).
                // Видим и в свёрнутом тулбаре.
                Spacer(Modifier.height(if (collapsed) 4.dp else 8.dp))
                ParkingChip(status = status, compact = collapsed)
            }

            if (!synced) {
                CircularProgressIndicator(
                    modifier = Modifier.align(Alignment.BottomStart).padding(start = 34.dp, bottom = 12.dp).size(18.dp),
                    strokeWidth = 2.dp,
                    color = TextTertiary,
                )
            }
        }

        if (showSkinPicker) {
            CarSkinDialog(current = carImage, onPick = { onChangeCarImage(it) }, onDismiss = { showSkinPicker = false })
        }

    }
}

/**
 * «Парковка» (или «Местонахождение недоступно») под шкалой топлива.
 * Без фона/обводки и внутренних отступов: выровнена по левому краю
 * блока показателей (34dp от края экрана — как иконка связи).
 */
@Composable
private fun ParkingChip(status: StatusDto?, compact: Boolean = false) {
    val hasLocation = status?.x != null && status?.y != null
    Text(
        text = if (hasLocation) "Парковка" else "Местонахождение недоступно",
        style = MaterialTheme.typography.bodyMedium,
        color = if (hasLocation) Accent else TextSecondary,
    )
}

/**
 * BottomSheet со списком событий ленты (то, что считает счётчик строки состояния).
 * Строки — те же, что во вкладке «События» (EventRow), с временем и заголовком.
 */
@OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class)
@Composable
private fun EventsBottomSheet(
    events: List<com.eva.inc.pandora.unofficial.core.LentaItem>,
    onDismiss: () -> Unit,
) {
    androidx.compose.material3.ModalBottomSheet(
        onDismissRequest = onDismiss,
        containerColor = CardDark,
        contentColor = TextPrimary,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp)
                .padding(bottom = 24.dp),
        ) {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Text(
                    "События",
                    style = MaterialTheme.typography.titleMedium,
                    color = TextPrimary,
                    modifier = Modifier.weight(1f),
                )
                Text(
                    "Всего: ${events.size}",
                    style = MaterialTheme.typography.bodySmall,
                    color = TextTertiary,
                )
            }
            Spacer(Modifier.height(10.dp))
            if (events.isEmpty()) {
                Text(
                    "Событий пока нет",
                    style = MaterialTheme.typography.bodyMedium,
                    color = TextSecondary,
                )
                Spacer(Modifier.height(4.dp))
                Text(
                    "Здесь появятся события, которые произойдут, пока приложение открыто",
                    style = MaterialTheme.typography.bodySmall,
                    color = TextTertiary,
                )
            } else {
                androidx.compose.foundation.lazy.LazyColumn(
                    modifier = Modifier.fillMaxWidth().heightIn(max = 440.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    items(events.size) { index ->
                        com.eva.inc.pandora.unofficial.ui.events.EventRow(events[index])
                    }
                }
            }
        }
    }
}

/** Диалог выбора вида (скина) автомобиля — как в настройках оригинального Pandora. */
@Composable
private fun CarSkinDialog(current: String?, onPick: (String) -> Unit, onDismiss: () -> Unit) {
    Dialog(onDismissRequest = onDismiss) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(24.dp))
                .background(CardDark)
                .padding(16.dp),
        ) {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Text(
                    "Вид автомобиля",
                    style = MaterialTheme.typography.titleMedium,
                    color = TextPrimary,
                    modifier = Modifier.weight(1f),
                )
                IconButton(onClick = onDismiss, modifier = Modifier.size(32.dp)) {
                    Icon(Icons.Outlined.Close, contentDescription = "Закрыть", tint = TextSecondary)
                }
            }
            Spacer(Modifier.height(10.dp))
            LazyVerticalGrid(
                columns = GridCells.Fixed(3),
                modifier = Modifier.fillMaxWidth().heightIn(max = 460.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                items(CarSkin.entries) { skin ->
                    val selected = CarSkin.byKey(current) == skin
                    Column(
                        modifier = Modifier
                            .clip(RoundedCornerShape(14.dp))
                            .background(if (selected) AccentDim else CardDark2)
                            .clickable {
                                onPick(skin.key)
                                onDismiss()
                            }
                            .padding(8.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        val r = skin.res
                        if (r != null) {
                            Image(
                                painter = painterResource(id = r),
                                contentDescription = skin.title,
                                contentScale = ContentScale.Fit,
                                modifier = Modifier.fillMaxWidth().height(72.dp),
                            )
                        } else {
                            // «Без скина» — пустое место вместо картинки.
                            Spacer(Modifier.fillMaxWidth().height(72.dp))
                        }
                        Spacer(Modifier.height(4.dp))
                        Text(
                            skin.title,
                            style = MaterialTheme.typography.labelSmall,
                            color = if (selected) Accent else TextPrimary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
            }
        }
    }
}

/** (число, текст) для строки состояния как в GWM. */
private fun stateOpenings(state: DeviceState?): Pair<Int, String> {
    if (state == null) return 0 to "Ожидание данных"
    val items = currentStateEvents(state)
    return when {
        items.isEmpty() && state.locked -> 0 to "На охране"
        items.isEmpty() -> 0 to "Центральный замок разблокирован"
        else -> items.size to items.joinToString(", ")
    }
}

/** Список активных событий состояния (то, что входит в счётчик строки). */
private fun currentStateEvents(state: DeviceState?): List<String> {
    if (state == null) return emptyList()
    return buildList {
        if (state.alarm) add("Тревога")
        if (state.trunk) add("Дверь багажника открыта")
        if (state.hood) add("Капот открыт")
        if (state.engine) add("Двигатель запущен")
        if (state.preHeater) add("Подогрев включён")
    }
}

/** «Панель быстрого доступа»: 4 плитки + «Больше» → доп. плитки и «Редактировать». */
@Composable
private fun QuickAccess(
    state: DeviceState?,
    sending: Int?,
    online: Boolean,
    onCommand: (Int) -> Unit,
    order: List<String>,
    onReorder: (List<String>) -> Unit,
    expanded: Boolean,
    onExpandedChange: (Boolean) -> Unit,
) {
    var editing by remember { mutableStateOf(false) }
    val enabled = online && sending == null

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp)
            .clip(RoundedCornerShape(20.dp))
            .background(CardDark)
            .padding(horizontal = 12.dp, vertical = 14.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                "Панель быстрого доступа",
                style = MaterialTheme.typography.titleMedium,
                color = TextPrimary,
                modifier = Modifier.weight(1f),
            )
            Row(
                modifier = Modifier.clip(RoundedCornerShape(8.dp)).clickable {
                    // «Показать меньше» сворачивает панель и выходит из режима редактирования.
                    if (expanded) { editing = false; onExpandedChange(false) } else onExpandedChange(true)
                }.padding(4.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    if (expanded) "Показать меньше" else "Больше",
                    style = MaterialTheme.typography.bodyMedium,
                    color = TextSecondary,
                )
                Icon(
                    if (expanded) Icons.Outlined.ExpandLess else Icons.Outlined.ExpandMore,
                    contentDescription = null,
                    tint = TextSecondary,
                    modifier = Modifier.size(18.dp),
                )
            }
        }
        Spacer(Modifier.height(12.dp))

        // Свёрнуто — 4 плитки верхнего ряда; «Больше» — все плитки;
        // «Редактировать» — режим перетаскивания (плитки можно менять местами).
        val showAll = expanded || editing
        QuickAccessGrid(
            state = state,
            sending = sending,
            online = online,
            order = if (showAll) order else order.take(4),
            editing = editing,
            onReorder = onReorder,
            onCommand = onCommand,
        )

        if (showAll) {
            Spacer(Modifier.height(10.dp))
            OutlinedButton(
                onClick = { editing = !editing },
                modifier = Modifier.fillMaxWidth().height(48.dp),
                shape = RoundedCornerShape(12.dp),
                border = BorderStroke(1.dp, if (editing) Accent else SurfaceStroke),
                colors = ButtonDefaults.outlinedButtonColors(
                    contentColor = if (editing) Accent else TextPrimary,
                    containerColor = CardDark,
                ),
            ) {
                Text(if (editing) "Готово" else "Редактировать", style = MaterialTheme.typography.bodyLarge)
            }
        }
    }
}

/** Квадратная плитка-иконка как в GWM; удержание 3 сек — подтверждение команды. */
@Composable
private fun QuickTile(
    icon: ImageVector,
    title: String,
    command: Int,
    onCommand: (Int) -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    active: Boolean = false,
) {
    ActionTile(
        icon = icon,
        title = title,
        modifier = modifier.height(60.dp),
        enabled = enabled,
        highlight = active,
        onClick = { },
        onLongPress = { onCommand(command) },
        showLabel = false,
        tileBg = CardDark2,
    )
}

/** Прямоугольная доп. плитка (иконка + текст в строку), как в раскрытой панели GWM. */
@Composable
private fun ExtraTile(
    icon: ImageVector,
    title: String,
    command: Int,
    onCommand: (Int) -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
) {
    ActionTile(
        icon = icon,
        title = title,
        modifier = modifier.height(64.dp),
        enabled = enabled,
        horizontal = true,
        onClick = { },
        onLongPress = { onCommand(command) },
        tileBg = CardDark2,
    )
}

/** 2-колоночные карточки как в GWM: «Местоположение автомобиля» → карта, «Телеметрия». */
@Composable
private fun CardsRow(
    status: StatusDto?,
    state: DeviceState?,
    onOpenMap: () -> Unit,
) {
    Row(
        modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        // Левая: «Местоположение» → карта. Градиентная карточка с иконкой и стрелкой.
        Box(
            modifier = Modifier
                .weight(1f)
                .height(84.dp)
                .clip(RoundedCornerShape(16.dp))
                .background(
                    Brush.linearGradient(listOf(Color(0xFFEAF1FF), Color(0xFFDCE9FF)))
                )
                .clickable(onClick = onOpenMap)
                .padding(12.dp),
        ) {
            Column(Modifier.fillMaxSize()) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        "Местоположение",
                        style = MaterialTheme.typography.titleSmall,
                        color = TextPrimary,
                        maxLines = 1,
                        modifier = Modifier.weight(1f),
                    )
                    Icon(
                        Icons.Outlined.ChevronRight,
                        contentDescription = null,
                        tint = Accent,
                        modifier = Modifier.size(18.dp),
                    )
                }
                Spacer(Modifier.weight(1f))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        Modifier
                            .size(26.dp)
                            .clip(CircleShape)
                            .background(Accent.copy(alpha = 0.18f)),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            Icons.Outlined.DirectionsCar,
                            contentDescription = null,
                            tint = Accent,
                            modifier = Modifier.size(15.dp),
                        )
                    }
                    Spacer(Modifier.width(8.dp))
                    if (status?.x != null && status?.y != null) {
                        Text(
                            text = "%.4f, %.4f".format(status.x, status.y),
                            style = MaterialTheme.typography.bodySmall,
                            color = TextPrimary,
                            maxLines = 1,
                        )
                    } else {
                        Text("Нет координат", style = MaterialTheme.typography.bodySmall, color = TextTertiary)
                    }
                }
            }
        }
        // Правая: «Телеметрия» — 2×2 метрик с акцентами.
        Column(
            modifier = Modifier
                .weight(1f)
                .height(84.dp)
                .clip(RoundedCornerShape(16.dp))
                .background(CardDark)
                .padding(12.dp),
        ) {
            Text("Телеметрия", style = MaterialTheme.typography.titleSmall, color = TextPrimary, maxLines = 1)
            Spacer(Modifier.height(6.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                TelemetryChip("Двигатель", status?.engineTemp?.let { "$it°" } ?: "—", Modifier.weight(1f))
                TelemetryChip("АКБ", status?.voltage?.let { "%.1f В".format(it) } ?: "—", Modifier.weight(1f))
            }
        }
    }
}

@Composable
private fun TelemetryChip(label: String, value: String, modifier: Modifier = Modifier) {
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(10.dp))
            .background(CardDark2)
            .padding(horizontal = 8.dp, vertical = 6.dp),
    ) {
        Text(label, style = MaterialTheme.typography.labelSmall, color = TextTertiary, maxLines = 1)
        Text(value, style = MaterialTheme.typography.titleSmall, color = TextPrimary, maxLines = 1)
    }
}

@Composable
private fun MiniMetric(label: String, value: String, modifier: Modifier = Modifier) {
    Column(modifier) {
        Text(label, style = MaterialTheme.typography.labelSmall, color = TextTertiary, maxLines = 1)
        Text(value, style = MaterialTheme.typography.titleSmall, color = TextPrimary, maxLines = 1)
    }
}

/** online в /api/updates — флаг 0/1; в WS initial-state — timestamp последней связи. */
private fun isOnline(status: StatusDto?): Boolean {
    val v = status?.online ?: return false
    return when {
        v == 0L -> false
        v == 1L -> true
        v < 1_000_000_000L -> true
        else -> System.currentTimeMillis() / 1000 - v < 300
    }
}

@Composable
private fun DeviceRow(device: DeviceDto, selected: Boolean, onClick: () -> Unit) {
    val shape = RoundedCornerShape(16.dp)
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp)
            .clip(shape)
            .background(CardDark)
            .then(
                if (selected) Modifier.background(CardDark2) else Modifier
            )
            .clickable(onClick = onClick)
            .padding(14.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            Modifier.size(40.dp).clip(RoundedCornerShape(12.dp)).background(CardDark2),
            contentAlignment = Alignment.Center,
        ) {
            Icon(Icons.Outlined.DirectionsCar, contentDescription = null, tint = Accent, modifier = Modifier.size(20.dp))
        }
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) {
            Text(device.name ?: device.model ?: "Автомобиль", style = MaterialTheme.typography.bodyLarge, color = TextPrimary)
            Text(device.model ?: "", style = MaterialTheme.typography.bodySmall, color = TextTertiary)
        }
        if (selected) {
            Text("Текущий", style = MaterialTheme.typography.labelMedium, color = Accent)
        }
    }
}

@Composable
private fun LoadingBlock() {
    Column(
        modifier = Modifier.fillMaxWidth().padding(48.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        CircularProgressIndicator(color = Accent)
        Spacer(Modifier.height(14.dp))
        Text("Загрузка…", style = MaterialTheme.typography.bodyMedium, color = TextSecondary)
    }
}

/** Карта на osmdroid MapView: настоящие тайлы, свайпы, пинч-зум, метка машины. */
@Composable
private fun MapDialog(lat: Double, lon: Double, onDismiss: () -> Unit) {
    val ctx = androidx.compose.ui.platform.LocalContext.current
    var zoom by remember { mutableStateOf(16.5f) }
    var mapViewRef by remember { mutableStateOf<org.osmdroid.views.MapView?>(null) }
    Dialog(onDismissRequest = onDismiss) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(24.dp))
                .background(CardDark)
                .padding(16.dp),
        ) {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Box(
                    Modifier
                        .size(34.dp)
                        .clip(CircleShape)
                        .background(Accent.copy(alpha = 0.14f)),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(Icons.Outlined.DirectionsCar, contentDescription = null, tint = Accent, modifier = Modifier.size(18.dp))
                }
                Spacer(Modifier.width(10.dp))
                Column(Modifier.weight(1f)) {
                    Text("Где стоит автомобиль", style = MaterialTheme.typography.titleMedium, color = TextPrimary)
                    Text(
                        "%.5f, %.5f".format(lat, lon),
                        style = MaterialTheme.typography.bodySmall,
                        color = TextTertiary,
                    )
                }
                IconButton(onClick = onDismiss, modifier = Modifier.size(32.dp)) {
                    Icon(Icons.Outlined.Close, contentDescription = "Закрыть", tint = TextSecondary)
                }
            }
            Spacer(Modifier.height(12.dp))

            // Настоящий MapView (osmdroid): тайлы OSM, свайпы/пинч работают штатно.
            Box(
                Modifier
                    .fillMaxWidth()
                    .height(320.dp)
                    .clip(RoundedCornerShape(18.dp))
                    .background(CardDark2),
            ) {
                androidx.compose.ui.viewinterop.AndroidView(
                    modifier = Modifier.fillMaxSize(),
                    factory = { c ->
                        // Настройки osmdroid перед созданием MapView.
                        val prefs = c.getSharedPreferences("osmdroid", android.content.Context.MODE_PRIVATE)
                        org.osmdroid.config.Configuration.getInstance().apply {
                            load(c, prefs)
                            userAgentValue = "PandoraConnect/1.0 (Android)"
                            tileFileSystemCacheMaxBytes = 300L * 1024 * 1024
                        }
                        org.osmdroid.views.MapView(c).apply {
                            setTileSource(org.osmdroid.tileprovider.tilesource.TileSourceFactory.MAPNIK)
                            setMultiTouchControls(true)
                            zoomController.setVisibility(org.osmdroid.views.CustomZoomButtonsController.Visibility.NEVER)
                            controller.setZoom(zoom.roundToInt().coerceIn(3, 19))
                            controller.setCenter(org.osmdroid.util.GeoPoint(lat, lon))
                            // Метка машины.
                            overlays.add(
                                org.osmdroid.views.overlay.Marker(this).apply {
                                    position = org.osmdroid.util.GeoPoint(lat, lon)
                                    // Свой нарядный пин вместо стандартного маркера osmdroid.
                                    icon = androidx.core.content.ContextCompat.getDrawable(
                                        c,
                                        R.drawable.ic_map_pin,
                                    )
                                    setAnchor(
                                        org.osmdroid.views.overlay.Marker.ANCHOR_CENTER,
                                        org.osmdroid.views.overlay.Marker.ANCHOR_BOTTOM,
                                    )
                                    title = "Автомобиль"
                                }
                            )
                            mapViewRef = this
                        }
                    },
                    update = { map ->
                        // Синхронизируем центр/зум при программных изменениях.
                        val cur = map.zoomLevelDouble
                        if (cur.roundToInt() != zoom.roundToInt()) {
                            map.controller.setZoom(zoom.roundToInt().coerceIn(3, 19))
                        }
                    },
                )
                // Кнопки управления (справа внизу): к машине, +, −.
                Column(
                    modifier = Modifier.align(Alignment.BottomEnd).padding(10.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    MapZoomButton(Icons.Outlined.MyLocation, "Моё местоположение") {
                        mapViewRef?.let { m ->
                            m.controller.setCenter(org.osmdroid.util.GeoPoint(lat, lon))
                            m.controller.setZoom(16)
                            zoom = 16f
                            m.invalidate()
                        }
                    }
                    MapZoomButton(Icons.Outlined.Add, "Приблизить") { zoom = (zoom + 1f).coerceIn(3f, 19f) }
                    MapZoomButton(Icons.Outlined.Remove, "Отдалить") { zoom = (zoom - 1f).coerceIn(3f, 19f) }
                }
                // Плашка «данные с сигнализации».
                Box(
                    modifier = Modifier
                        .align(Alignment.BottomStart)
                        .padding(10.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(Color(0xCCFFFFFF))
                        .padding(horizontal = 8.dp, vertical = 4.dp),
                ) {
                    Text(
                        "Координаты с сигнализации",
                        style = MaterialTheme.typography.labelSmall,
                        color = TextSecondary,
                    )
                }
            }

            Spacer(Modifier.height(12.dp))

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Button(
                    onClick = {
                        val uri = android.net.Uri.parse("geo:$lat,$lon?q=$lat,$lon(Автомобиль)")
                        val i = android.content.Intent(android.content.Intent.ACTION_VIEW, uri)
                        runCatching { ctx.startActivity(i) }
                    },
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = Accent, contentColor = Color.White),
                    modifier = Modifier.weight(1f).height(46.dp),
                ) {
                    Icon(Icons.Outlined.NearMe, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Маршрут", style = MaterialTheme.typography.bodyMedium)
                }
                OutlinedButton(
                    onClick = {
                        val text = "Где стоит автомобиль: %.6f, %.6f\nhttps://yandex.ru/maps/?pt=%.6f,%.6f&z=17&l=map"
                            .format(lat, lon, lon, lat)
                        val send = android.content.Intent(android.content.Intent.ACTION_SEND).apply {
                            type = "text/plain"
                            putExtra(android.content.Intent.EXTRA_TEXT, text)
                        }
                        val chooser = android.content.Intent.createChooser(send, "Поделиться местоположением")
                        runCatching { ctx.startActivity(chooser) }
                    },
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(1.dp, SurfaceStroke),
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = TextPrimary),
                    modifier = Modifier.height(46.dp),
                ) {
                    Icon(Icons.Outlined.Share, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Поделиться", style = MaterialTheme.typography.bodyMedium)
                }
            }
        }
    }
}

@Composable
private fun MapZoomButton(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    description: String,
    onClick: () -> Unit,
) {
    Box(
        modifier = Modifier
            .size(40.dp)
            .clip(CircleShape)
            .background(CardDark)
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Icon(icon, contentDescription = description, tint = TextPrimary, modifier = Modifier.size(20.dp))
    }
}

/**
 * «Состояние автомобиля» — как панель из GWM по клику на иконку машины в тулбаре:
 * давление/температура шин, запас хода, пробег, состояние двигателя.
 * В Pandora есть: пробег (`mileage`/`mileageCan`), топливо (`fuel`), напряжение,
 * температуры и статус двигателя — их и показываем.
 */
@Composable
private fun CarStateDialog(
    status: StatusDto?,
    device: DeviceDto?,
    state: DeviceState?,
    onDismiss: () -> Unit,
) {
    Dialog(onDismissRequest = onDismiss) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(20.dp))
                .background(CardDark)
                .padding(18.dp),
        ) {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Text(
                    "Состояние автомобиля",
                    style = MaterialTheme.typography.titleMedium,
                    color = TextPrimary,
                    modifier = Modifier.weight(1f),
                )
                IconButton(onClick = onDismiss, modifier = Modifier.size(32.dp)) {
                    Icon(Icons.Outlined.Close, contentDescription = "Закрыть", tint = TextSecondary)
                }
            }
            Spacer(Modifier.height(12.dp))

            // Два ключевых показателя, как в GWM: «Запас хода» и «Пробег».
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                StateStat(
                    value = (status?.canData?.mileageToEmpty?.let { "$it км" })
                        ?: status?.fuel?.let { if (it > 0) "≈${it * 5} км" else null }
                        ?: "—",
                    label = "Запас хода",
                    modifier = Modifier.weight(1f),
                )
                StateStat(
                    value = status?.mileage?.let { "%.0f км".format(it) } ?: "—",
                    label = "Пробег",
                    modifier = Modifier.weight(1f),
                )
            }
            // CAN-температуры колёс (CAN_TMPS_*) — в официальной Pandora эти поля
            // показываются как TPMS; здесь 2×2 по осям, давление — отдельной карточкой на главном.
            val can = status?.canData
            if (can != null && (can.tireFrontLeft != null || can.tireFrontRight != null ||
                    can.tireBackLeft != null || can.tireBackRight != null)) {
                Spacer(Modifier.height(12.dp))
                Text("Температура шин", style = MaterialTheme.typography.labelMedium, color = TextTertiary)
                Spacer(Modifier.height(6.dp))
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    TireTemp("Переднее левое", can.tireFrontLeft, Modifier.weight(1f))
                    TireTemp("Переднее правое", can.tireFrontRight, Modifier.weight(1f))
                }
                Spacer(Modifier.height(6.dp))
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    TireTemp("Заднее левое", can.tireBackLeft, Modifier.weight(1f))
                    TireTemp("Заднее правое", can.tireBackRight, Modifier.weight(1f))
                }
            }
            Spacer(Modifier.height(12.dp))

            // Строки состояния.
            StateRow("Двигатель", if (state?.engine == true) "Запущен" else "Выкл")
            StateRow("Охрана", if (state?.locked == true) "На охране" else "Снято")
            StateRow("АКБ", status?.voltage?.let { "%.1f В".format(it) } ?: "—")
            StateRow("Темп. двигателя", status?.engineTemp?.let { "$it°" } ?: "—")
            StateRow("Уровень GSM", status?.gsmLevel?.let { "$it/5" } ?: "—")

            Spacer(Modifier.height(12.dp))
            Text(
                "Данные могут отличаться от актуальных. Проверьте информацию на панели приборов автомобиля.",
                style = MaterialTheme.typography.bodySmall,
                color = TextTertiary,
            )
        }
    }
}

@Composable
private fun StateStat(value: String, label: String, modifier: Modifier = Modifier) {
    Column(modifier) {
        Text(value, style = MaterialTheme.typography.headlineSmall, color = TextPrimary)
        Text(label, style = MaterialTheme.typography.bodySmall, color = TextSecondary)
    }
}

@Composable
private fun StateRow(label: String, value: String) {
    Row(
        modifier = Modifier.fillMaxWidth().padding(vertical = 5.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(label, style = MaterialTheme.typography.bodyMedium, color = TextSecondary, modifier = Modifier.weight(1f))
        Text(value, style = MaterialTheme.typography.bodyMedium, color = TextPrimary)
    }
}

@Composable
private fun TireTemp(label: String, temp: Float?, modifier: Modifier = Modifier) {
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(10.dp))
            .background(CardDark2)
            .padding(horizontal = 10.dp, vertical = 8.dp),
    ) {
        Text(label, style = MaterialTheme.typography.labelSmall, color = TextTertiary, maxLines = 1)
        Text(
            text = temp?.let { "%.0f°C".format(it) } ?: "—",
            style = MaterialTheme.typography.titleSmall,
            color = TextPrimary,
        )
    }
}
