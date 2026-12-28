package com.autojournal.app.ui.screens

import androidx.compose.foundation.background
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
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.LocalGasStation
import androidx.compose.material.icons.filled.Speed
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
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
import com.autojournal.app.data.FuelEntryEntity
import com.autojournal.app.domain.AppCurrency
import com.autojournal.app.domain.ComputedFuelEntry
import com.autojournal.app.domain.FuelOverview
import com.autojournal.app.ui.components.ConfirmDeleteDialog
import com.autojournal.app.ui.components.ConsumptionSparkline
import com.autojournal.app.ui.components.EmptyStateCard
import com.autojournal.app.ui.components.Formatters
import com.autojournal.app.ui.components.SimpleDatePickerDialog
import com.autojournal.app.ui.theme.FuelAmber

@Composable
fun FuelScreen(
    activeCar: CarEntity?,
    overview: FuelOverview,
    defaultCurrency: AppCurrency,
    latestOdometerKm: Int?,
    onSaveEntry: (FuelEntryEntity) -> Unit,
    onDeleteEntry: (FuelEntryEntity) -> Unit
) {
    var editingEntry by remember { mutableStateOf<FuelEntryEntity?>(null) }
    var showAddDialog by remember { mutableStateOf(false) }
    var deletingEntry by remember { mutableStateOf<FuelEntryEntity?>(null) }

    Scaffold(
        floatingActionButton = {
            if (activeCar != null) {
                FloatingActionButton(
                    onClick = {
                        editingEntry = null
                        showAddDialog = true
                    },
                    containerColor = MaterialTheme.colorScheme.primary,
                    contentColor = MaterialTheme.colorScheme.onPrimary
                ) {
                    Icon(Icons.Default.Add, contentDescription = "Добавить заправку")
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
                FuelSummaryCard(
                    overview = overview,
                    defaultCurrency = defaultCurrency
                )
            }

            if (overview.entries.isEmpty()) {
                item {
                    EmptyStateCard(
                        icon = Icons.Default.LocalGasStation,
                        title = "Заправок пока нет",
                        subtitle = "Нажмите «+», чтобы записать первую заправку. Начиная со второй записи приложение автоматически рассчитает расход в л/100 км."
                    )
                }
            } else {
                item {
                    Text(
                        text = "История заправок (${overview.entries.size})",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(top = 4.dp)
                    )
                }

                items(overview.entries, key = { it.entry.id }) { item ->
                    FuelEntryCard(
                        item = item,
                        onClick = {
                            editingEntry = item.entry
                            showAddDialog = true
                        },
                        onDeleteClick = { deletingEntry = item.entry }
                    )
                }
            }
        }
    }

    if (showAddDialog && activeCar != null) {
        FuelEntryDialog(
            carId = activeCar.id,
            existing = editingEntry,
            defaultCurrency = defaultCurrency,
            previousOdometerKm = if (editingEntry == null) latestOdometerKm else null,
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
            title = "Удалить заправку?",
            message = "Запись от ${Formatters.date(entry.dateMillis)} (${Formatters.liters(entry.liters)}) будет удалена без возможности восстановления.",
            onConfirm = {
                onDeleteEntry(entry)
                deletingEntry = null
            },
            onDismiss = { deletingEntry = null }
        )
    }
}

@Composable
private fun FuelSummaryCard(
    overview: FuelOverview,
    defaultCurrency: AppCurrency
) {
    val sparklineValues = remember(overview.entries) {
        overview.entries
            .mapNotNull { it.consumptionPer100Km }
            .take(10)
            .reversed()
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
                        text = "Средний расход",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(
                        text = overview.averageConsumptionPer100Km?.let { Formatters.consumption(it) } ?: "—",
                        style = MaterialTheme.typography.headlineSmall,
                        fontWeight = FontWeight.Bold,
                        color = FuelAmber
                    )
                }
                Column(horizontalAlignment = Alignment.End) {
                    Text(
                        text = "Последний расход",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(
                        text = overview.lastConsumptionPer100Km?.let { Formatters.consumption(it) } ?: "—",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }

            Spacer(Modifier.height(12.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                MetricChip(
                    label = "Всего залито",
                    value = Formatters.liters(overview.totalLiters),
                    modifier = Modifier.weight(1f)
                )
                MetricChip(
                    label = "Потрачено",
                    value = if (overview.totalsByCurrency.isEmpty()) {
                        Formatters.money(0.0, defaultCurrency)
                    } else {
                        overview.totalsByCurrency.entries.joinToString(" · ") { (curr, sum) ->
                            Formatters.money(sum, curr, compact = true)
                        }
                    },
                    modifier = Modifier.weight(1f)
                )
            }

            if (sparklineValues.size >= 2) {
                Spacer(Modifier.height(14.dp))
                ConsumptionSparkline(values = sparklineValues)
            }
        }
    }
}

@Composable
private fun MetricChip(
    label: String,
    value: String,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(12.dp))
            .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f))
            .padding(horizontal = 12.dp, vertical = 10.dp)
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Spacer(Modifier.height(2.dp))
        Text(
            text = value,
            style = MaterialTheme.typography.bodyMedium,
            fontWeight = FontWeight.SemiBold
        )
    }
}

