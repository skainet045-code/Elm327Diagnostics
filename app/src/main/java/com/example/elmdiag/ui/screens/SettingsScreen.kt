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
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.rememberScrollState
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
import androidx.compose.material3.OutlinedTextField
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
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
    onConnectionClick: () -> Unit,
    onInterfaceClick: () -> Unit,
    onUnitsClick: () -> Unit,
    onVehicleClick: () -> Unit,
    onAboutClick: () -> Unit,
    reportServiceName: String,
    reportDiagnosticianName: String,
    onReportBrandingChange: (String, String) -> Unit,
    maintenanceRemainingKm: Map<String, Long>,
    maintenanceRemainingHours: Map<String, Double>,
    onMaintenanceReminderChange: (String, String, String) -> Unit
) {
    var serviceName by remember(reportServiceName) { mutableStateOf(reportServiceName) }
    var diagnosticianName by remember(reportDiagnosticianName) { mutableStateOf(reportDiagnosticianName) }
    val maintenanceItems = listOf(
        "engine-oil" to "Масло двигателя",
        "transmission-oil" to "Масло АКПП",
        "spark-plugs" to "Свечи",
        "filters" to "Фильтры"
    )
    var kmInputs by remember(maintenanceRemainingKm) { mutableStateOf(maintenanceItems.associate { it.first to (maintenanceRemainingKm[it.first]?.toString() ?: "") }) }
    var hourInputs by remember(maintenanceRemainingHours) { mutableStateOf(maintenanceItems.associate { it.first to (maintenanceRemainingHours[it.first]?.toString() ?: "") }) }
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(TorqmaxPalette.background)
            .padding(horizontal = 20.dp)
            .verticalScroll(rememberScrollState())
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

        Spacer(Modifier.height(14.dp))
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(20.dp),
            color = TorqmaxPalette.surface,
            border = androidx.compose.foundation.BorderStroke(1.dp, TorqmaxPalette.border)
        ) {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text("РЕКВИЗИТЫ МАСТЕРСКОЙ ДЛЯ PDF", color = TorqmaxPalette.champagne, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                OutlinedTextField(
                    value = serviceName,
                    onValueChange = { serviceName = it; onReportBrandingChange(it, diagnosticianName) },
                    modifier = Modifier.fillMaxWidth(),
                    label = { Text("Название сервиса") },
                    singleLine = true
                )
                OutlinedTextField(
                    value = diagnosticianName,
                    onValueChange = { diagnosticianName = it; onReportBrandingChange(serviceName, it) },
                    modifier = Modifier.fillMaxWidth(),
                    label = { Text("Имя диагноста") },
                    singleLine = true
                )
                Text("Эти реквизиты локально добавляются в шапку PDF-отчёта.", color = TorqmaxPalette.muted, fontSize = 11.sp)
            }
        }

        Spacer(Modifier.height(14.dp))
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(20.dp),
            color = TorqmaxPalette.surface,
            border = androidx.compose.foundation.BorderStroke(1.dp, TorqmaxPalette.border)
        ) {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(9.dp)) {
                Text("ИНТЕРВАЛЫ ДО ТО • ПО ЗАПИСЯМ ВЛАДЕЛЬЦА", color = TorqmaxPalette.champagne, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                Text("Введите остаток до следующего обслуживания. После сохранения приложение отсчитывает изменения только по пробегу PID A6 и наблюдаемым моточасам PID 1F.", color = TorqmaxPalette.muted, fontSize = 11.sp)
                maintenanceItems.forEach { (id, title) ->
                    Text(title, color = TorqmaxPalette.ivory, fontSize = 12.sp, fontWeight = FontWeight.Medium)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(
                            value = kmInputs[id].orEmpty(),
                            onValueChange = { value ->
                                kmInputs = kmInputs + (id to value)
                                onMaintenanceReminderChange(id, value, hourInputs[id].orEmpty())
                            },
                            modifier = Modifier.weight(1f),
                            label = { Text("Остаток, км") },
                            singleLine = true
                        )
                        OutlinedTextField(
                            value = hourInputs[id].orEmpty(),
                            onValueChange = { value ->
                                hourInputs = hourInputs + (id to value)
                                onMaintenanceReminderChange(id, kmInputs[id].orEmpty(), value)
                            },
                            modifier = Modifier.weight(1f),
                            label = { Text("Остаток, ч") },
                            singleLine = true
                        )
                    }
                }
            }
        }

        Spacer(Modifier.height(20.dp))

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
                text = "TORQMAX",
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
