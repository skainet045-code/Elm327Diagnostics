package com.example.elmdiag.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.DirectionsCar
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.SettingsBluetooth
import androidx.compose.material.icons.filled.Straighten
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material3.Divider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.elmdiag.ui.TorqmaxPalette

/**
 * Settings presentation. Navigation and actual setting actions are supplied
 * by the owning screen so this view does not create a second settings state.
 */
@Composable
fun SettingsScreen(
    onBack: () -> Unit,
    onConnectionClick: () -> Unit = {},
    onInterfaceClick: () -> Unit = {},
    onUnitsClick: () -> Unit = {},
    onVehicleClick: () -> Unit = {},
    onAboutClick: () -> Unit = {}
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(TorqmaxPalette.background)
            .padding(horizontal = 20.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(64.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = onBack, modifier = Modifier.size(44.dp)) {
                Icon(
                    imageVector = Icons.Default.ArrowBack,
                    contentDescription = "Назад",
                    tint = TorqmaxPalette.ivory
                )
            }
            Text(
                text = "Настройки",
                color = TorqmaxPalette.ivory,
                fontSize = 21.sp,
                fontWeight = FontWeight.SemiBold,
                modifier = Modifier.padding(start = 8.dp)
            )
        }

        Spacer(Modifier.height(18.dp))

        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(20.dp),
            color = TorqmaxPalette.surface,
            border = androidx.compose.foundation.BorderStroke(1.dp, TorqmaxPalette.border)
        ) {
            Column {
                SettingsRow(
                    icon = Icons.Default.SettingsBluetooth,
                    title = "Подключение",
                    subtitle = "Адаптер и параметры связи",
                    onClick = onConnectionClick
                )
                SettingsDivider()
                SettingsRow(
                    icon = Icons.Default.Tune,
                    title = "Интерфейс",
                    subtitle = "Вид и отображение приложения",
                    onClick = onInterfaceClick
                )
                SettingsDivider()
                SettingsRow(
                    icon = Icons.Default.Straighten,
                    title = "Единицы измерения",
                    subtitle = "°C, км/ч",
                    onClick = onUnitsClick
                )
                SettingsDivider()
                SettingsRow(
                    icon = Icons.Default.DirectionsCar,
                    title = "Профиль автомобиля",
                    subtitle = "Выбранный автомобиль и ЭБУ",
                    onClick = onVehicleClick
                )
                SettingsDivider()
                SettingsRow(
                    icon = Icons.Default.Info,
                    title = "О приложении",
                    subtitle = "Версия и сведения",
                    onClick = onAboutClick
                )
            }
        }

        Spacer(Modifier.weight(1f))

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(bottom = 28.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Box(
                modifier = Modifier
                    .size(76.dp)
                    .background(TorqmaxPalette.surfaceRaised, CircleShape),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Default.DirectionsCar,
                    contentDescription = null,
                    tint = TorqmaxPalette.champagneBright,
                    modifier = Modifier.size(42.dp)
                )
            }
            Spacer(Modifier.height(12.dp))
            Text(
                text = "Elm327 Diagnostics",
                color = TorqmaxPalette.ivory,
                fontSize = 15.sp,
                fontWeight = FontWeight.SemiBold
            )
            Spacer(Modifier.height(4.dp))
            Text(
                text = "Версия 1.0.0",
                color = TorqmaxPalette.muted,
                fontSize = 12.sp
            )
        }
    }
}

@Composable
private fun SettingsRow(
    icon: ImageVector,
    title: String,
    subtitle: String,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 17.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Box(
            modifier = Modifier
                .size(42.dp)
                .background(TorqmaxPalette.surfaceRaised, RoundedCornerShape(13.dp)),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = TorqmaxPalette.champagneBright,
                modifier = Modifier.size(21.dp)
            )
        }
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                color = TorqmaxPalette.ivory,
                fontSize = 14.sp,
                fontWeight = FontWeight.Medium
            )
            Spacer(Modifier.height(3.dp))
            Text(
                text = subtitle,
                color = TorqmaxPalette.muted,
                fontSize = 12.sp
            )
        }
        Icon(
            imageVector = Icons.Default.ChevronRight,
            contentDescription = null,
            tint = TorqmaxPalette.muted
        )
    }
}

@Composable
private fun SettingsDivider() {
    Divider(
        modifier = Modifier.padding(start = 72.dp),
        color = TorqmaxPalette.border,
        thickness = 1.dp
    )
}