@Composable
private fun FuelEntryCard(
    item: ComputedFuelEntry,
    onClick: () -> Unit,
    onDeleteClick: () -> Unit
) {
    val currency = AppCurrency.fromCode(item.entry.currencyCode)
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
                        text = Formatters.date(item.entry.dateMillis),
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold
                    )
                    Spacer(Modifier.width(8.dp))
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = if (item.consumptionPer100Km != null) {
                            MaterialTheme.colorScheme.tertiaryContainer
                        } else {
                            MaterialTheme.colorScheme.surfaceVariant
                        }
                    ) {
                        Text(
                            text = item.consumptionPer100Km?.let { Formatters.consumption(it) } ?: "Базовый пробег",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.SemiBold,
                            color = if (item.consumptionPer100Km != null) {
                                MaterialTheme.colorScheme.onTertiaryContainer
                            } else {
                                MaterialTheme.colorScheme.onSurfaceVariant
                            },
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                        )
                    }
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

            Spacer(Modifier.height(8.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Bottom
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                    Text(
                        text = "${Formatters.liters(item.entry.liters)} × ${Formatters.money(item.entry.pricePerLiter, currency)}/л",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Default.Speed,
                            contentDescription = null,
                            modifier = Modifier.size(14.dp),
                            tint = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Spacer(Modifier.width(4.dp))
                        val diffText = item.distanceSincePreviousKm?.let { " (+${Formatters.km(it)})" } ?: ""
                        Text(
                            text = "${Formatters.km(item.entry.odometerKm)}$diffText",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                Column(horizontalAlignment = Alignment.End) {
                    Text(
                        text = Formatters.money(item.totalCost, currency),
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary
                    )
                    item.costPerKm?.let { cpk ->
                        Text(
                            text = "${Formatters.money(cpk, currency)}/км",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            if (item.entry.note.isNotBlank()) {
                Spacer(Modifier.height(6.dp))
                Text(
                    text = item.entry.note,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

@Composable
private fun FuelEntryDialog(
    carId: Long,
    existing: FuelEntryEntity?,
    defaultCurrency: AppCurrency,
    previousOdometerKm: Int?,
    onSave: (FuelEntryEntity) -> Unit,
    onDismiss: () -> Unit
) {
    var dateMillis by remember { mutableLongStateOf(existing?.dateMillis ?: System.currentTimeMillis()) }
    var litersText by remember { mutableStateOf(existing?.liters?.toString() ?: "") }
    var odometerText by remember { mutableStateOf(existing?.odometerKm?.toString() ?: "") }
    var priceText by remember { mutableStateOf(existing?.pricePerLiter?.toString() ?: "") }
    var currency by remember {
        mutableStateOf(
            existing?.let { AppCurrency.fromCode(it.currencyCode) } ?: defaultCurrency
        )
    }
    var note by remember { mutableStateOf(existing?.note ?: "") }
    var showDatePicker by remember { mutableStateOf(false) }
    var errorText by remember { mutableStateOf<String?>(null) }

    val parsedLiters = Formatters.parseDecimal(litersText)
    val parsedPrice = Formatters.parseDecimal(priceText)
    val parsedOdo = Formatters.parseInt(odometerText)
    val previewTotal = if (parsedLiters != null && parsedPrice != null && parsedLiters > 0 && parsedPrice > 0) {
        parsedLiters * parsedPrice
    } else null
    val previewDiff = if (previousOdometerKm != null && parsedOdo != null) {
        parsedOdo - previousOdometerKm
    } else null
    val previewConsumption = if (parsedLiters != null && parsedLiters > 0 && previewDiff != null && previewDiff > 0) {
        (parsedLiters / previewDiff.toDouble()) * 100.0
    } else null

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                text = if (existing == null) "Новая заправка" else "Редактировать заправку",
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
                    label = { Text("Пробег (км)") },
                    supportingText = previousOdometerKm?.let { prev ->
                        { Text("Последний пробег: ${Formatters.km(prev)}") }
                    },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = litersText,
                        onValueChange = { litersText = it; errorText = null },
                        label = { Text("Объём (л)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = priceText,
                        onValueChange = { priceText = it; errorText = null },
                        label = { Text("Цена/л (${currency.symbol})") },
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

                OutlinedTextField(
                    value = note,
                    onValueChange = { note = it },
                    label = { Text("Заметка / АЗС (необязательно)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                if (previewTotal != null || previewConsumption != null) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .background(MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.6f))
                            .padding(12.dp)
                    ) {
                        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            previewTotal?.let {
                                Text(
                                    text = "Стоимость заправки: ${Formatters.money(it, currency)}",
                                    style = MaterialTheme.typography.bodyMedium,
                                    fontWeight = FontWeight.SemiBold,
                                    color = MaterialTheme.colorScheme.onPrimaryContainer
                                )
                            }
                            previewConsumption?.let {
                                Text(
                                    text = "Расчётный расход: ${Formatters.consumption(it)} (за ${Formatters.km(previewDiff ?: 0)})",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onPrimaryContainer
                                )
                            }
                        }
                    }
                }

                if (previewDiff != null && previewDiff <= 0) {
                    Text(
                        text = "Внимание: пробег меньше или равен предыдущему (${Formatters.km(previousOdometerKm!!)}). Расход для этой записи не будет вычислен.",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.error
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
                    val odo = Formatters.parseInt(odometerText)
                    val liters = Formatters.parseDecimal(litersText)
                    val price = Formatters.parseDecimal(priceText)
                    when {
                        odo == null || odo < 0 -> errorText = "Укажите корректный пробег"
                        liters == null || liters <= 0.0 -> errorText = "Укажите объём топлива больше 0"
                        price == null || price <= 0.0 -> errorText = "Укажите цену за литр больше 0"
                        else -> onSave(
                            FuelEntryEntity(
                                id = existing?.id ?: 0L,
                                carId = carId,
                                dateMillis = dateMillis,
                                liters = liters,
                                odometerKm = odo,
                                pricePerLiter = price,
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
