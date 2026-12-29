package com.autojournal.app.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ArrowDropDown
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.DirectionsCar
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.autojournal.app.data.CarEntity
import com.autojournal.app.domain.AppCurrency
import com.autojournal.app.domain.MonthlyExpensePoint
import com.autojournal.app.ui.theme.FuelAmber
import com.autojournal.app.ui.theme.ServiceTeal
import java.text.DecimalFormat
import java.text.DecimalFormatSymbols
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

object Formatters {
    private val ruSymbols = DecimalFormatSymbols(Locale("ru")).apply {
        groupingSeparator = ' '
        decimalSeparator = ','
    }
    private val moneyFormat = DecimalFormat("#,##0.00", ruSymbols)
    private val wholeMoneyFormat = DecimalFormat("#,##0", ruSymbols)
    private val intFormat = DecimalFormat("#,##0", ruSymbols)
    private val oneDecimal = DecimalFormat("0.0", ruSymbols)
    private val twoDecimal = DecimalFormat("0.00", ruSymbols)
    private val dateFormatter = DateTimeFormatter.ofPattern("dd.MM.yyyy", Locale("ru"))

    fun money(amount: Double, currency: AppCurrency, compact: Boolean = false): String {
        val formatted = if (compact && amount >= 1000.0) {
            wholeMoneyFormat.format(amount)
        } else {
            moneyFormat.format(amount)
        }
        return "$formatted ${currency.symbol}"
    }

    fun km(value: Int): String = "${intFormat.format(value)} км"

    fun liters(value: Double): String = "${twoDecimal.format(value)} л"

    fun consumption(value: Double): String = "${oneDecimal.format(value)} л/100 км"

    fun date(millis: Long): String {
        return Instant.ofEpochMilli(millis)
            .atZone(ZoneId.systemDefault())
            .toLocalDate()
            .format(dateFormatter)
    }

    fun parseDecimal(input: String): Double? {
        val cleaned = input.trim().replace(',', '.').replace(" ", "")
        return cleaned.toDoubleOrNull()
    }

    fun parseInt(input: String): Int? {
        val cleaned = input.trim().replace(" ", "")
        return cleaned.toIntOrNull()
    }

