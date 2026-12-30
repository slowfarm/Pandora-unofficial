package com.eva.inc.pandora.unofficial.ui.profile

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.material.icons.outlined.DirectionsCar
import androidx.compose.material.icons.outlined.Logout
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.eva.inc.pandora.unofficial.core.BalanceDto
import com.eva.inc.pandora.unofficial.core.DeviceDto
import com.eva.inc.pandora.unofficial.core.StatusDto
import com.eva.inc.pandora.unofficial.core.activeBalance
import com.eva.inc.pandora.unofficial.core.formatBalance
import com.eva.inc.pandora.unofficial.core.PandoraRepository
import com.eva.inc.pandora.unofficial.core.UserProfileDto
import com.eva.inc.pandora.unofficial.ui.components.HavalCard
import com.eva.inc.pandora.unofficial.ui.components.SettingRow
import com.eva.inc.pandora.unofficial.ui.theme.Accent
import com.eva.inc.pandora.unofficial.ui.theme.CardDark
import com.eva.inc.pandora.unofficial.ui.theme.Graphite
import com.eva.inc.pandora.unofficial.ui.theme.TextPrimary
import com.eva.inc.pandora.unofficial.ui.theme.TextSecondary
import com.eva.inc.pandora.unofficial.ui.theme.TextTertiary

@Composable
fun ProfileScreen(
    repository: PandoraRepository,
    device: DeviceDto?,
    devices: List<DeviceDto>,
    status: StatusDto?,
    onSelectDevice: (DeviceDto) -> Unit,
    onLogout: () -> Unit,
    preview: Boolean,
) {
    var profile by remember { mutableStateOf<UserProfileDto?>(null) }

    LaunchedEffect(preview) {
        if (preview) {
            profile = UserProfileDto(nameI = "Иван", nameF = "Иванов", nameO = "Сергеевич", balance = 245.5f)
            return@LaunchedEffect
        }
        profile = runCatching { repository.profile() }.getOrNull()
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Graphite)
            .padding(horizontal = 20.dp),
    ) {
        Spacer(Modifier.height(16.dp))
        Text("Профиль", style = MaterialTheme.typography.headlineSmall, color = TextPrimary)
        Spacer(Modifier.height(16.dp))

        HavalCard {
            Row(
                modifier = Modifier.padding(18.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Box(
                    Modifier
                        .size(56.dp)
                        .clip(RoundedCornerShape(18.dp))
                        .background(Accent.copy(alpha = 0.16f)),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(Icons.Outlined.Person, contentDescription = null, tint = Accent, modifier = Modifier.size(28.dp))
                }
                Spacer(Modifier.width(14.dp))
                Column(Modifier.weight(1f)) {
                    val fullName = listOfNotNull(profile?.nameF, profile?.nameI, profile?.nameO)
                        .joinToString(" ").ifBlank { "Аккаунт Pandora" }
                    Text(fullName, style = MaterialTheme.typography.titleMedium, color = TextPrimary)
                    Spacer(Modifier.height(2.dp))
                    // Как в официальном приложении: в профиле показывается баланс
                    // активной SIM устройства (balance/balance1 по active_sim),
                    // а не баланс личного кабинета из /api/users/profile.
                    val deviceBalance = if (preview) {
                        formatBalance(status?.activeBalance()) ?: formatBalance(profile?.balance?.let { BalanceDto(it, "RUB") })
                    } else {
                        formatBalance(status?.activeBalance())
                    }
                    Text(
                        text = deviceBalance?.let { "Баланс: $it" } ?: "Pandora Unofficial",
                        style = MaterialTheme.typography.bodySmall,
                        color = TextSecondary,
                    )
                }
            }
        }

        Spacer(Modifier.height(16.dp))
        Text("Автомобили", style = MaterialTheme.typography.titleMedium, color = TextPrimary)
        Spacer(Modifier.height(8.dp))
        HavalCard {
            Column {
                devices.forEach { d ->
                    SettingRow(
                        icon = Icons.Outlined.DirectionsCar,
                        title = d.name ?: d.model ?: "Автомобиль",
                        subtitle = listOfNotNull(d.model, d.firmware?.let { "ПО $it" }).joinToString(" · "),
                        onClick = { onSelectDevice(d) },
                        trailing = if (d.id == device?.id) {
                            { Text("Текущий", style = MaterialTheme.typography.labelMedium, color = Accent) }
                        } else null,
                    )
                }
                if (devices.isEmpty()) {
                    SettingRow(
                        icon = Icons.Outlined.DirectionsCar,
                        title = "Нет автомобилей",
                        subtitle = "Автомобили не найдены в аккаунте",
                    )
                }
            }
        }

        Spacer(Modifier.height(16.dp))
        HavalCard {
            Column {
                SettingRow(
                    icon = Icons.Outlined.Logout,
                    title = "Выйти из аккаунта",
                    onClick = onLogout,
                )
            }
        }

        Spacer(Modifier.height(24.dp))
        Text(
            text = "Pandora Unofficial — неофициальный клиент",
            style = MaterialTheme.typography.bodySmall,
            color = TextTertiary,
        )
        Spacer(Modifier.height(24.dp))
    }
}
