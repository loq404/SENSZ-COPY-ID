package com.example

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.FormatListNumbered
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Tune
import androidx.compose.material.icons.rounded.FormatListNumbered
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.NavigationRailItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.GameIdEntity
import com.example.overlay.OverlayService
import com.example.ui.MainViewModel
import com.example.ui.UiMessage
import com.example.ui.components.AddEditEntryDialog
import com.example.ui.components.BulkPasteDialog
import com.example.ui.components.ConfirmClearAllDialog
import com.example.ui.components.ImportChoiceDialog
import com.example.ui.components.OverlayPermissionDialog
import com.example.ui.components.SearchJumpDialog
import com.example.ui.components.rememberNeonAccentColor
import com.example.ui.screens.HomeScreen
import com.example.ui.screens.ListScreen
import com.example.ui.screens.SettingsScreen
import com.example.ui.theme.ObsidianBg
import com.example.ui.theme.ObsidianSurface
import com.example.ui.theme.SenszCopyIdTheme
import com.example.ui.theme.TextMuted

private enum class SenszTab(
    val label: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
    val testTag: String
) {
    HOME("Beranda", Icons.Rounded.Home, Icons.Outlined.Home, "nav_home"),
    LIST("Daftar ID", Icons.Rounded.FormatListNumbered, Icons.Outlined.FormatListNumbered, "nav_list"),
    SETTINGS("Studio", Icons.Rounded.Tune, Icons.Outlined.Tune, "nav_settings")
}

class MainActivity : ComponentActivity() {
    private val viewModel: MainViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(ObsidianBg.toArgb()),
            navigationBarStyle = SystemBarStyle.dark(ObsidianSurface.toArgb())
        )
        setContent {
            SenszCopyIdTheme {
                SenszAppRoot(viewModel = viewModel)
            }
        }
    }

    override fun onResume() {
        super.onResume()
        viewModel.refreshOverlayPermission()
    }
}

