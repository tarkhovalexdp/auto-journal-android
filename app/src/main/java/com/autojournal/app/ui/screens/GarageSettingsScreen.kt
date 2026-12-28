package com.autojournal.app.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.TableChart
import androidx.compose.material.icons.filled.Upload
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.autojournal.app.data.CarEntity
import com.autojournal.app.data.UserSettings
import com.autojournal.app.domain.AppCurrency
import com.autojournal.app.domain.CarSummary
import com.autojournal.app.domain.MaintenanceIntervalBounds
import com.autojournal.app.domain.ServiceUrgency
import com.autojournal.app.ui.components.ConfirmDeleteDialog
import com.autojournal.app.ui.components.Formatters
import com.autojournal.app.ui.components.SimpleDatePickerDialog
import com.autojournal.app.ui.theme.StatusDanger
import com.autojournal.app.ui.theme.StatusGreen
import com.autojournal.app.ui.theme.StatusWarning
import kotlin.math.roundToInt

@Composable
fun GarageSettingsScreen(
    carSummaries: List<CarSummary>,
    activeCar: CarEntity?,
    settings: UserSettings,
    onSelectCar: (Long) -> Unit,
    onSaveCar: (CarEntity) -> Unit,
    onDeleteCar: (CarEntity) -> Unit,
    onSelectCurrency: (AppCurrency) -> Unit,
    onSelectMaintenanceInterval: (Int) -> Unit,
    onExportJsonClick: () -> Unit,
    onImportJsonClick: () -> Unit,
    onExportCsvClick: () -> Unit,
    onShowMessage: (String) -> Unit
) {
    var editingCar by remember { mutableStateOf<CarEntity?>(null) }
    var showCarDialog by remember { mutableStateOf(false) }
    var deletingCar by remember { mutableStateOf<CarEntity?>(null) }
    val clipboard = LocalClipboardManager.current

    val activeIntervalKm = activeCar?.maintenanceIntervalKm ?: settings.defaultMaintenanceIntervalKm
    var sliderValue by remember(activeIntervalKm) {
        mutableFloatStateOf(activeIntervalKm.toFloat())
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 36.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Мои автомобили (${carSummaries.size})",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
                Button(
                    onClick = {
                        editingCar = null
                        showCarDialog = true
                    },
                    contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp)
                ) {
                    Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Добавить авто")
                }
            }
        }

        items(carSummaries, key = { it.car.id }) { summary ->
            val isActive = summary.car.id == activeCar?.id
            CarProfileCard(
                summary = summary,
                isActive = isActive,
                canDelete = carSummaries.size > 1,
                onSelect = { onSelectCar(summary.car.id) },
                onEdit = {
                    editingCar = summary.car
                    showCarDialog = true
                },
                onDelete = { deletingCar = summary.car },
                onCopyVin = { vin ->
                    clipboard.setText(AnnotatedString(vin))
                    onShowMessage("VIN скопирован в буфер обмена")
                }
            )
        }

        item {
            Text(
                text = "Настройки",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.padding(top = 8.dp)
            )
        }

        item {
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Text(
                        text = "Валюта по умолчанию",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        AppCurrency.entries.forEach { currency ->
                            FilterChip(
                                selected = settings.currency == currency,
                                onClick = { onSelectCurrency(currency) },
                                label = { Text("${currency.symbol} ${currency.code}") },
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }

                    HorizontalDivider()

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Пробег до следующего ТО",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.SemiBold
                            )
                            Text(
                                text = activeCar?.let { "Для «${it.name}» и новых авто" } ?: "Диапазон 5 000 – 15 000 км",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = MaterialTheme.colorScheme.primaryContainer
                        ) {
                            Text(
                                text = Formatters.km(sliderValue.roundToInt()),
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onPrimaryContainer,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                            )
                        }
                    }

                    Slider(
                        value = sliderValue,
                        onValueChange = { raw ->
                            val snapped = ((raw / MaintenanceIntervalBounds.STEP_KM).roundToInt() *
                                MaintenanceIntervalBounds.STEP_KM)
                                .coerceIn(MaintenanceIntervalBounds.MIN_KM, MaintenanceIntervalBounds.MAX_KM)
                            sliderValue = snapped.toFloat()
                        },
                        onValueChangeFinished = {
                            onSelectMaintenanceInterval(sliderValue.roundToInt())
                        },
                        valueRange = MaintenanceIntervalBounds.MIN_KM.toFloat()..MaintenanceIntervalBounds.MAX_KM.toFloat(),
                        steps = ((MaintenanceIntervalBounds.MAX_KM - MaintenanceIntervalBounds.MIN_KM) /
                            MaintenanceIntervalBounds.STEP_KM) - 1
                    )

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        MaintenanceIntervalBounds.PRESETS.forEach { preset ->
                            FilterChip(
                                selected = sliderValue.roundToInt() == preset,
                                onClick = {
                                    sliderValue = preset.toFloat()
                                    onSelectMaintenanceInterval(preset)
                                },
                                label = { Text("${preset / 1000}${if (preset % 1000 != 0) ",5" else ""} тыс.") }
                            )
                        }
                    }
                }
            }
        }

        item {
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text(
                        text = "Резервная копия и экспорт",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold
                    )
                    Text(
                        text = "Сохраните все автомобили, заправки и историю ТО в файл, чтобы перенести данные на другой телефон или открыть в Excel.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedButton(
                            onClick = onExportJsonClick,
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(Icons.Default.Download, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Бэкап JSON")
                        }
                        OutlinedButton(
                            onClick = onImportJsonClick,
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(Icons.Default.Upload, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Восстановить")
                        }
                    }
                    OutlinedButton(
                        onClick = onExportCsvClick,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Icon(Icons.Default.TableChart, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Экспорт всех расходов в CSV (Excel)")
                    }
                }
            }
        }
    }

    if (showCarDialog) {
        CarEditorDialog(
            existing = editingCar,
            defaultIntervalKm = settings.defaultMaintenanceIntervalKm,
            onSave = { car ->
                onSaveCar(car)
                showCarDialog = false
                editingCar = null
            },
            onDismiss = {
                showCarDialog = false
                editingCar = null
            }
        )
    }

    deletingCar?.let { car ->
        ConfirmDeleteDialog(
            title = "Удалить автомобиль?",
            message = "Автомобиль «${car.name}» и все связанные с ним записи о заправках и ТО будут удалены.",
            onConfirm = {
                onDeleteCar(car)
                deletingCar = null
            },
            onDismiss = { deletingCar = null }
        )
    }
}

