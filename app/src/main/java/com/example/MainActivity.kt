package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.Eco
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.MenuBook
import androidx.compose.material.icons.outlined.CameraAlt
import androidx.compose.material.icons.outlined.Eco
import androidx.compose.material.icons.outlined.History
import androidx.compose.material.icons.outlined.MenuBook
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.example.data.model.AppLanguage
import com.example.ui.components.t
import com.example.ui.screens.DiagnosisDetailScreen
import com.example.ui.screens.HistoryScreen
import com.example.ui.screens.HomeScreen
import com.example.ui.screens.LibraryScreen
import com.example.ui.screens.OfflineLabScreen
import com.example.ui.screens.ScannerScreen
import com.example.ui.theme.AgriDiagnoseTheme
import com.example.ui.viewmodel.AgriViewModel

object AgriRoutes {
    const val ROUTE_HOME = "home"
    const val ROUTE_SCAN = "scan"
    const val ROUTE_LIBRARY = "library"
    const val ROUTE_HISTORY = "history"
    const val ROUTE_OFFLINE_LAB = "offline_lab"
    const val ROUTE_DIAGNOSIS_DETAIL = "diagnosis_detail/{scanId}"

    fun diagnosisDetail(scanId: Long) = "diagnosis_detail/$scanId"
}

private data class TopLevelDestination(
    val route: String,
    val labelEn: String,
    val labelHi: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
    val testTag: String
)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            AgriDiagnoseTheme {
                AgriDiagnoseApp()
            }
        }
    }
}

