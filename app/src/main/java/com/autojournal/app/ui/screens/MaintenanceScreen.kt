package com.autojournal.app.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.material.icons.filled.Build
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Speed
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.autojournal.app.data.CarEntity
import com.autojournal.app.data.MaintenanceEntryEntity
import com.autojournal.app.domain.AppCurrency
import com.autojournal.app.domain.MaintenanceWorkType
import com.autojournal.app.domain.ServiceStatus
import com.autojournal.app.domain.ServiceUrgency
import com.autojournal.app.ui.components.ConfirmDeleteDialog
import com.autojournal.app.ui.components.EmptyStateCard
import com.autojournal.app.ui.components.Formatters
import com.autojournal.app.ui.components.SimpleDatePickerDialog
import com.autojournal.app.ui.theme.ServiceTeal
import com.autojournal.app.ui.theme.StatusDanger
import com.autojournal.app.ui.theme.StatusGreen
import com.autojournal.app.ui.theme.StatusWarning
import kotlin.math.abs

@Composable
fun MaintenanceScreen(
    activeCar: CarEntity?,
    entries: List<MaintenanceEntryEntity>,
    serviceStatus: ServiceStatus,
    defaultCurrency: AppCurrency,
    latestOdometerKm: Int?,
    onSaveEntry: (MaintenanceEntryEntity) -> Unit,
    onDeleteEntry: (MaintenanceEntryEntity) -> Unit,
    onOpenSettingsClick: () -> Unit
) {
    var editingEntry by remember { mutableStateOf<MaintenanceEntryEntity?>(null) }
    var showAddDialog by remember { mutableStateOf(false) }
    var deletingEntry by remember { mutableStateOf<MaintenanceEntryEntity?>(null) }

    Scaffold(
        floatingActionButton = {
            if (activeCar != null) {
                FloatingActionButton(
                    onClick = {
                        editingEntry = null
                        showAddDialog = true
                    },
                    containerColor = MaterialTheme.colorScheme.secondary,
                    contentColor = MaterialTheme.colorScheme.onSecondary
                ) {
                    Icon(Icons.Default.Add, contentDescription = "Добавить ТО")
                }
            }
        }
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 92.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                ServiceTrackerCard(
                    status = serviceStatus,
                    onConfigureIntervalClick = onOpenSettingsClick
                )
            }

            if (entries.isEmpty()) {
                item {
                    EmptyStateCard(
                        icon = Icons.Default.Build,
                        title = "История ТО пуста",
                        subtitle = "Нажмите «+», чтобы отметить выполненные работы (масло, фильтры, тормоза и др.). Приложение автоматически начнёт отсчёт до следующего ТО."
                    )
                }
            } else {
                item {
                    Text(
                        text = "Выполненные работы (${entries.size})",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(top = 4.dp)
                    )
                }

                items(entries, key = { it.id }) { entry ->
                    MaintenanceEntryCard(
                        entry = entry,
                        onClick = {
                            editingEntry = entry
                            showAddDialog = true
                        },
                        onDeleteClick = { deletingEntry = entry }
                    )
                }
            }
        }
    }

    if (showAddDialog && activeCar != null) {
        MaintenanceEntryDialog(
            carId = activeCar.id,
            existing = editingEntry,
            defaultCurrency = defaultCurrency,
            latestOdometerKm = latestOdometerKm,
            onSave = { entry ->
                onSaveEntry(entry)
                showAddDialog = false
                editingEntry = null
            },
            onDismiss = {
                showAddDialog = false
                editingEntry = null
            }
        )
    }

    deletingEntry?.let { entry ->
        ConfirmDeleteDialog(
            title = "Удалить запись ТО?",
            message = "Запись от ${Formatters.date(entry.dateMillis)} будет удалена.",
            onConfirm = {
                onDeleteEntry(entry)
                deletingEntry = null
            },
            onDismiss = { deletingEntry = null }
        )
    }
}

