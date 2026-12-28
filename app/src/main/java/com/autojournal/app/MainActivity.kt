package com.autojournal.app

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountBalanceWallet
import androidx.compose.material.icons.filled.Build
import androidx.compose.material.icons.filled.DirectionsCar
import androidx.compose.material.icons.filled.LocalGasStation
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.autojournal.app.ui.MainViewModel
import com.autojournal.app.ui.components.CarSwitcherTopBar
import com.autojournal.app.ui.screens.CarEditorDialog
import com.autojournal.app.ui.screens.FinanceScreen
import com.autojournal.app.ui.screens.FuelScreen
import com.autojournal.app.ui.screens.GarageSettingsScreen
import com.autojournal.app.ui.screens.MaintenanceScreen
import com.autojournal.app.ui.theme.AutoJournalTheme
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.time.LocalDate
import java.time.format.DateTimeFormatter

private enum class AppTab(
    val title: String,
    val screenTitle: String,
    val icon: ImageVector
) {
    FUEL("Топливо", "Расход топлива", Icons.Default.LocalGasStation),
    MAINTENANCE("ТО", "Техобслуживание", Icons.Default.Build),
    FINANCE("Финансы", "Финансовая сводка", Icons.Default.AccountBalanceWallet),
    GARAGE("Гараж", "Гараж и настройки", Icons.Default.DirectionsCar)
}

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        val app = application as AutoJournalApp
        setContent {
            AutoJournalTheme {
                val vm: MainViewModel = viewModel(
                    factory = MainViewModel.Factory(app.repository)
                )
                AutoJournalRoot(viewModel = vm)
            }
        }
    }
}

@Composable
private fun AutoJournalRoot(viewModel: MainViewModel) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    var currentTab by rememberSaveable { mutableStateOf(AppTab.FUEL) }
    var showQuickAddCar by remember { mutableStateOf(false) }

    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()
    val context = LocalContext.current

    LaunchedEffect(Unit) {
        viewModel.messages.collect { msg ->
            snackbarHostState.showSnackbar(msg)
        }
    }

    val exportJsonLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/json")
    ) { uri ->
        if (uri != null) {
            scope.launch {
                runCatching {
                    val content = viewModel.generateJsonBackup()
                    withContext(Dispatchers.IO) {
                        context.contentResolver.openOutputStream(uri)?.use { out ->
                            out.write(content.toByteArray(Charsets.UTF_8))
                        }
                    }
                }.onSuccess {
                    viewModel.notifyMessage("Резервная копия JSON сохранена")
                }.onFailure {
                    viewModel.notifyMessage("Ошибка при сохранении файла")
                }
            }
        }
    }

    val exportCsvLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("text/csv")
    ) { uri ->
        if (uri != null) {
            scope.launch {
                runCatching {
                    val content = viewModel.generateCsvExport()
                    withContext(Dispatchers.IO) {
                        context.contentResolver.openOutputStream(uri)?.use { out ->
                            out.write(content.toByteArray(Charsets.UTF_8))
                        }
                    }
                }.onSuccess {
                    viewModel.notifyMessage("Таблица CSV сохранена")
                }.onFailure {
                    viewModel.notifyMessage("Ошибка при сохранении CSV")
                }
            }
        }
    }

    val importJsonLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            scope.launch {
                val content = withContext(Dispatchers.IO) {
                    runCatching {
                        context.contentResolver.openInputStream(uri)?.bufferedReader(Charsets.UTF_8)?.use {
                            it.readText()
                        }
                    }.getOrNull()
                }
                if (content != null) {
                    viewModel.importJsonBackup(content)
                } else {
                    viewModel.notifyMessage("Не удалось открыть выбранный файл")
                }
            }
        }
    }

    val dateStamp = remember {
        LocalDate.now().format(DateTimeFormatter.BASIC_ISO_DATE)
    }

    Scaffold(
        topBar = {
            CarSwitcherTopBar(
                title = currentTab.screenTitle,
                cars = state.cars,
                activeCar = state.activeCar,
                onSelectCar = viewModel::selectCar,
                onAddCarClick = { showQuickAddCar = true }
            )
        },
        snackbarHost = { SnackbarHost(snackbarHostState) },
        bottomBar = {
            NavigationBar {
                AppTab.entries.forEach { tab ->
                    NavigationBarItem(
                        selected = currentTab == tab,
                        onClick = { currentTab = tab },
                        icon = { Icon(tab.icon, contentDescription = tab.title) },
                        label = { Text(tab.title) }
                    )
                }
            }
        }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            when (currentTab) {
                AppTab.FUEL -> FuelScreen(
                    activeCar = state.activeCar,
                    overview = state.fuelOverview,
                    defaultCurrency = state.settings.currency,
                    latestOdometerKm = state.latestOdometerKm,
                    onSaveEntry = viewModel::saveFuelEntry,
                    onDeleteEntry = viewModel::deleteFuelEntry
                )

                AppTab.MAINTENANCE -> MaintenanceScreen(
                    activeCar = state.activeCar,
                    entries = state.maintenanceEntries,
                    serviceStatus = state.serviceStatus,
                    defaultCurrency = state.settings.currency,
                    latestOdometerKm = state.latestOdometerKm,
                    onSaveEntry = viewModel::saveMaintenanceEntry,
                    onDeleteEntry = viewModel::deleteMaintenanceEntry,
                    onOpenSettingsClick = { currentTab = AppTab.GARAGE }
                )

                AppTab.FINANCE -> FinanceScreen(
                    carsCount = state.cars.size,
                    activeCarName = state.activeCar?.name,
                    filter = state.financeFilter,
                    summary = state.financeSummary,
                    onSelectPeriod = viewModel::setFinancePeriod,
                    onSelectCustomRange = viewModel::setFinanceCustomRange,
                    onToggleAllCars = viewModel::setFinanceAllCarsScope
                )

                AppTab.GARAGE -> GarageSettingsScreen(
                    carSummaries = state.carSummaries,
                    activeCar = state.activeCar,
                    settings = state.settings,
                    onSelectCar = viewModel::selectCar,
                    onSaveCar = viewModel::saveCar,
                    onDeleteCar = viewModel::deleteCar,
                    onSelectCurrency = viewModel::setCurrency,
                    onSelectMaintenanceInterval = viewModel::setMaintenanceInterval,
                    onExportJsonClick = { exportJsonLauncher.launch("autojournal_backup_$dateStamp.json") },
                    onImportJsonClick = { importJsonLauncher.launch(arrayOf("application/json", "*/*")) },
                    onExportCsvClick = { exportCsvLauncher.launch("autojournal_expenses_$dateStamp.csv") },
                    onShowMessage = viewModel::notifyMessage
                )
            }
        }
    }

    if (showQuickAddCar) {
        CarEditorDialog(
            existing = null,
            defaultIntervalKm = state.settings.defaultMaintenanceIntervalKm,
            onSave = { car ->
                viewModel.saveCar(car)
                showQuickAddCar = false
            },
            onDismiss = { showQuickAddCar = false }
        )
    }
}