    fun daysUntil(targetMillis: Long): Long {
        val today = LocalDate.now()
        val target = Instant.ofEpochMilli(targetMillis)
            .atZone(ZoneId.systemDefault())
            .toLocalDate()
        return java.time.temporal.ChronoUnit.DAYS.between(today, target)
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CarSwitcherTopBar(
    title: String,
    cars: List<CarEntity>,
    activeCar: CarEntity?,
    onSelectCar: (Long) -> Unit,
    onAddCarClick: () -> Unit
) {
    var expanded by remember { mutableStateOf(false) }

    TopAppBar(
        title = {
            Column {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                if (activeCar != null) {
                    Box {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier
                                .clip(RoundedCornerShape(8.dp))
                                .clickable { expanded = true }
                                .padding(vertical = 2.dp, horizontal = 2.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.DirectionsCar,
                                contentDescription = null,
                                modifier = Modifier.size(14.dp),
                                tint = MaterialTheme.colorScheme.primary
                            )
                            Spacer(Modifier.width(4.dp))
                            Text(
                                text = activeCar.name,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.primary,
                                fontWeight = FontWeight.SemiBold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Icon(
                                imageVector = Icons.Default.ArrowDropDown,
                                contentDescription = "Выбрать авто",
                                modifier = Modifier.size(18.dp),
                                tint = MaterialTheme.colorScheme.primary
                            )
                        }

                        DropdownMenu(
                            expanded = expanded,
                            onDismissRequest = { expanded = false }
                        ) {
                            cars.forEach { car ->
                                DropdownMenuItem(
                                    text = {
                                        Column {
                                            Text(
                                                text = car.name,
                                                fontWeight = if (car.id == activeCar.id) FontWeight.Bold else FontWeight.Normal
                                            )
                                            if (car.makeModel.isNotBlank()) {
                                                Text(
                                                    text = car.makeModel,
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                                )
                                            }
                                        }
                                    },
                                    trailingIcon = {
                                        if (car.id == activeCar.id) {
                                            Icon(
                                                imageVector = Icons.Default.Check,
                                                contentDescription = null,
                                                tint = MaterialTheme.colorScheme.primary
                                            )
                                        }
                                    },
                                    onClick = {
                                        expanded = false
                                        onSelectCar(car.id)
                                    }
                                )
                            }
                            HorizontalDivider()
                            DropdownMenuItem(
                                text = {
                                    Text(
                                        text = "Добавить автомобиль",
                                        color = MaterialTheme.colorScheme.primary,
                                        fontWeight = FontWeight.Medium
                                    )
                                },
                                leadingIcon = {
                                    Icon(
                                        imageVector = Icons.Default.Add,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.primary
                                    )
                                },
                                onClick = {
                                    expanded = false
                                    onAddCarClick()
                                }
                            )
                        }
                    }
                }
            }
        },
        colors = TopAppBarDefaults.topAppBarColors(
            containerColor = MaterialTheme.colorScheme.surface
        )
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SimpleDatePickerDialog(
    initialMillis: Long,
    onDateSelected: (Long) -> Unit,
    onDismiss: () -> Unit
) {
    val state = rememberDatePickerState(initialSelectedDateMillis = initialMillis)
    DatePickerDialog(
        onDismissRequest = onDismiss,
        confirmButton = {
            TextButton(
                onClick = {
                    val selected = state.selectedDateMillis ?: initialMillis
                    onDateSelected(selected)
                }
            ) {
                Text("Выбрать")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Отмена")
            }
        }
    ) {
        DatePicker(state = state)
    }
}

@Composable
fun ConfirmDeleteDialog(
    title: String,
    message: String,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title, fontWeight = FontWeight.Bold) },
        text = { Text(message) },
        confirmButton = {
            TextButton(onClick = onConfirm) {
                Text("Удалить", color = MaterialTheme.colorScheme.error)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Отмена")
            }
        }
    )
}

@Composable
fun EmptyStateCard(
    icon: ImageVector,
    title: String,
    subtitle: String,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        color = MaterialTheme.colorScheme.surface,
        tonalElevation = 1.dp
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(28.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Box(
                modifier = Modifier
                    .size(56.dp)
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.primaryContainer),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(28.dp)
                )
            }
            Spacer(Modifier.height(14.dp))
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold
            )
            Spacer(Modifier.height(6.dp))
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
fun ConsumptionSparkline(
    values: List<Double>,
    modifier: Modifier = Modifier
) {
    if (values.size < 2) return
    val lineColor = FuelAmber
    val gridColor = MaterialTheme.colorScheme.outline.copy(alpha = 0.35f)
    val minVal = values.min()
    val maxVal = values.max()
    val range = (maxVal - minVal).takeIf { it > 0.2 } ?: 1.0

    Column(modifier = modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = "Динамика расхода (последние ${values.size})",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Text(
                text = "мин ${Formatters.consumption(minVal)} · макс ${Formatters.consumption(maxVal)}",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        Spacer(Modifier.height(8.dp))
        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(68.dp)
        ) {
            val padX = 10.dp.toPx()
            val padY = 8.dp.toPx()
            val usableW = (size.width - padX * 2).coerceAtLeast(1f)
            val usableH = (size.height - padY * 2).coerceAtLeast(1f)

            drawLine(
                color = gridColor,
                start = Offset(padX, padY + usableH / 2f),
                end = Offset(size.width - padX, padY + usableH / 2f),
                strokeWidth = 1.dp.toPx()
            )

            val stepX = usableW / (values.size - 1).coerceAtLeast(1)
            val path = Path()
            val points = values.mapIndexed { idx, v ->
                val norm = ((v - minVal) / range).toFloat().coerceIn(0f, 1f)
                val x = padX + idx * stepX
                val y = padY + usableH * (1f - norm)
                Offset(x, y)
            }
            points.forEachIndexed { idx, pt ->
                if (idx == 0) path.moveTo(pt.x, pt.y) else path.lineTo(pt.x, pt.y)
            }
            drawPath(
                path = path,
                color = lineColor,
                style = Stroke(width = 2.5.dp.toPx(), cap = StrokeCap.Round)
            )
            points.forEach { pt ->
                drawCircle(color = lineColor, radius = 3.5.dp.toPx(), center = pt)
            }
        }
    }
}

