package com.example.elmdiag.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.example.elmdiag.data.DiagnosticSystem
import com.example.elmdiag.data.GlobalVehicleCatalog
import com.example.elmdiag.data.RussianVehicleCatalog
import com.example.elmdiag.data.VehicleProfile
import com.example.elmdiag.data.VehicleReferenceCatalog
import com.example.elmdiag.ui.TorqmaxPalette

/** Three-step local garage wizard; catalog matches remain candidates until the ECU is identified. */
@Composable
internal fun GarageWizardDialog(
    onDismiss: () -> Unit,
    onSave: (VehicleProfile) -> Unit,
) {
    val context = LocalContext.current
    val referenceCatalog = remember(context) {
        runCatching { VehicleReferenceCatalog(context).carCatalog() }.getOrDefault(emptyList())
    }
    var step by remember { mutableIntStateOf(1) }
    var search by remember { mutableStateOf("") }
    var make by remember { mutableStateOf("") }
    var model by remember { mutableStateOf("") }
    var year by remember { mutableStateOf("") }
    var name by remember { mutableStateOf("") }
    var engine by remember { mutableStateOf("") }
    var ecu by remember { mutableStateOf("") }
    var vin by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Гараж • шаг $step из 3") },
        text = {
            Column(
                modifier = Modifier.heightIn(max = 440.dp).verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(9.dp)
            ) {
                Row(horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                    listOf("Марка", "Модель", "Двигатель / ЭБУ").forEachIndexed { index, label ->
                        FilterChip(selected = step == index + 1, onClick = {
                            if (index + 1 < step) step = index + 1
                        }, label = { Text(label) })
                    }
                }
                when (step) {
                    1 -> {
                        Text("ВЫБЕРИТЕ МАРКУ", style = MaterialTheme.typography.labelLarge, color = TorqmaxPalette.champagne)
                        OutlinedTextField(search, { search = it }, label = { Text("Поиск марки / модели / страны") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                        val catalogMakes = referenceCatalog.filter { entry ->
                            search.isBlank() || entry.make.contains(search, ignoreCase = true) ||
                                entry.aliases.any { it.contains(search, ignoreCase = true) } ||
                                entry.models.any { it.name.contains(search, ignoreCase = true) }
                        }.map { it.make }
                        (catalogMakes + GlobalVehicleCatalog.search(search).map { it.name }).distinct().take(36).forEach { candidate ->
                            FilterChip(
                                selected = make == candidate.name,
                                onClick = { make = candidate.name; model = ""; ecu = "" },
                                label = { Text(candidate.name) }
                            )
                        }
                        OutlinedTextField(make, { make = it; model = "" }, label = { Text("Марка (можно ввести вручную)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                        Text("Выбор марки не подтверждает совместимость ЭБУ.", style = MaterialTheme.typography.bodySmall, color = TorqmaxPalette.muted)
                    }
                    2 -> {
                        Text("МОДЕЛЬ И ПОКОЛЕНИЕ", style = MaterialTheme.typography.labelLarge, color = TorqmaxPalette.champagne)
                        GlobalVehicleCatalog.makes.firstOrNull { it.name == make }?.let {
                            Text("Страна: ${it.country} • Регион: ${it.region}", style = MaterialTheme.typography.labelSmall, color = TorqmaxPalette.muted)
                        }
                        val catalogModels = referenceCatalog.firstOrNull { entry ->
                            entry.make.equals(make, ignoreCase = true) ||
                                entry.aliases.any { it.equals(make, ignoreCase = true) }
                        }?.models?.map { it.name }.orEmpty()
                        (catalogModels + GlobalVehicleCatalog.modelsFor(make)).distinct().forEach { candidate ->
                            FilterChip(selected = model == candidate, onClick = { model = candidate }, label = { Text(candidate) })
                        }
                        OutlinedTextField(model, { model = it }, label = { Text("Модель / поколение") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                        OutlinedTextField(year, { year = it }, label = { Text("Год выпуска") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                        OutlinedTextField(name, { name = it }, label = { Text("Название в гараже (необязательно)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    }
                    else -> {
                        Text("ДВИГАТЕЛЬ И ПРОФИЛЬ ЭБУ", style = MaterialTheme.typography.labelLarge, color = TorqmaxPalette.champagne)
                        OutlinedTextField(engine, { engine = it }, label = { Text("Тип двигателя / объём") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                        val controllers = RussianVehicleCatalog.controllersFor(make)
                            .filter { it.system == DiagnosticSystem.ENGINE }
                            .distinctBy { it.controller }
                        if (controllers.isNotEmpty()) {
                            Text("СЕМЕЙСТВА ЭБУ ИЗ КАТАЛОГА", style = MaterialTheme.typography.labelSmall, color = TorqmaxPalette.muted)
                            controllers.forEach { candidate ->
                                FilterChip(selected = ecu == candidate.controller, onClick = { ecu = candidate.controller }, label = { Text(candidate.controller) })
                            }
                            Text("Это кандидаты по марке, а не автоматическое подтверждение блока. ATSP/ATSH и нестандартные диагностические сессии включаются только для проверенного профиля.", style = MaterialTheme.typography.bodySmall, color = TorqmaxPalette.warning)
                        } else {
                            listOf("Автоматический OBD-II", "CAN / UDS • после идентификации").forEach { candidate ->
                                FilterChip(selected = ecu == candidate, onClick = { ecu = candidate }, label = { Text(candidate) })
                            }
                            Text("Для неизвестной конфигурации сохраняется безопасный универсальный OBD-II профиль; UDS включается только после фактического определения протокола и адреса ЭБУ.", style = MaterialTheme.typography.bodySmall, color = TorqmaxPalette.warning)
                        }
                        OutlinedTextField(vin, { vin = it.uppercase().take(17) }, label = { Text("VIN (необязательно)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    }
                }
            }
        },
        confirmButton = {
            TextButton(
                enabled = when (step) { 1 -> make.isNotBlank(); 2 -> model.isNotBlank(); else -> make.isNotBlank() && model.isNotBlank() },
                onClick = {
                    if (step < 3) step++
                    else {
                        val display = name.ifBlank { "${make.trim()} ${model.trim()}" }
                        val engineProfile = listOf(engine.trim(), ecu.takeIf { it.isNotBlank() }?.let { "ЭБУ: $it" })
                            .filterNotNull().filter { it.isNotBlank() }.joinToString(" • ")
                        onSave(VehicleProfile(
                            name = display.trim(), make = make.trim(), model = model.trim(),
                            year = year.trim(), engine = engineProfile, vin = vin.trim()
                        ))
                    }
                }
            ) { Text(if (step < 3) "Далее" else "Сохранить автомобиль") }
        },
        dismissButton = {
            TextButton(onClick = { if (step > 1) step-- else onDismiss() }) {
                Text(if (step > 1) "Назад" else "Отмена")
            }
        }
    )
}
