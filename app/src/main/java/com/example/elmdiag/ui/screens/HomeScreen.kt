package com.example.elmdiag.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.CarRepair
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.SettingsBluetooth
import androidx.compose.material.icons.filled.Speed
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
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
import com.example.elmdiag.ui.ElmUiState
import com.example.elmdiag.ui.TorqmaxPalette

/**
 * Dashboard presentation backed only by the current ElmUiState.
 * It intentionally does not synthesize sensor readings or ECU status.
 */
@Composable
fun HomeScreen(
    state: ElmUiState,
    onSettingsClick: () -> Unit,
    onLiveDataClick: () -> Unit,
    onErrorsClick: () -> Unit,
    onToolsClick: () -> Unit,
    onRunHealthCheck: () -> Unit
) {
    val troubleCodesKnown = state.troubleCodeModesRead.isNotEmpty()
    val readinessCount = state.readiness?.monitors?.size ?: 0
    val readinessComplete = state.readiness?.monitors?.count { it.complete } ?: 0

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(TorqmaxPalette.background),
        contentPadding = androidx.compose.foundation.layout.PaddingValues(
            start = 20.dp, top = 14.dp, end = 20.dp, bottom = 28.dp
        ),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        "Elm327 Diagnostics",
                        color = TorqmaxPalette.ivory,
                        fontSize = 21.sp,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        "СИСТЕМА ДИАГНОСТИКИ АВТОМОБИЛЯ",
                        color = TorqmaxPalette.muted,
                        fontSize = 9.sp,
                        letterSpacing = 1.1.sp
                    )
                }
                Surface(
                    onClick = onSettingsClick,
                    shape = CircleShape,
                    color = TorqmaxPalette.surface,
                    border = androidx.compose.foundation.BorderStroke(1.dp, TorqmaxPalette.border)
                ) {
                    Box(Modifier.size(44.dp), contentAlignment = Alignment.Center) {
                        Icon(Icons.Default.Settings, contentDescription = "Настройки", tint = TorqmaxPalette.ivory)
                    }
                }
            }
        }

        item {
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(24.dp),
                colors = CardDefaults.cardColors(containerColor = TorqmaxPalette.surface),
                border = androidx.compose.foundation.BorderStroke(1.dp, TorqmaxPalette.border)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(
                            androidx.compose.ui.graphics.Brush.verticalGradient(
                                listOf(TorqmaxPalette.surfaceRaised, TorqmaxPalette.surface)
                            )
                        )
                        .padding(20.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            Icons.Default.CarRepair,
                            contentDescription = null,
                            tint = TorqmaxPalette.champagneBright,
                            modifier = Modifier.size(26.dp)
                        )
                        Spacer(Modifier.size(10.dp))
                        Text(
                            "СТАТУС ПОДКЛЮЧЕНИЯ",
                            color = TorqmaxPalette.muted,
                            fontSize = 10.sp,
                            letterSpacing = 1.2.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                if (state.connected) "Подключено" else "Нет подключения",
                                color = if (state.connected) TorqmaxPalette.success else TorqmaxPalette.warning,
                                fontSize = 22.sp,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                state.connectionLabel ?: "Подключите адаптер ELM327",
                                color = TorqmaxPalette.muted,
                                fontSize = 12.sp
                            )
                        }
                        Box(
                            modifier = Modifier
                                .size(12.dp)
                                .background(
                                    if (state.connected) TorqmaxPalette.success else TorqmaxPalette.warning,
                                    CircleShape
                                )
                        )
                    }
                    if (state.connected && state.ecuResponding == false) {
                        Text(
                            "Адаптер подключён, но ответ ЭБУ не подтверждён",
                            color = TorqmaxPalette.warning,
                            fontSize = 12.sp
                        )
                    } else if (state.connected && state.ecuResponding == true) {
                        Text("Ответ ЭБУ получен", color = TorqmaxPalette.success, fontSize = 12.sp)
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        StatusChip(
                            text = if (state.connected) "АДАПТЕР ONLINE" else "АДАПТЕР OFFLINE",
                            color = if (state.connected) TorqmaxPalette.success else TorqmaxPalette.muted
                        )
                        StatusChip(
                            text = "${state.readings.size} параметров",
                            color = TorqmaxPalette.champagneBright
                        )
                    }
                }
            }
        }

        item {
            Surface(
                onClick = onSettingsClick,
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(18.dp),
                color = TorqmaxPalette.surfaceRaised,
                border = androidx.compose.foundation.BorderStroke(1.dp, TorqmaxPalette.champagne.copy(alpha = 0.35f))
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Box(
                        modifier = Modifier.size(42.dp).background(
                            TorqmaxPalette.champagne.copy(alpha = 0.14f),
                            RoundedCornerShape(13.dp)
                        ),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            Icons.Default.SettingsBluetooth,
                            contentDescription = null,
                            tint = TorqmaxPalette.champagneBright
                        )
                    }
                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                        Text(
                            if (state.connected) "Настройки подключения" else "Подключить адаптер ELM327",
                            color = TorqmaxPalette.ivory,
                            fontSize = 14.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                        Text(
                            "Bluetooth · Wi-Fi · USB и параметры связи",
                            color = TorqmaxPalette.muted,
                            fontSize = 11.sp
                        )
                    }
                    Icon(
                        Icons.Default.Tune,
                        contentDescription = null,
                        tint = TorqmaxPalette.champagneBright
                    )
                }
            }
        }

        item {
            Text(
                "БЫСТРЫЙ ДОСТУП",
                color = TorqmaxPalette.muted,
                fontSize = 10.sp,
                fontWeight = FontWeight.SemiBold,
                letterSpacing = 1.2.sp
            )
            Spacer(Modifier.height(10.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                DashboardTile(
                    modifier = Modifier.weight(1f),
                    title = "Данные",
                    subtitle = "${state.readings.size} параметров",
                    icon = Icons.Default.Speed,
                    color = TorqmaxPalette.champagneBright,
                    onClick = onLiveDataClick
                )
                DashboardTile(
                    modifier = Modifier.weight(1f),
                    title = "Ошибки",
                    subtitle = if (troubleCodesKnown) "${state.troubleCodes.size} кодов" else "Не проверено",
                    icon = Icons.Default.ErrorOutline,
                    color = if (state.troubleCodes.isNotEmpty()) TorqmaxPalette.danger else TorqmaxPalette.success,
                    onClick = onErrorsClick
                )
            }
        }

        item {
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                DashboardTile(
                    modifier = Modifier.weight(1f),
                    title = "Проверка ЭБУ",
                    subtitle = state.healthScanMessage,
                    icon = Icons.Default.CheckCircle,
                    color = TorqmaxPalette.success,
                    onClick = onRunHealthCheck
                )
                DashboardTile(
                    modifier = Modifier.weight(1f),
                    title = "Инструменты",
                    subtitle = "Диагностика и сервис",
                    icon = Icons.Default.Tune,
                    color = TorqmaxPalette.warning,
                    onClick = onToolsClick
                )
            }
        }

        item {
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(containerColor = TorqmaxPalette.surface),
                border = androidx.compose.foundation.BorderStroke(1.dp, TorqmaxPalette.border)
            ) {
                Column(Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Default.Bolt, contentDescription = null, tint = TorqmaxPalette.champagneBright)
                        Text(
                            "Готовность систем",
                            color = TorqmaxPalette.ivory,
                            fontSize = 15.sp,
                            fontWeight = FontWeight.SemiBold,
                            modifier = Modifier.padding(start = 9.dp)
                        )
                    }
                    when {
                        state.readiness == null -> Text(
                            "Данные мониторов готовности пока не получены",
                            color = TorqmaxPalette.muted,
                            fontSize = 12.sp
                        )
                        readinessCount == 0 -> Text(
                            "ЭБУ не сообщил поддерживаемые мониторы",
                            color = TorqmaxPalette.muted,
                            fontSize = 12.sp
                        )
                        else -> Text(
                            "$readinessComplete из $readinessCount мониторов готовы",
                            color = TorqmaxPalette.ivory,
                            fontSize = 13.sp
                        )
                    }
                    Text(
                        if (state.healthScanCompletedAtMillis == null) "Комплексная проверка не завершена" else state.healthScanMessage,
                        color = TorqmaxPalette.muted,
                        fontSize = 11.sp
                    )
                }
            }
        }
    }
}

@Composable
private fun StatusChip(text: String, color: Color) {
    Surface(
        color = color.copy(alpha = 0.12f),
        shape = RoundedCornerShape(50),
        border = androidx.compose.foundation.BorderStroke(1.dp, color.copy(alpha = 0.28f))
    ) {
        Text(
            text,
            color = color,
            fontSize = 9.sp,
            fontWeight = FontWeight.SemiBold,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
        )
    }
}

@Composable
private fun DashboardTile(
    modifier: Modifier,
    title: String,
    subtitle: String,
    icon: ImageVector,
    color: Color,
    onClick: () -> Unit
) {
    Card(
        modifier = modifier.clickable(onClick = onClick),
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = TorqmaxPalette.surface),
        border = androidx.compose.foundation.BorderStroke(1.dp, TorqmaxPalette.border)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(15.dp),
            verticalArrangement = Arrangement.spacedBy(9.dp)
        ) {
            Icon(icon, contentDescription = null, tint = color, modifier = Modifier.size(23.dp))
            Text(title, color = TorqmaxPalette.ivory, fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
            Text(
                subtitle,
                color = TorqmaxPalette.muted,
                fontSize = 11.sp,
                maxLines = 2
            )
        }
    }
}
