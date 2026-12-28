package com.autojournal.app.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountBalanceWallet
import androidx.compose.material.icons.filled.Build
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.LocalGasStation
import androidx.compose.material.icons.filled.PieChart
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.autojournal.app.domain.CurrencyBreakdown
import com.autojournal.app.domain.FinancePeriod
import com.autojournal.app.domain.FinanceSummary
import com.autojournal.app.domain.TimelineExpenseItem
import com.autojournal.app.ui.FinanceFilterState
import com.autojournal.app.ui.components.EmptyStateCard
import com.autojournal.app.ui.components.ExpensePieChart
import com.autojournal.app.ui.components.ExpenseProportionBar
import com.autojournal.app.ui.components.Formatters
import com.autojournal.app.ui.components.MonthlyExpensesChart
import com.autojournal.app.ui.components.SimpleDatePickerDialog
import com.autojournal.app.ui.theme.FuelAmber
import com.autojournal.app.ui.theme.ServiceTeal

@Composable
fun FinanceScreen(
    carsCount: Int,
    activeCarName: String?,
    filter: FinanceFilterState,
    summary: FinanceSummary?,
    onSelectPeriod: (FinancePeriod) -> Unit,
    onSelectCustomRange: (Long, Long) -> Unit,
    onToggleAllCars: (Boolean) -> Unit
) {
    var pickingStartDate by remember { mutableStateOf(false) }
    var pickingEndDate by remember { mutableStateOf(false) }

    val startMillis = summary?.startDateMillis ?: (System.currentTimeMillis() - 30L * 86_400_000L)
    val endMillis = summary?.endDateMillis ?: System.currentTimeMillis()

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 32.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        if (carsCount > 1) {
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    FilterChip(
                        selected = !filter.allCarsScope,
                        onClick = { onToggleAllCars(false) },
                        label = {
                            Text(
                                text = activeCarName ?: "Текущее авто",
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        },
                        modifier = Modifier.weight(1f)
                    )
                    FilterChip(
                        selected = filter.allCarsScope,
                        onClick = { onToggleAllCars(true) },
                        label = { Text("Все авто ($carsCount)") },
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }

        item {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    FinancePeriod.entries.forEach { period ->
                        FilterChip(
                            selected = filter.period == period,
                            onClick = { onSelectPeriod(period) },
                            label = { Text(period.label) }
                        )
                    }
                }

                if (filter.period == FinancePeriod.CUSTOM) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        DateRangeButton(
                            label = "От",
                            value = Formatters.date(startMillis),
                            onClick = { pickingStartDate = true },
                            modifier = Modifier.weight(1f)
                        )
                        DateRangeButton(
                            label = "До",
                            value = Formatters.date(endMillis),
                            onClick = { pickingEndDate = true },
                            modifier = Modifier.weight(1f)
                        )
                    }
                } else {
                    Text(
                        text = "Период: ${Formatters.date(startMillis)} — ${Formatters.date(endMillis)}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }

        if (summary != null) {
            items(summary.breakdowns, key = { it.currency.code }) { breakdown ->
                FinanceTotalsCard(
                    breakdown = breakdown,
                    fuelCount = summary.fuelCount,
                    maintenanceCount = summary.maintenanceCount,
                    totalLiters = summary.totalLiters
                )
            }

            if (summary.distanceKm != null || summary.averageConsumptionPer100Km != null) {
                item {
                    EfficiencyMetricsCard(summary = summary)
                }
            }

            if (summary.monthlyPoints.size >= 2) {
                item {
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(20.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
                    ) {
                        MonthlyExpensesChart(
                            points = summary.monthlyPoints,
                            currency = summary.primaryCurrency,
                            modifier = Modifier.padding(16.dp)
                        )
                    }
                }
            }

            if (summary.items.isEmpty()) {
                item {
                    EmptyStateCard(
                        icon = Icons.Default.AccountBalanceWallet,
                        title = "За период расходов нет",
                        subtitle = "Выберите другой период или добавьте записи о заправках и ТО."
                    )
                }
            } else {
                item {
                    Text(
                        text = "Операции за период (${summary.items.size})",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(top = 4.dp)
                    )
                }

                items(summary.items, key = { it.id }) { item ->
                    TimelineItemCard(
                        item = item,
                        showCarName = filter.allCarsScope && carsCount > 1
                    )
                }
            }
        }
    }

    if (pickingStartDate) {
        SimpleDatePickerDialog(
            initialMillis = startMillis,
            onDateSelected = { picked ->
                onSelectCustomRange(picked, endMillis)
                pickingStartDate = false
            },
            onDismiss = { pickingStartDate = false }
        )
    }

    if (pickingEndDate) {
        SimpleDatePickerDialog(
            initialMillis = endMillis,
            onDateSelected = { picked ->
                onSelectCustomRange(startMillis, picked)
                pickingEndDate = false
            },
            onDismiss = { pickingEndDate = false }
        )
    }
}

@Composable
private fun DateRangeButton(
    label: String,
    value: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier.clickable(onClick = onClick),
        shape = RoundedCornerShape(12.dp),
        color = MaterialTheme.colorScheme.surface,
        tonalElevation = 1.dp
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = Icons.Default.CalendarMonth,
                contentDescription = null,
                modifier = Modifier.size(16.dp),
                tint = MaterialTheme.colorScheme.primary
            )
            Spacer(Modifier.width(8.dp))
            Column {
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Text(
                    text = value,
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.SemiBold
                )
            }
        }
    }
}

