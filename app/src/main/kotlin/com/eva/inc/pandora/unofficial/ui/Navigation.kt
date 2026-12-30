package com.eva.inc.pandora.unofficial.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Bolt
import androidx.compose.material.icons.outlined.DirectionsCar
import androidx.compose.material.icons.outlined.NotificationsActive
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.dp
import com.eva.inc.pandora.unofficial.core.DeviceDto
import com.eva.inc.pandora.unofficial.core.PandoraRepository
import com.eva.inc.pandora.unofficial.ui.events.EventsScreen
import com.eva.inc.pandora.unofficial.ui.main.HomeScreen
import com.eva.inc.pandora.unofficial.ui.main.MainUiState
import com.eva.inc.pandora.unofficial.ui.main.MainViewModel
import com.eva.inc.pandora.unofficial.ui.profile.ProfileScreen
import com.eva.inc.pandora.unofficial.ui.theme.Accent
import com.eva.inc.pandora.unofficial.ui.theme.CardDark
import com.eva.inc.pandora.unofficial.ui.theme.Graphite
import com.eva.inc.pandora.unofficial.ui.theme.Graphite2
import com.eva.inc.pandora.unofficial.ui.theme.SurfaceStroke
import com.eva.inc.pandora.unofficial.ui.theme.TextSecondary
import com.eva.inc.pandora.unofficial.ui.theme.TextTertiary
import com.eva.inc.pandora.unofficial.ui.tracks.TracksScreen
import com.eva.inc.pandora.unofficial.ui.theme.TextPrimary

enum class Tab(val title: String, val icon: ImageVector) {
    HOME("Главная", Icons.Outlined.DirectionsCar),
    EVENTS("События", Icons.Outlined.NotificationsActive),
    TRACKS("Треки", Icons.Outlined.Bolt),
    PROFILE("Профиль", Icons.Outlined.Person),
}

@Composable
fun MainScaffold(
    repository: PandoraRepository,
    viewModel: MainViewModel,
    ui: MainUiState,
    preview: Boolean,
    onSelectDevice: (DeviceDto) -> Unit,
    onCommand: (Int) -> Unit,
    onRefresh: () -> Unit,
    onLogout: () -> Unit,
    carImage: String? = null,
    onChangeCarImage: (String?) -> Unit = {},
    quickOrder: List<String> = com.eva.inc.pandora.unofficial.ui.main.QuickItems.defaultOrder,
    onQuickOrderChange: (List<String>) -> Unit = {},
) {
    var tab by remember { mutableStateOf(Tab.HOME) }

    Scaffold(
        containerColor = Graphite,
        contentColor = TextPrimary,
        bottomBar = {
            Column {
                Box(
                    Modifier
                        .fillMaxWidth()
                        .background(Graphite2)
                        .padding(top = 0.5.dp)
                        .background(SurfaceStroke)
                        .padding(top = 0.5.dp)
                        .background(Graphite2),
                )
                NavigationBar(
                    containerColor = Graphite2,
                    tonalElevation = 0.dp,
                    modifier = Modifier.navigationBarsPadding(),
                ) {
                    Tab.entries.forEach { t ->
                        NavigationBarItem(
                            selected = tab == t,
                            onClick = { tab = t },
                            icon = {
                                Icon(t.icon, contentDescription = t.title)
                            },
                            label = { Text(t.title) },
                            colors = NavigationBarItemDefaults.colors(
                                selectedIconColor = Color.White,
                                selectedTextColor = Accent,
                                indicatorColor = Accent.copy(alpha = 0.18f),
                                unselectedIconColor = TextTertiary,
                                unselectedTextColor = TextTertiary,
                            ),
                        )
                    }
                }
            }
        },
    ) { padding ->
        Box(Modifier.fillMaxSize().padding(padding)) {
            when (tab) {
                Tab.HOME -> HomeScreen(
                    state = ui,
                    onRefresh = onRefresh,
                    onCommand = onCommand,
                    onSelectDevice = onSelectDevice,
                    onLogout = onLogout,
                    carImage = carImage,
                    onChangeCarImage = onChangeCarImage,
                    quickOrder = quickOrder,
                    onQuickOrderChange = onQuickOrderChange,
                )
                Tab.EVENTS -> EventsScreen(
                    repository = repository,
                    deviceId = ui.currentDevice?.id,
                    preview = preview,
                )
                Tab.TRACKS -> TracksScreen(
                    repository = repository,
                    deviceId = ui.currentDevice?.id,
                    preview = preview,
                )
                Tab.PROFILE -> ProfileScreen(
                    repository = repository,
                    device = ui.currentDevice,
                    devices = ui.devices,
                    status = ui.status,
                    onSelectDevice = onSelectDevice,
                    onLogout = onLogout,
                    preview = preview,
                )
            }
        }
    }
}
