package com.eva.inc.pandora.unofficial

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.Surface
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import kotlinx.coroutines.launch
import com.eva.inc.pandora.unofficial.core.DeviceDto
import com.eva.inc.pandora.unofficial.ui.MainScaffold
import com.eva.inc.pandora.unofficial.ui.login.LoginScreen
import com.eva.inc.pandora.unofficial.ui.main.MainViewModel
import com.eva.inc.pandora.unofficial.ui.main.demoState
import com.eva.inc.pandora.unofficial.ui.theme.Graphite
import com.eva.inc.pandora.unofficial.ui.theme.PandoraTheme

class MainActivity : ComponentActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge(
            statusBarStyle = androidx.activity.SystemBarStyle.light(
                scrim = android.graphics.Color.TRANSPARENT,
                darkScrim = android.graphics.Color.TRANSPARENT,
            ),
            navigationBarStyle = androidx.activity.SystemBarStyle.light(
                scrim = android.graphics.Color.TRANSPARENT,
                darkScrim = android.graphics.Color.TRANSPARENT,
            ),
        )
        super.onCreate(savedInstanceState)
        val app = application as PandoraApp
        requestNotificationPermissionIfNeeded()

        setContent {
            PandoraTheme {
                Surface(modifier = Modifier.fillMaxSize(), color = Graphite) {
                    val session by app.session.flow.collectAsState(initial = null)
                    var loggedInState by remember { mutableStateOf<Boolean?>(null) }

                    // Определяем, куда показывать: вход или главный экран.
                    LaunchedEffect(session) {
                        session?.let { loggedInState = it.isLoggedIn }
                    }

                    val s = session
                    if (s == null || loggedInState == null) return@Surface

                    val scope = rememberCoroutineScope()

                    // Демо-режим включается только кнопкой на экране входа
                    // и не отправляет ничего на сервер (см. MainViewModel.enterDemo).
                    var demo by remember { mutableStateOf(false) }
                    // Выбранная картинка авто (из сессии), по умолчанию — «body».
                    var carImage by remember(s.carImage) { mutableStateOf(s.carImage) }
                    // Порядок плиток «Панели быстрого доступа» (из сессии).
                    var quickOrder by remember(s.quickOrder) {
                        mutableStateOf(
                            s.quickOrder?.split(",")?.filter { it.isNotBlank() }
                                ?.takeIf { it.isNotEmpty() }
                                ?: com.eva.inc.pandora.unofficial.ui.main.QuickItems.defaultOrder
                        )
                    }

                    val vm = remember { MainViewModel(app.repository, app.wsClient) }
                    val ui by vm.ui.collectAsState()
                    // Системные уведомления о командах и изменениях состояния.
                    LaunchedEffect(vm) {
                        vm.onNotify = { title, text -> app.notifier.notify(title, text) }
                    }

                    // Запускаем загрузку, как только пользователь вошёл (а не на первом кадре).
                    LaunchedEffect(loggedInState) {
                        if (!demo && loggedInState == true) vm.start(s.currentDeviceId)
                    }

                    // После выхода из демо возвращаемся в реальную сессию (если она есть).
                    LaunchedEffect(demo) {
                        if (!demo && loggedInState == true && ui.demo) vm.start(s.currentDeviceId)
                    }

                    if (demo) {
                        MainScaffold(
                            repository = app.repository,
                            viewModel = vm,
                            ui = ui,
                            preview = true,
                            onSelectDevice = { },
                            onCommand = { vm.sendCommand(it) },
                            onRefresh = { },
                            onLogout = { demo = false },
                            carImage = carImage,
                            onChangeCarImage = { kind ->
                                carImage = kind
                                scope.launch { app.session.setCarImage(kind) }
                            },
                            quickOrder = quickOrder,
                            onQuickOrderChange = { list ->
                                quickOrder = list
                                scope.launch { app.session.setQuickOrder(list.joinToString(",")) }
                            },
                        )
                    } else if (loggedInState == true) {
                        MainScaffold(
                            repository = app.repository,
                            viewModel = vm,
                            ui = ui,
                            preview = false,
                            onSelectDevice = { dev ->
                                vm.selectDevice(dev)
                                scope.launch { app.session.setCurrentDevice(dev.id) }
                            },
                            onCommand = { vm.sendCommand(it) },
                            onRefresh = { vm.refresh() },
                            onLogout = {
                                scope.launch {
                                    app.repository.logout()
                                    loggedInState = false
                                }
                            },
                            carImage = carImage,
                            onChangeCarImage = { kind ->
                                carImage = kind
                                scope.launch { app.session.setCarImage(kind) }
                            },
                            quickOrder = quickOrder,
                            onQuickOrderChange = { list ->
                                quickOrder = list
                                scope.launch { app.session.setQuickOrder(list.joinToString(",")) }
                            },
                        )
                    } else {
                        LoginScreen(
                            repository = app.repository,
                            onLoggedIn = { loggedInState = true },
                            onDemo = {
                                demo = true
                                vm.enterDemo()
                            },
                        )
                    }
                }
            }
        }
    }

    /** Android 13+: просим разрешение на уведомления при первом запуске. */
    private fun requestNotificationPermissionIfNeeded() {
        if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.TIRAMISU) {
            if (checkSelfPermission(android.Manifest.permission.POST_NOTIFICATIONS)
                != android.content.pm.PackageManager.PERMISSION_GRANTED
            ) {
                requestPermissions(arrayOf(android.Manifest.permission.POST_NOTIFICATIONS), 1001)
            }
        }
    }
}