@Composable
private fun FinanceTotalsCard(
    breakdown: CurrencyBreakdown,
    fuelCount: Int,
    maintenanceCount: Int,
    totalLiters: Double
) {
    var showPieChart by remember { mutableStateOf(false) }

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
                verticalAlignment = Alignment.Top
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Всего расходов (${breakdown.currency.code})",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(
                        text = Formatters.money(breakdown.grandTotal, breakdown.currency),
                        style = MaterialTheme.typography.headlineMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary
                    )
                }

                FilterChip(
                    selected = showPieChart,
                    onClick = { showPieChart = !showPieChart },
                    leadingIcon = {
                        Icon(
                            imageVector = Icons.Default.PieChart,
                            contentDescription = "Круговая диаграмма",
                            modifier = Modifier.size(16.dp)
                        )
                    },
                    label = {
                        Text(
                            text = if (showPieChart) "Полоса" else "Диаграмма",
                            style = MaterialTheme.typography.labelMedium
                        )
                    }
                )
            }

            Spacer(Modifier.height(12.dp))

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(14.dp))
                    .clickable { showPieChart = !showPieChart }
                    .padding(vertical = 4.dp)
            ) {
                if (showPieChart) {
                    ExpensePieChart(
                        fuelAmount = breakdown.fuelTotal,
                        maintenanceAmount = breakdown.maintenanceTotal,
                        currency = breakdown.currency
                    )
                } else {
                    ExpenseProportionBar(
                        fuelAmount = breakdown.fuelTotal,
                        maintenanceAmount = breakdown.maintenanceTotal
                    )
                }
                Spacer(Modifier.height(4.dp))
                Text(
                    text = if (showPieChart) {
                        "Нажмите, чтобы переключить на полосу"
                    } else {
                        "Нажмите для просмотра круговой диаграммы"
                    },
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.8f)
                )
            }

            Spacer(Modifier.height(12.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(14.dp))
                        .background(MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.55f))
                        .padding(12.dp)
                ) {
                    Text(
                        text = "Топливо",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onTertiaryContainer
                    )
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = Formatters.money(breakdown.fuelTotal, breakdown.currency, compact = true),
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = FuelAmber
                    )
                    Text(
                        text = "$fuelCount запр. · ${Formatters.liters(totalLiters)}",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                Column(
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(14.dp))
                        .background(MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.55f))
                        .padding(12.dp)
                ) {
                    Text(
                        text = "Техобслуживание",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSecondaryContainer
                    )
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = Formatters.money(breakdown.maintenanceTotal, breakdown.currency, compact = true),
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = ServiceTeal
                    )
                    Text(
                        text = "$maintenanceCount визитов",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            if (breakdown.maintenanceTotal > 0.0) {
                Spacer(Modifier.height(8.dp))
                Text(
                    text = "ТО подробно — материалы: ${Formatters.money(breakdown.maintenanceMaterialsTotal, breakdown.currency)}, работы: ${Formatters.money(breakdown.maintenanceLaborTotal, breakdown.currency)}",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

@Composable
private fun EfficiencyMetricsCard(summary: FinanceSummary) {
    val singleBreakdown = summary.breakdowns.singleOrNull()
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Пробег за период",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(
                        text = summary.distanceKm?.let { Formatters.km(it) } ?: "—",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold
                    )
                }
                Column(modifier = Modifier.weight(1f), horizontalAlignment = Alignment.End) {
                    Text(
                        text = "Средний расход",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(
                        text = summary.averageConsumptionPer100Km?.let { Formatters.consumption(it) } ?: "—",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold
                    )
                }
            }

            HorizontalDivider()

            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = "Стоимость 1 км пробега",
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    CostPerKmTile(
                        label = "Топливо",
                        value = singleBreakdown?.fuelCostPerKm?.let {
                            Formatters.money(it, singleBreakdown.currency)
                        } ?: "—",
                        accent = FuelAmber,
                        modifier = Modifier.weight(1f)
                    )
                    CostPerKmTile(
                        label = "Обслуживание",
                        value = singleBreakdown?.maintenanceCostPerKm?.let {
                            Formatters.money(it, singleBreakdown.currency)
                        } ?: "—",
                        accent = ServiceTeal,
                        modifier = Modifier.weight(1f)
                    )
                    CostPerKmTile(
                        label = "Общий",
                        value = singleBreakdown?.costPerKm?.let {
                            Formatters.money(it, singleBreakdown.currency)
                        } ?: "—",
                        accent = MaterialTheme.colorScheme.primary,
                        highlighted = true,
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }
    }
}