@Composable
private fun SenszAppRoot(viewModel: MainViewModel) {
    val context = LocalContext.current
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val neonColor = rememberNeonAccentColor(state.prefs)

    var selectedTab by rememberSaveable { mutableStateOf(SenszTab.HOME) }
    var showSearchDialog by remember { mutableStateOf(false) }
    var showAddDialog by remember { mutableStateOf(false) }
    var editingEntity by remember { mutableStateOf<GameIdEntity?>(null) }
    var showBulkPasteDialog by remember { mutableStateOf(false) }
    var showImportChoiceDialog by remember { mutableStateOf(false) }
    var pendingReplaceImport by remember { mutableStateOf(true) }
    var showClearAllDialog by remember { mutableStateOf(false) }
    var showOverlayPermDialog by remember { mutableStateOf(false) }

    // Toast event observer
    LaunchedEffect(Unit) {
        viewModel.events.collect { event ->
            when (event) {
                is UiMessage.ToastText -> {
                    Toast.makeText(context, event.text, Toast.LENGTH_SHORT).show()
                }
                is UiMessage.RequestOverlayPermission -> {
                    showOverlayPermDialog = true
                }
            }
        }
    }

    // SAF Import .txt launcher
    val importTxtLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri: Uri? ->
        uri?.let { viewModel.importFromUri(it, replaceExisting = pendingReplaceImport) }
    }

    // SAF Export .txt launcher
    val exportTxtLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("text/plain")
    ) { uri: Uri? ->
        uri?.let { viewModel.exportToUri(it) }
    }

    // Zero-permission Photo Picker for custom circular logo
    val logoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri: Uri? ->
        uri?.let { viewModel.saveCustomLogo(it) }
    }

    // Overlay permission launcher
    val overlayPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult()
    ) {
        viewModel.refreshOverlayPermission()
        if (Settings.canDrawOverlays(context)) {
            OverlayService.start(context)
        }
    }

    // Optional notification permission for API 33+
    val notificationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) {
        // Start overlay regardless of notification permission outcome
        OverlayService.start(context)
    }

    val launchOverlayWithChecks: () -> Unit = {
        viewModel.refreshOverlayPermission()
        when {
            state.isOverlayRunning -> {
                OverlayService.stop(context)
            }
            !Settings.canDrawOverlays(context) -> {
                showOverlayPermDialog = true
            }
            Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
                ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED -> {
                notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
            }
            else -> {
                OverlayService.start(context)
            }
        }
    }

    val triggerImportTxt: () -> Unit = {
        if (state.entries.isEmpty()) {
            pendingReplaceImport = true
            importTxtLauncher.launch(arrayOf("text/plain", "text/*"))
        } else {
            showImportChoiceDialog = true
        }
    }

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .background(ObsidianBg)
    ) {
        val useRail = maxWidth >= 600.dp

        Scaffold(
            modifier = Modifier.fillMaxSize(),
            containerColor = ObsidianBg,
            contentWindowInsets = WindowInsets.safeDrawing,
            bottomBar = {
                if (!useRail) {
                    NavigationBar(
                        containerColor = ObsidianSurface,
                        tonalElevation = 0.dp,
                        windowInsets = WindowInsets.navigationBars
                    ) {
                        SenszTab.entries.forEach { tab ->
                            val selected = selectedTab == tab
                            NavigationBarItem(
                                selected = selected,
                                onClick = { selectedTab = tab },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                        contentDescription = tab.label
                                    )
                                },
                                label = { Text(tab.label, style = MaterialTheme.typography.labelMedium) },
                                colors = NavigationBarItemDefaults.colors(
                                    selectedIconColor = ObsidianBg,
                                    selectedTextColor = neonColor,
                                    indicatorColor = neonColor,
                                    unselectedIconColor = TextMuted,
                                    unselectedTextColor = TextMuted
                                ),
                                modifier = Modifier.testTag(tab.testTag)
                            )
                        }
                    }
                }
            }
        ) { innerPadding ->
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
            ) {
                if (useRail) {
                    NavigationRail(
                        containerColor = ObsidianSurface,
                        modifier = Modifier.windowInsetsPadding(WindowInsets.navigationBars)
                    ) {
                        SenszTab.entries.forEach { tab ->
                            val selected = selectedTab == tab
                            NavigationRailItem(
                                selected = selected,
                                onClick = { selectedTab = tab },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                        contentDescription = tab.label
                                    )
                                },
                                label = { Text(tab.label) },
                                colors = NavigationRailItemDefaults.colors(
                                    selectedIconColor = ObsidianBg,
                                    selectedTextColor = neonColor,
                                    indicatorColor = neonColor,
                                    unselectedIconColor = TextMuted,
                                    unselectedTextColor = TextMuted
                                ),
                                modifier = Modifier
                                    .padding(vertical = 4.dp)
                                    .testTag(tab.testTag)
                            )
                        }
                    }
                }

                Box(modifier = Modifier.weight(1f)) {
                    Crossfade(
                        targetState = selectedTab,
                        animationSpec = tween(180),
                        label = "tab_crossfade"
                    ) { tab ->
                        when (tab) {
                            SenszTab.HOME -> HomeScreen(
                                state = state,
                                neonColor = neonColor,
                                onToggleOverlay = launchOverlayWithChecks,
                                onCopyActive = viewModel::copyActiveEntry,
                                onPrev = { viewModel.stepActive(-1) },
                                onNext = { viewModel.stepActive(1) },
                                onOpenSearch = { showSearchDialog = true },
                                onImportTxt = triggerImportTxt,
                                onOpenBulkPaste = { showBulkPasteDialog = true },
                                onOpenListTab = { selectedTab = SenszTab.LIST }
                            )

                            SenszTab.LIST -> ListScreen(
                                state = state,
                                neonColor = neonColor,
                                onSearchChange = viewModel::updateListSearch,
                                onSelectEntry = { idx ->
                                    viewModel.selectPosition(idx)
                                    Toast.makeText(context, "Posisi aktif: #${idx + 1}", Toast.LENGTH_SHORT).show()
                                },
                                onCopyEntry = viewModel::copySpecificEntry,
                                onEditEntry = { editingEntity = it },
                                onDeleteEntry = viewModel::deleteEntry,
                                onAddSingle = { showAddDialog = true },
                                onOpenBulkPaste = { showBulkPasteDialog = true },
                                onImportTxt = triggerImportTxt,
                                onExportTxt = { exportTxtLauncher.launch("id.txt") },
                                onClearAll = { showClearAllDialog = true }
                            )

                            SenszTab.SETTINGS -> SettingsScreen(
                                state = state,
                                neonColor = neonColor,
                                onPickCustomLogo = {
                                    logoPickerLauncher.launch(
                                        PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                    )
                                },
                                onResetCustomLogo = viewModel::resetCustomLogo,
                                onScaleChange = viewModel::setOverlayScale,
                                onOpacityChange = viewModel::setPanelOpacity,
                                onNeonCycleToggle = viewModel::setNeonCycleEnabled,
                                onNeonColorSelect = viewModel::setNeonColorIndex,
                                onNeonSpeedSelect = viewModel::setNeonSpeedMs,
                                onAutoAdvanceToggle = viewModel::setAutoAdvanceOnCopy,
                                onCopyIdOnlyToggle = viewModel::setCopyIdOnly,
                                onHapticsToggle = viewModel::setHapticsEnabled,
                                onResetPosition = viewModel::resetPositionToStart,
                                onResetOverlayCoords = viewModel::resetOverlayCoordinates,
                                onResetStats = viewModel::resetCopiedStats
                            )
                        }
                    }
                }
            }
        }
    }

    // ===== Dialogs =====
    if (showSearchDialog) {
        SearchJumpDialog(
            totalEntries = state.entries.size,
            onDismiss = { showSearchDialog = false },
            onSubmit = { q -> viewModel.searchAndJump(q) }
        )
    }

    if (showAddDialog) {
        AddEditEntryDialog(
            title = "Tambah ID Game",
            confirmLabel = "Tambah",
            onDismiss = { showAddDialog = false },
            onSave = viewModel::addSingleEntry
        )
    }

    editingEntity?.let { entity ->
        AddEditEntryDialog(
            title = "Ubah ID Game",
            initialValue = entity.rawText,
            confirmLabel = "Simpan",
            onDismiss = { editingEntity = null },
            onSave = { newText -> viewModel.updateEntry(entity, newText) }
        )
    }

    if (showBulkPasteDialog) {
        BulkPasteDialog(
            hasExistingItems = state.entries.isNotEmpty(),
            onDismiss = { showBulkPasteDialog = false },
            onSubmit = { rawText, replace -> viewModel.importRawText(rawText, replace) }
        )
    }

    if (showImportChoiceDialog) {
        ImportChoiceDialog(
            onDismiss = { showImportChoiceDialog = false },
            onChoose = { replace ->
                pendingReplaceImport = replace
                importTxtLauncher.launch(arrayOf("text/plain", "text/*"))
            }
        )
    }

    if (showClearAllDialog) {
        ConfirmClearAllDialog(
            count = state.entries.size,
            onDismiss = { showClearAllDialog = false },
            onConfirm = viewModel::clearAllEntries
        )
    }

    if (showOverlayPermDialog) {
        OverlayPermissionDialog(
            onDismiss = { showOverlayPermDialog = false },
            onOpenSettings = {
                val intent = Intent(
                    Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
                    Uri.parse("package:${context.packageName}")
                )
                overlayPermissionLauncher.launch(intent)
            }
        )
    }
}