@Composable
fun AgriDiagnoseApp(
    viewModel: AgriViewModel = viewModel()
) {
    val navController = rememberNavController()
    val navBackStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = navBackStackEntry?.destination?.route

    val scans by viewModel.allScans.collectAsStateWithLifecycle()
    val prefs by viewModel.preferences.collectAsStateWithLifecycle()
    val modelStatus by viewModel.modelStatus.collectAsStateWithLifecycle()
    val livePrediction by viewModel.livePrediction.collectAsStateWithLifecycle()
    val isAnalyzing by viewModel.isAnalyzing.collectAsStateWithLifecycle()
    val isBenchmarking by viewModel.isBenchmarking.collectAsStateWithLifecycle()
    val benchmarkResult by viewModel.benchmarkResult.collectAsStateWithLifecycle()
    val isAirplaneMode by viewModel.isAirplaneModeOn.collectAsStateWithLifecycle()
    val statusMessage by viewModel.statusMessage.collectAsStateWithLifecycle()

    val snackbarHostState = remember { SnackbarHostState() }

    LaunchedEffect(statusMessage) {
        statusMessage?.let { msg ->
            snackbarHostState.showSnackbar(msg)
            viewModel.clearStatusMessage()
        }
    }

    val topDestinations = remember {
        listOf(
            TopLevelDestination(
                route = AgriRoutes.ROUTE_HOME,
                labelEn = "Field",
                labelHi = "खेत",
                selectedIcon = Icons.Filled.Eco,
                unselectedIcon = Icons.Outlined.Eco,
                testTag = "nav_home"
            ),
            TopLevelDestination(
                route = AgriRoutes.ROUTE_SCAN,
                labelEn = "Scan",
                labelHi = "स्कैन",
                selectedIcon = Icons.Filled.CameraAlt,
                unselectedIcon = Icons.Outlined.CameraAlt,
                testTag = "nav_scan"
            ),
            TopLevelDestination(
                route = AgriRoutes.ROUTE_LIBRARY,
                labelEn = "Library",
                labelHi = "ज्ञानकोश",
                selectedIcon = Icons.Filled.MenuBook,
                unselectedIcon = Icons.Outlined.MenuBook,
                testTag = "nav_library"
            ),
            TopLevelDestination(
                route = AgriRoutes.ROUTE_HISTORY,
                labelEn = "History",
                labelHi = "इतिहास",
                selectedIcon = Icons.Filled.History,
                unselectedIcon = Icons.Outlined.History,
                testTag = "nav_history"
            )
        )
    }

    val isTopLevelRoute = currentRoute in topDestinations.map { it.route }

    fun navigateTopLevel(route: String) {
        navController.navigate(route) {
            popUpTo(navController.graph.findStartDestination().id) {
                saveState = true
            }
            launchSingleTop = true
            restoreState = true
        }
    }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val useNavRail = maxWidth >= 600.dp

        Row(modifier = Modifier.fillMaxSize()) {
            if (useNavRail && isTopLevelRoute) {
                NavigationRail(
                    containerColor = MaterialTheme.colorScheme.surface
                ) {
                    topDestinations.forEach { dest ->
                        val selected = currentRoute == dest.route
                        NavigationRailItem(
                            selected = selected,
                            onClick = { navigateTopLevel(dest.route) },
                            icon = {
                                Icon(
                                    imageVector = if (selected) dest.selectedIcon else dest.unselectedIcon,
                                    contentDescription = t(prefs.language, dest.labelEn, dest.labelHi)
                                )
                            },
                            label = {
                                Text(t(prefs.language, dest.labelEn, dest.labelHi))
                            },
                            modifier = Modifier.testTag(dest.testTag)
                        )
                    }
                }
            }

            Scaffold(
                modifier = Modifier.fillMaxSize(),
                snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
                contentWindowInsets = if (currentRoute == AgriRoutes.ROUTE_SCAN) {
                    WindowInsets(0, 0, 0, 0)
                } else {
                    WindowInsets(0, 0, 0, 0)
                },
                bottomBar = {
                    if (!useNavRail && isTopLevelRoute) {
                        NavigationBar(
                            containerColor = MaterialTheme.colorScheme.surface
                        ) {
                            topDestinations.forEach { dest ->
                                val selected = currentRoute == dest.route
                                NavigationBarItem(
                                    selected = selected,
                                    onClick = { navigateTopLevel(dest.route) },
                                    icon = {
                                        Icon(
                                            imageVector = if (selected) dest.selectedIcon else dest.unselectedIcon,
                                            contentDescription = t(prefs.language, dest.labelEn, dest.labelHi)
                                        )
                                    },
                                    label = {
                                        Text(t(prefs.language, dest.labelEn, dest.labelHi))
                                    },
                                    modifier = Modifier.testTag(dest.testTag)
                                )
                            }
                        }
                    }
                }
            ) { innerPadding ->
                NavHost(
                    navController = navController,
                    startDestination = AgriRoutes.ROUTE_HOME,
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding)
                ) {
                    composable(AgriRoutes.ROUTE_HOME) {
                        HomeScreen(
                            scans = scans,
                            language = prefs.language,
                            isAirplaneMode = isAirplaneMode,
                            isAnalyzing = isAnalyzing,
                            modelStatus = modelStatus,
                            samplePresets = viewModel.sampleLeafPresets,
                            onRefreshAirplaneMode = viewModel::refreshAirplaneModeStatus,
                            onToggleLanguage = {
                                val next = if (prefs.language == AppLanguage.ENGLISH) {
                                    AppLanguage.HINDI
                                } else {
                                    AppLanguage.ENGLISH
                                }
                                viewModel.setLanguage(next)
                            },
                            onOpenScanner = { navigateTopLevel(AgriRoutes.ROUTE_SCAN) },
                            onPickPhoto = { uri ->
                                viewModel.analyzePhotoPickerUri(uri) { scanId ->
                                    navController.navigate(AgriRoutes.diagnosisDetail(scanId))
                                }
                            },
                            onRunSampleLeaf = { preset ->
                                viewModel.analyzeSampleLeaf(preset) { scanId ->
                                    navController.navigate(AgriRoutes.diagnosisDetail(scanId))
                                }
                            },
                            onOpenScanDetail = { scanId ->
                                navController.navigate(AgriRoutes.diagnosisDetail(scanId))
                            },
                            onOpenHistory = { navigateTopLevel(AgriRoutes.ROUTE_HISTORY) },
                            onOpenOfflineLab = { navController.navigate(AgriRoutes.ROUTE_OFFLINE_LAB) },
                            modifier = Modifier.statusBarsPadding()
                        )
                    }

                    composable(AgriRoutes.ROUTE_SCAN) {
                        ScannerScreen(
                            language = prefs.language,
                            selectedCropHint = prefs.selectedCropHint,
                            supportedCrops = viewModel.knowledgeBase.supportedCrops,
                            liveScanEnabled = prefs.liveScanEnabled,
                            livePrediction = livePrediction,
                            isAnalyzing = isAnalyzing,
                            samplePresets = viewModel.sampleLeafPresets,
                            onSelectCropHint = viewModel::setCropHint,
                            onToggleLiveScan = viewModel::setLiveScanEnabled,
                            onLiveFrame = viewModel::analyzeLiveFrame,
                            onCaptureFrame = { bitmap ->
                                viewModel.captureAndDiagnose(bitmap) { scanId ->
                                    navController.navigate(AgriRoutes.diagnosisDetail(scanId))
                                }
                            },
                            onPickGalleryPhoto = { uri ->
                                viewModel.analyzePhotoPickerUri(uri) { scanId ->
                                    navController.navigate(AgriRoutes.diagnosisDetail(scanId))
                                }
                            },
                            onSelectSamplePreset = { preset ->
                                viewModel.analyzeSampleLeaf(preset) { scanId ->
                                    navController.navigate(AgriRoutes.diagnosisDetail(scanId))
                                }
                            }
                        )
                    }

                    composable(AgriRoutes.ROUTE_LIBRARY) {
                        LibraryScreen(
                            knowledgeBase = viewModel.knowledgeBase,
                            language = prefs.language,
                            modifier = Modifier.statusBarsPadding()
                        )
                    }

                    composable(AgriRoutes.ROUTE_HISTORY) {
                        HistoryScreen(
                            scans = scans,
                            language = prefs.language,
                            onOpenScanDetail = { scanId ->
                                navController.navigate(AgriRoutes.diagnosisDetail(scanId))
                            },
                            onOpenScanner = { navigateTopLevel(AgriRoutes.ROUTE_SCAN) },
                            modifier = Modifier.statusBarsPadding()
                        )
                    }

                    composable(AgriRoutes.ROUTE_OFFLINE_LAB) {
                        OfflineLabScreen(
                            language = prefs.language,
                            isAirplaneMode = isAirplaneMode,
                            modelStatus = modelStatus,
                            benchmarkResult = benchmarkResult,
                            isBenchmarking = isBenchmarking,
                            onBack = { navController.popBackStack() },
                            onRefreshAirplaneMode = viewModel::refreshAirplaneModeStatus,
                            onSelectLanguage = viewModel::setLanguage,
                            onImportTfliteUri = viewModel::importCustomTfliteModel,
                            onResetModel = viewModel::resetToBuiltInEngine,
                            onRunBenchmark = viewModel::runOfflineBenchmark
                        )
                    }

                    composable(
                        route = AgriRoutes.ROUTE_DIAGNOSIS_DETAIL,
                        arguments = listOf(navArgument("scanId") { type = NavType.LongType })
                    ) { backStackEntry ->
                        val scanId = backStackEntry.arguments?.getLong("scanId") ?: -1L
                        val scanRecord by viewModel.getScanByIdFlow(scanId)
                            .collectAsStateWithLifecycle(initialValue = null)
                        val diseaseInfo = scanRecord?.let { viewModel.resolveDisease(it.diseaseId) }

                        DiagnosisDetailScreen(
                            scan = scanRecord,
                            diseaseInfo = diseaseInfo,
                            language = prefs.language,
                            onBack = { navController.popBackStack() },
                            onSaveNotes = { notes -> viewModel.updateFieldNotes(scanId, notes) },
                            onToggleTreated = { treated -> viewModel.toggleTreatedStatus(scanId, treated) },
                            onDeleteScan = {
                                viewModel.deleteScan(scanId)
                                navController.popBackStack()
                            }
                        )
                    }
                }
            }
        }
    }
}
