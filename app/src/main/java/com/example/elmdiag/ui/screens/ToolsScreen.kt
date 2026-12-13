package com.example.elmdiag.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.BatteryChargingFull
import androidx.compose.material.icons.filled.CarRepair
import androidx.compose.material.icons.filled.Checklist
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Memory
import androidx.compose.material.icons.filled.WarningAmber
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.elmdiag.ui.MainViewModel
import com.example.elmdiag.ui.theme.AccentBlue
import com.example.elmdiag.ui.theme.AppBackground
import com.example.elmdiag.ui.theme.CardBorder
import com.example.elmdiag.ui.theme.CardSurface
import com.example.elmdiag.ui.theme.PrimaryText
import com.example.elmdiag.ui.theme.SecondaryText
import com.example.elmdiag.ui.theme.StatusError
import com.example.elmdiag.ui.theme.StatusSuccess
import com.example.elmdiag.ui.theme.StatusWarning

private data class ToolAction(
    val title: String,
    val subtitle: String,
    val icon: ImageVector,
    val tint: Color
)

@Composable
fun ToolsScreen(
    viewModel: MainViewModel,
    onBack: () -> Unit,
    onNavigateToErrors: () -> Unit,
    onNavigateToReadiness: () -> Unit,
    onNavigateToOverview: () -> Unit,
    onNavigateToSessions: () -> Unit,
    onAdapterClick: () -> Unit
) {
    val state by viewModel.state.collectAsState()
    var showSafetyInfo by remember { mutableStateOf(false) }
    var showAdaptationInfo by remember { mutableStateOf(false) }

    val actions = listOf(
        ToolAction("Коды ошибок", "Чтение сохранённых DTC", Icons.Filled.WarningAmber, StatusError),
        ToolAction("Готовность систем", "Мониторы OBD-II", Icons.Filled.Checklist, StatusSuccess),
        ToolAction("Идентификация ЭБУ", "VIN и данные блока", Icons.Filled.Memory, AccentBlue),
        ToolAction("Стоп-кадр", "Снимок параметров ошибки", Icons.Filled.CarRepair, StatusWarning),
        ToolAction("Адаптер", "Настройки подключения и самопроверка ELM327", Icons.Filled.BatteryChargingFull, AccentBlue),
        ToolAction("Обучение и адаптации", "Условия выполнения и поддержка ЭБУ", Icons.Filled.Checklist, StatusWarning),
        ToolAction("Журнал диагностики", "История сеансов, метки и чёрный ящик", Icons.Filled.Info, AccentBlue)
    )

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(AppBackground)
            .padding(horizontal = 16.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(top = 12.dp, bottom = 16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = onBack) {
                Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Назад", tint = PrimaryText)
            }
            Text(
                text = "Инструменты",
                color = PrimaryText,
                fontSize = 21.sp,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.weight(1f)
            )
        }

        LazyVerticalGrid(
            columns = GridCells.Fixed(2),
            modifier = Modifier.weight(1f).testTag("tools_actions_grid"),
            contentPadding = PaddingValues(bottom = 16.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            items(actions) { action ->
                ToolCard(
                    action = action,
                    enabled = !state.busy
                ) {
                    when (action.title) {
                        "Коды ошибок" -> {
                            onNavigateToErrors()
                            viewModel.readTroubleCodes()
                        }
                        "Готовность систем" -> {
                            viewModel.readReadiness()
                            onNavigateToReadiness()
                        }
                        "Идентификация ЭБУ" -> {
                            onNavigateToOverview()
                            viewModel.readVehicleInfo()
                        }
                        "Стоп-кадр" -> {
                            onNavigateToErrors()
                            viewModel.readFreezeFrame()
                        }
                        "Адаптер" -> onAdapterClick()
                        "Обучение и адаптации" -> showAdaptationInfo = true
                        "Журнал диагностики" -> onNavigateToSessions()
                    }
                }
            }
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(bottom = 14.dp)
                .background(Color(0x1AFF9100), RoundedCornerShape(12.dp))
                .border(1.dp, StatusWarning.copy(alpha = 0.35f), RoundedCornerShape(12.dp))
                .clickable { showSafetyInfo = true }
                .padding(13.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(Icons.Filled.Info, contentDescription = null, tint = StatusWarning)
            Text(
                text = "Исполнительные тесты и сбросы заблокированы до проверки безопасных условий и поддержки ЭБУ.",
                color = SecondaryText,
                fontSize = 11.sp,
                lineHeight = 16.sp,
                modifier = Modifier.weight(1f).padding(start = 10.dp),
                maxLines = 3,
                overflow = TextOverflow.Clip
            )
        }
    }

    if (showAdaptationInfo) {
        AlertDialog(
            onDismissRequest = { showAdaptationInfo = false },
            title = { Text("Обучение и адаптации") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Подготовка автомобиля", fontWeight = FontWeight.SemiBold)
                    Text("1. Автомобиль надёжно зафиксирован, коробка в P/N или нейтрали, стояночный тормоз включён.")
                    Text("2. Зажигание включено, двигатель заглушён. Перед любой процедурой требуется подтверждённое актуальное значение RPM = 0.")
                    Text("3. Температура охлаждающей жидкости должна соответствовать заводской процедуре; условие выше 75 °C применимо не ко всем блокам.")
                    Text("4. Поддержка адаптации дросселя, ДПКВ, ЭУР и трансмиссии зависит от точного номера ЭБУ и версии ПО.")
                    Text(
                        "Запуск команд сброса и обучения пока недоступен: в приложении нет проверенных OEM-процедур для выбранного блока. Не выполняйте адаптацию по универсальной инструкции.",
                        color = StatusWarning
                    )
                }
            },
            confirmButton = {
                TextButton(onClick = { showAdaptationInfo = false }) { Text("Понятно") }
            },
            containerColor = CardSurface,
            titleContentColor = PrimaryText,
            textContentColor = SecondaryText
        )
    }

    if (showSafetyInfo) {
        AlertDialog(
            onDismissRequest = { showSafetyInfo = false },
            title = { Text("Безопасность диагностики") },
            text = {
                Text(
                    "Команды управления исполнительными механизмами и сброса ЭБУ не отправляются. Для их включения нужны подтверждённые сервисные процедуры конкретного блока, проверка совместимости и блокировка запуска при движении автомобиля."
                )
            },
            confirmButton = {
                TextButton(onClick = { showSafetyInfo = false }) {
                    Text("Понятно")
                }
            },
            containerColor = CardSurface,
            titleContentColor = PrimaryText,
            textContentColor = SecondaryText
        )
    }
}

@Composable
private fun ToolCard(
    action: ToolAction,
    enabled: Boolean,
    onClick: () -> Unit
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .height(154.dp)
            .clickable(enabled = enabled, onClick = onClick),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = CardSurface),
        border = androidx.compose.foundation.BorderStroke(1.dp, CardBorder)
    ) {
        Column(
            modifier = Modifier.fillMaxSize().padding(14.dp),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Box(
                modifier = Modifier
                    .size(42.dp)
                    .background(action.tint.copy(alpha = if (enabled) 0.14f else 0.06f), RoundedCornerShape(12.dp)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    action.icon,
                    contentDescription = null,
                    tint = action.tint.copy(alpha = if (enabled) 1f else 0.45f),
                    modifier = Modifier.size(23.dp)
                )
            }
            Column {
                Text(
                    text = action.title,
                    color = PrimaryText.copy(alpha = if (enabled) 1f else 0.55f),
                    fontSize = 13.sp,
                    fontWeight = FontWeight.SemiBold,
                    lineHeight = 17.sp
                )
                Spacer(Modifier.height(4.dp))
                Text(
                    text = action.subtitle,
                    color = SecondaryText,
                    fontSize = 10.sp,
                    lineHeight = 14.sp
                )
            }
        }
    }
}