@Composable
private fun ServiceTrackerCard(
    status: ServiceStatus,
    onConfigureIntervalClick: () -> Unit
) {
    val accentColor = when (status.urgency) {
        ServiceUrgency.OK -> StatusGreen
        ServiceUrgency.SOON -> StatusWarning
        ServiceUrgency.OVERDUE -> StatusDanger
        ServiceUrgency.UNKNOWN -> MaterialTheme.colorScheme.primary
    }

    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(
                        text = "Следующее ТО",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "Интервал: ${Formatters.km(status.intervalKm)}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                TextButton(onClick = onConfigureIntervalClick) {
                    Icon(Icons.Default.Tune, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Настроить")
                }
            }

            Spacer(Modifier.height(10.dp))

            if (status.kmRemaining == null || status.nextServiceOdometerKm == null) {
                Text(
                    text = "Добавьте запись о замене масла (или любое ТО), чтобы отслеживать остаток пробега до следующего обслуживания.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            } else {
                val headline = when {
                    status.kmRemaining <= 0 -> "Пора на ТО! Просрочено на ${Formatters.km(abs(status.kmRemaining))}"
                    status.urgency == ServiceUrgency.SOON -> "Скоро ТО: осталось ${Formatters.km(status.kmRemaining)}"
                    else -> "Осталось ${Formatters.km(status.kmRemaining)}"
                }

                Text(
                    text = headline,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = accentColor
                )

                Spacer(Modifier.height(8.dp))

                LinearProgressIndicator(
                    progress = { status.progress },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(10.dp)
                        .clip(RoundedCornerShape(5.dp)),
                    color = accentColor,
                    trackColor = MaterialTheme.colorScheme.surfaceVariant
                )

                Spacer(Modifier.height(8.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = "Прошлое ТО: ${status.lastServiceOdometerKm?.let { Formatters.km(it) } ?: "—"}",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(
                        text = "Цель: ${Formatters.km(status.nextServiceOdometerKm)}",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun MaintenanceEntryCard(
    entry: MaintenanceEntryEntity,
    onClick: () -> Unit,
    onDeleteClick: () -> Unit
) {
    val currency = AppCurrency.fromCode(entry.currencyCode)
    val total = entry.materialsCost + entry.laborCost
    val works = remember(entry.workTypesCsv, entry.customWork) {
        buildList {
            MaintenanceWorkType.fromCsv(entry.workTypesCsv)
                .filter { it != MaintenanceWorkType.OTHER }
                .forEach { add(it.shortTitle) }
            if (entry.customWork.isNotBlank()) {
                add(entry.customWork.trim())
            }
        }
    }

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = Formatters.date(entry.dateMillis),
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold
                    )
                    Spacer(Modifier.width(10.dp))
                    Icon(
                        imageVector = Icons.Default.Speed,
                        contentDescription = null,
                        modifier = Modifier.size(14.dp),
                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(Modifier.width(4.dp))
                    Text(
                        text = Formatters.km(entry.odometerKm),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                IconButton(
                    onClick = onDeleteClick,
                    modifier = Modifier.size(32.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.DeleteOutline,
                        contentDescription = "Удалить",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }

            if (works.isNotEmpty()) {
                Spacer(Modifier.height(8.dp))
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    works.forEach { workLabel ->
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = MaterialTheme.colorScheme.secondaryContainer
                        ) {
                            Text(
                                text = workLabel,
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSecondaryContainer,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                            )
                        }
                    }
                }
            }

            Spacer(Modifier.height(10.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Bottom
            ) {
                Column {
                    Text(
                        text = "Материалы: ${Formatters.money(entry.materialsCost, currency)}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(
                        text = "Работы: ${Formatters.money(entry.laborCost, currency)}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                Text(
                    text = Formatters.money(total, currency),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = ServiceTeal
                )
            }

            if (entry.note.isNotBlank()) {
                Spacer(Modifier.height(6.dp))
                Text(
                    text = entry.note,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

@Composable
private fun MaintenanceEntryDialog(
    carId: Long,
    existing: MaintenanceEntryEntity?,
    defaultCurrency: AppCurrency,
    latestOdometerKm: Int?,
    onSave: (MaintenanceEntryEntity) -> Unit,
    onDismiss: () -> Unit
) {
    var dateMillis by remember { mutableLongStateOf(existing?.dateMillis ?: System.currentTimeMillis()) }
    var odometerText by remember {
        mutableStateOf(
            existing?.odometerKm?.toString() ?: latestOdometerKm?.toString() ?: ""
        )
    }
    var selectedWorks by remember {
        mutableStateOf(
            existing?.let { MaintenanceWorkType.fromCsv(it.workTypesCsv).toSet() } ?: emptySet()
        )
    }
    var customWork by remember { mutableStateOf(existing?.customWork ?: "") }
    var materialsText by remember {
        mutableStateOf(
            existing?.materialsCost?.takeIf { it > 0 }?.toString() ?: ""
        )
    }
    var laborText by remember {
        mutableStateOf(
            existing?.laborCost?.takeIf { it > 0 }?.toString() ?: ""
        )
    }
    var currency by remember {
        mutableStateOf(
            existing?.let { AppCurrency.fromCode(it.currencyCode) } ?: defaultCurrency
        )
    }
    var note by remember { mutableStateOf(existing?.note ?: "") }
    var showDatePicker by remember { mutableStateOf(false) }
    var errorText by remember { mutableStateOf<String?>(null) }

    val totalPreview = (Formatters.parseDecimal(materialsText) ?: 0.0) +
        (Formatters.parseDecimal(laborText) ?: 0.0)

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                text = if (existing == null) "Новое ТО" else "Редактировать ТО",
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
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f),
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { showDatePicker = true }
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Default.CalendarMonth, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(8.dp))
                            Text("Дата: ${Formatters.date(dateMillis)}", fontWeight = FontWeight.Medium)
                        }
                        Text(
                            text = "Изменить",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                }

                OutlinedTextField(
                    value = odometerText,
                    onValueChange = { odometerText = it; errorText = null },
                    label = { Text("Пробег на момент работ (км)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                Text(
                    text = "Выполненные работы",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold,
                    modifier = Modifier.padding(top = 4.dp)
                )

                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.35f))
                        .padding(vertical = 4.dp)
                ) {
                    MaintenanceWorkType.entries.forEach { workType ->
                        val checked = selectedWorks.contains(workType)
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    selectedWorks = if (checked) {
                                        selectedWorks - workType
                                    } else {
                                        selectedWorks + workType
                                    }
                                    errorText = null
                                }
                                .padding(horizontal = 6.dp, vertical = 2.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Checkbox(
                                checked = checked,
                                onCheckedChange = { isChecked ->
                                    selectedWorks = if (isChecked) {
                                        selectedWorks + workType
                                    } else {
                                        selectedWorks - workType
                                    }
                                    errorText = null
                                }
                            )
                            Text(
                                text = workType.title,
                                style = MaterialTheme.typography.bodyMedium
                            )
                        }
                    }
                }

                if (selectedWorks.contains(MaintenanceWorkType.OTHER)) {
                    OutlinedTextField(
                        value = customWork,
                        onValueChange = { customWork = it; errorText = null },
                        label = { Text("Укажите другие работы") },
                        singleLine = false,
                        maxLines = 2,
                        modifier = Modifier.fillMaxWidth()
                    )
                }

                HorizontalDivider()

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = materialsText,
                        onValueChange = { materialsText = it; errorText = null },
                        label = { Text("Материалы (${currency.symbol})") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = laborText,
                        onValueChange = { laborText = it; errorText = null },
                        label = { Text("Работы (${currency.symbol})") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    AppCurrency.entries.forEach { curr ->
                        FilterChip(
                            selected = currency == curr,
                            onClick = { currency = curr },
                            label = { Text("${curr.symbol} ${curr.code}") }
                        )
                    }
                }

                if (totalPreview > 0.0) {
                    Text(
                        text = "Итого: ${Formatters.money(totalPreview, currency)}",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = ServiceTeal
                    )
                }

                OutlinedTextField(
                    value = note,
                    onValueChange = { note = it },
                    label = { Text("Примечание / СТО / артикулы") },
                    singleLine = false,
                    maxLines = 3,
                    modifier = Modifier.fillMaxWidth()
                )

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
                    val odo = Formatters.parseInt(odometerText)
                    val materials = if (materialsText.isBlank()) 0.0 else Formatters.parseDecimal(materialsText)
                    val labor = if (laborText.isBlank()) 0.0 else Formatters.parseDecimal(laborText)

                    when {
                        odo == null || odo < 0 -> errorText = "Укажите корректный пробег"
                        selectedWorks.isEmpty() && customWork.isBlank() -> errorText = "Выберите хотя бы один вид работ"
                        materials == null || materials < 0.0 -> errorText = "Некорректная стоимость материалов"
                        labor == null || labor < 0.0 -> errorText = "Некорректная стоимость работ"
                        else -> onSave(
                            MaintenanceEntryEntity(
                                id = existing?.id ?: 0L,
                                carId = carId,
                                dateMillis = dateMillis,
                                odometerKm = odo,
                                workTypesCsv = MaintenanceWorkType.toCsv(selectedWorks),
                                customWork = customWork.trim(),
                                materialsCost = materials,
                                laborCost = labor,
                                currencyCode = currency.code,
                                note = note.trim()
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

    if (showDatePicker) {
        SimpleDatePickerDialog(
            initialMillis = dateMillis,
            onDateSelected = {
                dateMillis = it
                showDatePicker = false
            },
            onDismiss = { showDatePicker = false }
        )
    }
}
