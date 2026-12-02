package com.example.ui

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Language
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Webhook
import androidx.compose.material.icons.outlined.History
import androidx.compose.material.icons.outlined.PlayArrow
import androidx.compose.material.icons.outlined.Webhook
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavDestination.Companion.hasRoute
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.example.R
import com.example.data.local.WebhookEndpointEntity
import com.example.ui.components.EndpointEditorDialog
import com.example.ui.components.ExecutionDetailSheet
import com.example.ui.components.RunnerSettingsDialog
import com.example.ui.navigation.EndpointsRoute
import com.example.ui.navigation.HistoryRoute
import com.example.ui.navigation.RunRoute
import com.example.ui.screens.AgentConsoleScreen
import com.example.ui.screens.EndpointsScreen
import com.example.ui.screens.HistoryScreen
import com.example.ui.viewmodel.AgentFlowViewModel
import com.example.util.LanguageManager
import com.example.util.openTargetLink
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AgentFlowApp(viewModel: AgentFlowViewModel) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val snackbarHostState = remember { SnackbarHostState() }
    val navController = rememberNavController()

    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val selectedLog by viewModel.selectedLogForDetail.collectAsStateWithLifecycle()

    var langMenuExpanded by remember { mutableStateOf(false) }
    var showSettingsDialog by remember { mutableStateOf(false) }
    var showEndpointDialog by remember { mutableStateOf(false) }
    var editingEndpoint by remember { mutableStateOf<WebhookEndpointEntity?>(null) }

    val copiedMessage = stringResource(R.string.copied_to_clipboard)
    val openLinkErrorMessage = stringResource(R.string.error_open_link)

    LaunchedEffect(Unit) {
        viewModel.syncCurrentLanguageTag()
    }

    val navBackStackEntry by navController.currentBackStackEntryAsState()
    val currentDestination = navBackStackEntry?.destination

    val isRunSelected = currentDestination?.hasRoute<RunRoute>() == true
    val isEndpointsSelected = currentDestination?.hasRoute<EndpointsRoute>() == true
    val isHistorySelected = currentDestination?.hasRoute<HistoryRoute>() == true

    fun navigateTo(route: Any) {
        navController.navigate(route) {
            popUpTo(navController.graph.findStartDestination().id) {
                saveState = true
            }
            launchSingleTop = true
            restoreState = true
        }
    }

    fun copyToClipboard(text: String) {
        val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
        clipboard.setPrimaryClip(ClipData.newPlainText("AgentFlow", text))
        scope.launch { snackbarHostState.showSnackbar(copiedMessage) }
    }

    fun shareText(text: String) {
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_TEXT, text)
        }
        runCatching {
            context.startActivity(Intent.createChooser(intent, null))
        }
    }

    if (showSettingsDialog) {
        RunnerSettingsDialog(
            settings = uiState.settings,
            onDismiss = { showSettingsDialog = false },
            onSave = { userId, timeout, pretty ->
                viewModel.updateRunnerSettings(userId, timeout, pretty)
                showSettingsDialog = false
            },
        )
    }

    if (showEndpointDialog) {
        EndpointEditorDialog(
            existingEndpoint = editingEndpoint,
            onDismiss = {
                showEndpointDialog = false
                editingEndpoint = null
            },
            onSave = { id, name, platform, url, authName, authVal, makeActive ->
                viewModel.saveEndpoint(id, name, platform, url, authName, authVal, makeActive)
                showEndpointDialog = false
                editingEndpoint = null
            },
        )
    }

    selectedLog?.let { log ->
        ExecutionDetailSheet(
            log = log,
            prettyJson = uiState.settings.prettyJson,
            onDismiss = { viewModel.inspectLog(null) },
            onCopyResponse = { copyToClipboard(it) },
            onLoadInConsole = { selected ->
                viewModel.loadLogIntoConsole(selected)
                navigateTo(RunRoute)
            },
        )
    }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val useNavigationRail = maxWidth >= 600.dp

        Scaffold(
            contentWindowInsets = WindowInsets.safeDrawing,
            snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
            topBar = {
                TopAppBar(
                    title = {
                        Text(
                            text = stringResource(R.string.screen_title),
                            style = MaterialTheme.typography.titleLarge,
                        )
                    },
                    colors = TopAppBarDefaults.topAppBarColors(
                        containerColor = MaterialTheme.colorScheme.background,
                    ),
                    actions = {
                        Box {
                            TextButton(
                                onClick = { langMenuExpanded = true },
                                modifier = Modifier.testTag("language_selector_button"),
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Language,
                                    contentDescription = stringResource(R.string.select_language),
                                )
                                Text(
                                    text = " ${uiState.draft.selectedLanguageTag.uppercase()}",
                                    style = MaterialTheme.typography.labelLarge,
                                )
                            }
                            DropdownMenu(
                                expanded = langMenuExpanded,
                                onDismissRequest = { langMenuExpanded = false },
                            ) {
                                LanguageManager.supportedLanguages.forEach { lang ->
                                    DropdownMenuItem(
                                        text = { Text("${lang.nativeLabel} (${lang.code})") },
                                        onClick = {
                                            langMenuExpanded = false
                                            viewModel.selectLanguage(lang.code)
                                        },
                                        modifier = Modifier.testTag("lang_option_${lang.code}"),
                                    )
                                }
                            }
                        }

                        IconButton(
                            onClick = { showSettingsDialog = true },
                            modifier = Modifier.testTag("open_settings_button"),
                        ) {
                            Icon(
                                imageVector = Icons.Default.Settings,
                                contentDescription = stringResource(R.string.settings_title),
                            )
                        }
                    },
                )
            },
            bottomBar = {
                if (!useNavigationRail) {
                    NavigationBar {
                        NavigationBarItem(
                            selected = isRunSelected,
                            onClick = { navigateTo(RunRoute) },
                            icon = {
                                Icon(
                                    imageVector = if (isRunSelected) Icons.Filled.PlayArrow else Icons.Outlined.PlayArrow,
                                    contentDescription = null,
                                )
                            },
                            label = { Text(stringResource(R.string.nav_run)) },
                            modifier = Modifier.testTag("nav_run_tab"),
                        )
                        NavigationBarItem(
                            selected = isEndpointsSelected,
                            onClick = { navigateTo(EndpointsRoute) },
                            icon = {
                                Icon(
                                    imageVector = if (isEndpointsSelected) Icons.Filled.Webhook else Icons.Outlined.Webhook,
                                    contentDescription = null,
                                )
                            },
                            label = { Text(stringResource(R.string.nav_endpoints)) },
                            modifier = Modifier.testTag("nav_endpoints_tab"),
                        )
                        NavigationBarItem(
                            selected = isHistorySelected,
                            onClick = { navigateTo(HistoryRoute) },
                            icon = {
                                Icon(
                                    imageVector = if (isHistorySelected) Icons.Filled.History else Icons.Outlined.History,
                                    contentDescription = null,
                                )
                            },
                            label = { Text(stringResource(R.string.nav_history)) },
                            modifier = Modifier.testTag("nav_history_tab"),
                        )
                    }
                }
            },
        ) { innerPadding ->
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding),
            ) {
                if (useNavigationRail) {
                    NavigationRail {
                        NavigationRailItem(
                            selected = isRunSelected,
                            onClick = { navigateTo(RunRoute) },
                            icon = {
                                Icon(
                                    imageVector = if (isRunSelected) Icons.Filled.PlayArrow else Icons.Outlined.PlayArrow,
                                    contentDescription = null,
                                )
                            },
                            label = { Text(stringResource(R.string.nav_run)) },
                            modifier = Modifier.testTag("rail_run_tab"),
                        )
                        NavigationRailItem(
                            selected = isEndpointsSelected,
                            onClick = { navigateTo(EndpointsRoute) },
                            icon = {
                                Icon(
                                    imageVector = if (isEndpointsSelected) Icons.Filled.Webhook else Icons.Outlined.Webhook,
                                    contentDescription = null,
                                )
                            },
                            label = { Text(stringResource(R.string.nav_endpoints)) },
                            modifier = Modifier.testTag("rail_endpoints_tab"),
                        )
                        NavigationRailItem(
                            selected = isHistorySelected,
                            onClick = { navigateTo(HistoryRoute) },
                            icon = {
                                Icon(
                                    imageVector = if (isHistorySelected) Icons.Filled.History else Icons.Outlined.History,
                                    contentDescription = null,
                                )
                            },
                            label = { Text(stringResource(R.string.nav_history)) },
                            modifier = Modifier.testTag("rail_history_tab"),
                        )
                    }
                }

                NavHost(
                    navController = navController,
                    startDestination = RunRoute,
                    modifier = Modifier.weight(1f),
                ) {
                    composable<RunRoute> {
                        AgentConsoleScreen(
                            state = uiState,
                            payloadPreview = viewModel.previewPayloadJson(),
                            onTaskChanged = viewModel::onTaskChanged,
                            onTargetChanged = viewModel::onTargetChanged,
                            onTogglePayloadPreview = viewModel::togglePayloadPreview,
                            onRunClick = {
                                viewModel.runAutomation(
                                    emptyTaskErrRes = R.string.error_empty_task,
                                    noWebhookErrRes = R.string.error_no_webhook,
                                )
                            },
                            onOpenTargetLink = { url ->
                                openTargetLink(context, url).onFailure {
                                    scope.launch { snackbarHostState.showSnackbar(openLinkErrorMessage) }
                                }
                            },
                            onQuickSaveWebhook = { url -> viewModel.saveQuickWebhook(url) },
                            onNavigateToEndpoints = { navigateTo(EndpointsRoute) },
                            onTogglePrettyJson = viewModel::togglePrettyJson,
                            onCopyResponse = ::copyToClipboard,
                            onShareResponse = ::shareText,
                        )
                    }
                    composable<EndpointsRoute> {
                        EndpointsScreen(
                            endpoints = uiState.endpoints,
                            onAddEndpoint = {
                                editingEndpoint = null
                                showEndpointDialog = true
                            },
                            onEditEndpoint = { endpoint ->
                                editingEndpoint = endpoint
                                showEndpointDialog = true
                            },
                            onActivateEndpoint = viewModel::activateEndpoint,
                            onDeleteEndpoint = viewModel::deleteEndpoint,
                        )
                    }
                    composable<HistoryRoute> {
                        HistoryScreen(
                            logs = uiState.filteredLogs,
                            searchQuery = uiState.searchQuery,
                            onSearchQueryChanged = viewModel::onSearchQueryChanged,
                            onInspectLog = viewModel::inspectLog,
                            onDeleteLog = viewModel::deleteLog,
                            onClearAllLogs = viewModel::clearAllLogs,
                        )
                    }
                }
            }
        }
    }
}