@Composable
private fun CostPerKmTile(
    label: String,
    value: String,
    accent: Color,
    highlighted: Boolean = false,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(12.dp))
            .background(
                if (highlighted) {
                    MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.6f)
                } else {
                    MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)
                }
            )
            .padding(horizontal = 10.dp, vertical = 8.dp)
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        Spacer(Modifier.height(2.dp))
        Text(
            text = value,
            style = MaterialTheme.typography.bodyMedium,
            fontWeight = FontWeight.Bold,
            color = accent,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
private fun TimelineItemCard(
    item: TimelineExpenseItem,
    showCarName: Boolean
) {
    val isFuel = item is TimelineExpenseItem.Fuel
    val accent = if (isFuel) FuelAmber else ServiceTeal
    val icon = if (isFuel) Icons.Default.LocalGasStation else Icons.Default.Build
    val title = when (item) {
        is TimelineExpenseItem.Fuel -> "Заправка · ${Formatters.liters(item.entry.liters)}"
        is TimelineExpenseItem.Maintenance -> item.worksSummary
    }
    val subtitleParts = buildList {
        add(Formatters.date(item.dateMillis))
        add(Formatters.km(item.odometerKm))
        if (showCarName) add(item.carName)
        if (item is TimelineExpenseItem.Fuel && item.consumptionPer100Km != null) {
            add(Formatters.consumption(item.consumptionPer100Km))
        }
    }

    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(14.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.5.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(38.dp)
                    .clip(CircleShape)
                    .background(accent.copy(alpha = 0.14f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = accent,
                    modifier = Modifier.size(20.dp)
                )
            }
            Spacer(Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = subtitleParts.joinToString(" · "),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Spacer(Modifier.width(8.dp))
            Text(
                text = Formatters.money(item.amount, item.currency),
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold,
                color = accent
            )
        }
    }
}