@Composable
fun ExpenseProportionBar(
    fuelAmount: Double,
    maintenanceAmount: Double,
    modifier: Modifier = Modifier
) {
    val total = fuelAmount + maintenanceAmount
    val fuelRatio = if (total > 0) (fuelAmount / total).toFloat().coerceIn(0f, 1f) else 0f
    val maintRatio = if (total > 0) (maintenanceAmount / total).toFloat().coerceIn(0f, 1f) else 0f
    val fuelPct = if (total > 0) kotlin.math.round(fuelRatio * 100f).toInt() else 0
    val maintPct = if (total > 0) 100 - fuelPct else 0
    val emptyBg = MaterialTheme.colorScheme.surfaceVariant

    Column(modifier = modifier.fillMaxWidth()) {
        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(14.dp)
                .clip(RoundedCornerShape(7.dp))
        ) {
            drawRect(color = emptyBg, size = size)
            if (total > 0) {
                val fuelWidth = size.width * fuelRatio
                if (fuelWidth > 0f) {
                    drawRect(color = FuelAmber, size = Size(fuelWidth, size.height))
                }
                val maintWidth = size.width * maintRatio
                if (maintWidth > 0f) {
                    drawRect(
                        color = ServiceTeal,
                        topLeft = Offset(fuelWidth, 0f),
                        size = Size(maintWidth, size.height)
                    )
                }
            }
        }
        Spacer(Modifier.height(8.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            LegendDot(
                color = FuelAmber,
                text = "Топливо $fuelPct%"
            )
            LegendDot(
                color = ServiceTeal,
                text = "ТО $maintPct%"
            )
        }
    }
}

