package com.eva.inc.pandora.unofficial.ui.main

import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.eva.inc.pandora.unofficial.core.CanDto
import com.eva.inc.pandora.unofficial.ui.theme.CardDark
import com.eva.inc.pandora.unofficial.ui.theme.CardDark2
import com.eva.inc.pandora.unofficial.ui.theme.Danger
import com.eva.inc.pandora.unofficial.ui.theme.SurfaceStroke
import com.eva.inc.pandora.unofficial.ui.theme.TextPrimary
import com.eva.inc.pandora.unofficial.ui.theme.TextSecondary
import com.eva.inc.pandora.unofficial.ui.theme.TextTertiary
import com.eva.inc.pandora.unofficial.ui.theme.Warn

/**
 * Давление в шинах — как в официальной Pandora (TpmsView на главном экране):
 * CAN_TMPS_forvard_left / _forvard_right / _back_left / _back_right, значение в барах,
 * формат «2,3», ниже 1,0 бар — красный (жирный), ниже 1,5 бар — оранжевый, нет данных — «--».
 * Как в оригинале, карточка видна всегда (при наличии устройства), даже без CAN-данных.
 */
@Composable
fun TirePressureCard(can: CanDto?, modifier: Modifier = Modifier) {
    val fl = can?.tireFrontLeft
    val fr = can?.tireFrontRight
    val bl = can?.tireBackLeft
    val br = can?.tireBackRight
    val anySet = listOf(fl, fr, bl, br).any { it != null }
    val (lowCount, lowColor) = lowTires(fl, fr, bl, br)

    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp)
            .clip(RoundedCornerShape(16.dp))
            .background(CardDark)
            .border(1.dp, SurfaceStroke, RoundedCornerShape(16.dp))
            .padding(horizontal = 14.dp, vertical = 12.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                "Давление в шинах",
                style = MaterialTheme.typography.titleMedium,
                color = TextPrimary,
                modifier = Modifier.weight(1f),
            )
            when {
                lowCount > 0 -> Box(
                    Modifier.size(22.dp).background(lowColor, RoundedCornerShape(50)),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(lowCount.toString(), color = Color.White, style = MaterialTheme.typography.labelMedium)
                }
                !anySet -> Text("нет данных", style = MaterialTheme.typography.bodySmall, color = TextTertiary)
            }
        }
        Spacer(Modifier.height(10.dp))
        // Схема «вид сверху»: перед автомобиля сверху, как на TPMS-экране оригинальной Pandora.
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            TirePressureCell("Переднее левое", fl, Modifier.weight(1f))
            Spacer(Modifier.width(10.dp))
            TirePressureCell("Переднее правое", fr, Modifier.weight(1f))
        }
        Spacer(Modifier.height(6.dp))
        // Символический силуэт машины между осями.
        Row(
            modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(Modifier.width(44.dp).height(6.dp).background(CardDark2, RoundedCornerShape(3.dp)))
            Spacer(Modifier.width(8.dp))
            Text("авто", style = MaterialTheme.typography.labelSmall, color = TextTertiary)
            Spacer(Modifier.width(8.dp))
            Box(Modifier.width(44.dp).height(6.dp).background(CardDark2, RoundedCornerShape(3.dp)))
        }
        Spacer(Modifier.height(6.dp))
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            TirePressureCell("Заднее левое", bl, Modifier.weight(1f))
            Spacer(Modifier.width(10.dp))
            TirePressureCell("Заднее правое", br, Modifier.weight(1f))
        }
    }
}

@Composable
private fun TirePressureCell(label: String, value: Float?, modifier: Modifier = Modifier) {
    val color = when {
        value == null -> TextTertiary
        value < 1.0f -> Danger
        value < 1.5f -> Warn
        else -> TextPrimary
    }
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(10.dp))
            .background(CardDark2)
            .padding(horizontal = 10.dp, vertical = 8.dp),
    ) {
        Text(label, style = MaterialTheme.typography.labelSmall, color = TextTertiary, maxLines = 1)
        Row(verticalAlignment = Alignment.Bottom) {
            Text(
                text = value?.let { "%.1f".format(it).replace('.', ',') } ?: "--",
                style = MaterialTheme.typography.titleMedium.copy(
                    fontSize = 20.sp,
                    fontWeight = if (value != null && value < 1.0f) FontWeight.Bold else FontWeight.SemiBold,
                ),
                color = color,
            )
            if (value != null) {
                Spacer(Modifier.width(4.dp))
                Text(
                    "бар",
                    style = MaterialTheme.typography.bodySmall,
                    color = TextSecondary,
                    modifier = Modifier.padding(bottom = 2.dp),
                )
            }
        }
    }
}

/** Сколько колёс ниже порога и цвет предупреждения (красный приоритетнее оранжевого). */
private fun lowTires(fl: Float?, fr: Float?, bl: Float?, br: Float?): Pair<Int, Color> {
    val all = listOfNotNull(fl, fr, bl, br)
    val red = all.count { it < 1.0f }
    val orange = all.count { it >= 1.0f && it < 1.5f }
    return when {
        red > 0 -> red + orange to Danger
        orange > 0 -> orange to Warn
        else -> 0 to TextPrimary
    }
}