@Composable
private fun CarProfileCard(
    summary: CarSummary,
    isActive: Boolean,
    canDelete: Boolean,
    onSelect: () -> Unit,
    onEdit: () -> Unit,
    onDelete: () -> Unit,
    onCopyVin: (String) -> Unit
) {
    val car = summary.car
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onSelect),
        shape = RoundedCornerShape(18.dp),
        border = if (isActive) BorderStroke(2.dp, MaterialTheme.colorScheme.primary) else null,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = if (isActive) 2.dp else 1.dp)
    ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.weight(1f)
                ) {
                    if (isActive) {
                        Icon(
                            imageVector = Icons.Default.CheckCircle,
                            contentDescription = "Активное авто",
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(20.dp)
                        )
                        Spacer(Modifier.width(8.dp))
                    }
                    Column {
                        Text(
                            text = car.name,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                        val subtitle = listOfNotNull(
                            car.makeModel.takeIf { it.isNotBlank() },
                            car.year?.toString()
                        ).joinToString(" · ")
                        if (subtitle.isNotBlank()) {
                            Text(
                                text = subtitle,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }

                Row {
                    IconButton(onClick = onEdit, modifier = Modifier.size(34.dp)) {
                        Icon(Icons.Default.Edit, contentDescription = "Редактировать", modifier = Modifier.size(18.dp))
                    }
                    if (canDelete) {
                        IconButton(onClick = onDelete, modifier = Modifier.size(34.dp)) {
                            Icon(
                                Icons.Default.DeleteOutline,
                                contentDescription = "Удалить",
                                tint = MaterialTheme.colorScheme.error,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text(
                    text = "Пробег: ${summary.latestOdometerKm?.let { Formatters.km(it) } ?: "—"}",
                    style = MaterialTheme.typography.bodySmall,
                    fontWeight = FontWeight.Medium
                )
                Text(
                    text = "Интервал ТО: ${Formatters.km(car.maintenanceIntervalKm)}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            summary.serviceStatus.kmRemaining?.let { remaining ->
                val color = when (summary.serviceStatus.urgency) {
                    ServiceUrgency.OVERDUE -> StatusDanger
                    ServiceUrgency.SOON -> StatusWarning
                    ServiceUrgency.OK -> StatusGreen
                    ServiceUrgency.UNKNOWN -> MaterialTheme.colorScheme.onSurfaceVariant
                }
                val text = if (remaining <= 0) {
                    "ТО просрочено на ${Formatters.km(-remaining)}"
                } else {
                    "До следующего ТО: ${Formatters.km(remaining)}"
                }
                Text(
                    text = text,
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = color
                )
            }

            if (car.vin.isNotBlank()) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.clickable { onCopyVin(car.vin) }
                ) {
                    Text(
                        text = "VIN: ${car.vin}",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(Modifier.width(6.dp))
                    Icon(
                        imageVector = Icons.Default.ContentCopy,
                        contentDescription = "Копировать VIN",
                        modifier = Modifier.size(14.dp),
                        tint = MaterialTheme.colorScheme.primary
                    )
                }
            }

            if (car.oilSpec.isNotBlank()) {
                Text(
                    text = "Масло: ${car.oilSpec}",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            car.insuranceExpiryMillis?.let { expiry ->
                val days = Formatters.daysUntil(expiry)
                val insColor = when {
                    days < 0 -> StatusDanger
                    days <= 30 -> StatusWarning
                    else -> StatusGreen
                }
                val insLabel = when {
                    days < 0 -> "Страховка истекла (${Formatters.date(expiry)})"
                    days == 0L -> "Страховка заканчивается сегодня"
                    else -> "Страховка до ${Formatters.date(expiry)} (осталось $days дн.)"
                }
                Text(
                    text = insLabel,
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.Medium,
                    color = insColor
                )
            }

            Text(
                text = "Заправок: ${summary.fuelEntryCount} · Записей ТО: ${summary.maintenanceEntryCount}",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
fun CarEditorDialog(
    existing: CarEntity?,
    defaultIntervalKm: Int,
    onSave: (CarEntity) -> Unit,
    onDismiss: () -> Unit
) {
    var name by remember { mutableStateOf(existing?.name ?: "") }
    var makeModel by remember { mutableStateOf(existing?.makeModel ?: "") }
    var yearText by remember { mutableStateOf(existing?.year?.toString() ?: "") }
    var vin by remember { mutableStateOf(existing?.vin ?: "") }
    var oilSpec by remember { mutableStateOf(existing?.oilSpec ?: "") }
    var insuranceExpiryMillis by remember { mutableStateOf(existing?.insuranceExpiryMillis) }
    var intervalSlider by remember {
        mutableFloatStateOf(
            (existing?.maintenanceIntervalKm ?: defaultIntervalKm)
                .coerceIn(MaintenanceIntervalBounds.MIN_KM, MaintenanceIntervalBounds.MAX_KM)
                .toFloat()
        )
    }
    var showInsurancePicker by remember { mutableStateOf(false) }
    var errorText by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                text = if (existing == null) "Новый автомобиль" else "Редактировать авто",
                fontWeight = FontWeight.Bold
            )
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it; errorText = null },
                    label = { Text("Название (например: Skoda Octavia)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = makeModel,
                    onValueChange = { makeModel = it },
                    label = { Text("Модель / двигатель (необязательно)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = yearText,
                    onValueChange = { yearText = it },
                    label = { Text("Год выпуска") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = vin,
                    onValueChange = { vin = it.uppercase() },
                    label = { Text("VIN-код (удобно копировать для запчастей)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = oilSpec,
                    onValueChange = { oilSpec = it },
                    label = { Text("Масло / допуск (например: 5W-30)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f),
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { showInsurancePicker = true }
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Default.CalendarMonth, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(8.dp))
                            Text(
                                text = insuranceExpiryMillis?.let { "Страховка до: ${Formatters.date(it)}" }
                                    ?: "Указать срок страховки",
                                style = MaterialTheme.typography.bodyMedium
                            )
                        }
                        if (insuranceExpiryMillis != null) {
                            Text(
                                text = "Сброс",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.error,
                                modifier = Modifier.clickable { insuranceExpiryMillis = null }
                            )
                        }
                    }
                }

                Column {
                    Text(
                        text = "Интервал ТО: ${Formatters.km(intervalSlider.roundToInt())}",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.SemiBold
                    )
                    Slider(
                        value = intervalSlider,
                        onValueChange = { raw ->
                            val snapped = ((raw / MaintenanceIntervalBounds.STEP_KM).roundToInt() *
                                MaintenanceIntervalBounds.STEP_KM)
                                .coerceIn(MaintenanceIntervalBounds.MIN_KM, MaintenanceIntervalBounds.MAX_KM)
                            intervalSlider = snapped.toFloat()
                        },
                        valueRange = MaintenanceIntervalBounds.MIN_KM.toFloat()..MaintenanceIntervalBounds.MAX_KM.toFloat(),
                        steps = ((MaintenanceIntervalBounds.MAX_KM - MaintenanceIntervalBounds.MIN_KM) /
                            MaintenanceIntervalBounds.STEP_KM) - 1
                    )
                }

                errorText?.let { err ->
                    Text(
                        text = err,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.error
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val trimmedName = name.trim()
                    val parsedYear = yearText.trim().takeIf { it.isNotEmpty() }?.toIntOrNull()
                    when {
                        trimmedName.isEmpty() -> errorText = "Введите название автомобиля"
                        yearText.isNotBlank() && (parsedYear == null || parsedYear !in 1950..2035) -> {
                            errorText = "Укажите корректный год выпуска"
                        }
                        else -> onSave(
                            CarEntity(
                                id = existing?.id ?: 0L,
                                name = trimmedName,
                                makeModel = makeModel.trim(),
                                year = parsedYear,
                                vin = vin.trim(),
                                oilSpec = oilSpec.trim(),
                                insuranceExpiryMillis = insuranceExpiryMillis,
                                maintenanceIntervalKm = intervalSlider.roundToInt(),
                                createdAtMillis = existing?.createdAtMillis ?: System.currentTimeMillis()
                            )
                        )
                    }
                }
            ) {
                Text("Сохранить")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Отмена")
            }
        }
    )

    if (showInsurancePicker) {
        SimpleDatePickerDialog(
            initialMillis = insuranceExpiryMillis ?: System.currentTimeMillis(),
            onDateSelected = {
                insuranceExpiryMillis = it
                showInsurancePicker = false
            },
            onDismiss = { showInsurancePicker = false }
        )
    }
}