@Composable
fun ExpensePieChart(
    fuelAmount: Double,
    maintenanceAmount: Double,
    currency: AppCurrency,
    modifier: Modifier = Modifier
) {
    val total = fuelAmount + maintenanceAmount
    val fuelRatio = if (total > 0) (fuelAmount / total).toFloat().coerceIn(0f, 1f) else 0f
    val fuelPct = if (total > 0) kotlin.math.round(fuelRatio * 100f).toInt() else 0
    val maintPct = if (total > 0) 100 - fuelPct else 0
    val emptyRingColor = MaterialTheme.colorScheme.surfaceVariant

    Row(
        modifier = modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Box(
            modifier = Modifier.size(138.dp),
            contentAlignment = Alignment.Center
        ) {
            Canvas(modifier = Modifier.size(138.dp)) {
                val strokeWidth = 24.dp.toPx()
                val arcSize = Size(size.width - strokeWidth, size.height - strokeWidth)
                val topLeft = Offset(strokeWidth / 2f, strokeWidth / 2f)

                if (total <= 0.0) {
                    drawArc(
                        color = emptyRingColor,
                        startAngle = 0f,
                        sweepAngle = 360f,
                        useCenter = false,
                        topLeft = topLeft,
                        size = arcSize,
                        style = Stroke(width = strokeWidth)
                    )
                } else {
                    val hasBoth = fuelAmount > 0.0 && maintenanceAmount > 0.0
                    val gapDeg = if (hasBoth) 3f else 0f
                    val fuelSweep = (360f * fuelRatio - gapDeg).coerceAtLeast(if (fuelAmount > 0.0) 2f else 0f)
                    val maintSweep = (360f * (1f - fuelRatio) - gapDeg).coerceAtLeast(if (maintenanceAmount > 0.0) 2f else 0f)

                    if (fuelAmount > 0.0) {
                        drawArc(
                            color = FuelAmber,
                            startAngle = -90f + gapDeg / 2f,
                            sweepAngle = fuelSweep,
                            useCenter = false,
                            topLeft = topLeft,
                            size = arcSize,
                            style = Stroke(width = strokeWidth, cap = StrokeCap.Butt)
                        )
                    }
                    if (maintenanceAmount > 0.0) {
                        drawArc(
                            color = ServiceTeal,
                            startAngle = -90f + 360f * fuelRatio + gapDeg / 2f,
                            sweepAngle = maintSweep,
                            useCenter = false,
                            topLeft = topLeft,
                            size = arcSize,
                            style = Stroke(width = strokeWidth, cap = StrokeCap.Butt)
                        )
                    }
                }
            }

            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(
                    text = "Всего",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Text(
                    text = Formatters.money(total, currency, compact = true),
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }

        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            PieLegendRow(
                color = FuelAmber,
                title = "Топливо",
                percent = fuelPct,
                amount = Formatters.money(fuelAmount, currency, compact = true)
            )
            PieLegendRow(
                color = ServiceTeal,
                title = "Обслуживание",
                percent = maintPct,
                amount = Formatters.money(maintenanceAmount, currency, compact = true)
            )
        }
    }
}

@Composable
private fun PieLegendRow(
    color: Color,
    title: String,
    percent: Int,
    amount: String
) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Box(
            modifier = Modifier
                .size(12.dp)
                .clip(CircleShape)
                .background(color)
        )
        Spacer(Modifier.width(8.dp))
        Column {
            Text(
                text = "$title · $percent%",
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.SemiBold
            )
            Text(
                text = amount,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
private fun LegendDot(color: Color, text: String) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Box(
            modifier = Modifier
                .size(10.dp)
                .clip(CircleShape)
                .background(color)
        )
        Spacer(Modifier.width(6.dp))
        Text(
            text = text,
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

@Composable
fun MonthlyExpensesChart(
    points: List<MonthlyExpensePoint>,
    currency: AppCurrency,
    modifier: Modifier = Modifier
) {
    if (points.isEmpty()) return
    val maxTotal = points.maxOf { it.total }.takeIf { it > 0.0 } ?: 1.0

    Column(modifier = modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "По месяцам (${currency.symbol})",
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.SemiBold
            )
            Text(
                text = "макс ${Formatters.money(maxTotal, currency, compact = true)}",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        Spacer(Modifier.height(12.dp))
        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(110.dp)
        ) {
            val slotWidth = size.width / points.size
            val barWidth = (slotWidth * 0.48f).coerceAtMost(36.dp.toPx())
            val radius = CornerRadius(6.dp.toPx(), 6.dp.toPx())

            points.forEachIndexed { index, pt ->
                val x = index * slotWidth + (slotWidth - barWidth) / 2f
                val fuelH = ((pt.fuelAmount / maxTotal) * size.height).toFloat()
                val maintH = ((pt.maintenanceAmount / maxTotal) * size.height).toFloat()

                if (fuelH > 0f) {
                    drawRoundRect(
                        color = FuelAmber,
                        topLeft = Offset(x, size.height - fuelH),
                        size = Size(barWidth, fuelH),
                        cornerRadius = radius
                    )
                }
                if (maintH > 0f) {
                    drawRoundRect(
                        color = ServiceTeal,
                        topLeft = Offset(x, size.height - fuelH - maintH),
                        size = Size(barWidth, maintH),
                        cornerRadius = radius
                    )
                }
            }
        }
        Spacer(Modifier.height(6.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceAround
        ) {
            points.forEach { pt ->
                Text(
                    text = pt.label,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}
