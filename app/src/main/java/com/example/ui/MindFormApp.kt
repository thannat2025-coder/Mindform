package com.example.ui

import androidx.activity.compose.BackHandler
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
import androidx.compose.material.icons.automirrored.filled.MenuBook
import androidx.compose.material.icons.automirrored.outlined.MenuBook
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.FolderShared
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.FolderShared
import androidx.compose.material.icons.outlined.Security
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.ui.screens.CaptureStudioScreen
import com.example.ui.screens.CaseDetailScreen
import com.example.ui.screens.CasesListScreen
import com.example.ui.screens.SecuritySettingsScreen
import com.example.ui.screens.VaultLockScreen
import com.example.ui.screens.WorksheetGuideScreen

@Composable
fun MindFormApp(
    viewModel: MindFormViewModel,
    onScreenProtectionChanged: (Boolean) -> Unit
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val allCases by viewModel.allCases.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }

    LaunchedEffect(uiState.vault.screenProtectionEnabled) {
        onScreenProtectionChanged(uiState.vault.screenProtectionEnabled)
    }

    LaunchedEffect(uiState.snackbarMessage) {
        val msg = uiState.snackbarMessage
        if (!msg.isNullOrBlank()) {
            snackbarHostState.showSnackbar(msg)
            viewModel.clearSnackbar()
        }
    }

    if (!uiState.vault.isUnlocked) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.safeDrawing)
        ) {
            VaultLockScreen(
                isPinConfigured = uiState.vault.isPinConfigured,
                errorMessage = uiState.vault.pinError,
                lockoutSeconds = uiState.vault.lockoutSeconds,
                onTickLockout = viewModel::refreshLockoutCountdown,
                onSetupPin = viewModel::setupNewPin,
                onUnlock = viewModel::unlockVault,
                onClearError = viewModel::clearPinError
            )
        }
        return
    }

    val selectedCase = remember(uiState.selectedCaseId, allCases) {
        uiState.selectedCaseId?.let { id -> allCases.find { it.id == id } }
    }

    if (selectedCase != null) {
        Scaffold(
            snackbarHost = { SnackbarHost(snackbarHostState) },
            containerColor = MaterialTheme.colorScheme.background,
            contentWindowInsets = WindowInsets.safeDrawing
        ) { innerPadding ->
            Box(modifier = Modifier.fillMaxSize().padding(innerPadding)) {
                CaseDetailScreen(
                    record = selectedCase,
                    aiTaskState = uiState.aiTaskState,
                    streamingChatReply = uiState.streamingChatReply,
                    isChatSending = uiState.isChatSending,
                    onSuppressNextAutoLock = viewModel::suppressNextAutoLock,
                    onShowMessage = viewModel::showMessage,
                    onDismissAiError = viewModel::dismissAiError,
                    onAnalyzeDraft = { viewModel.analyzeSavedDraft(selectedCase) },
                    onBack = viewModel::closeCaseDetail,
                    onExport = { type -> viewModel.exportReport(selectedCase, type) },
                    onDelete = { viewModel.deleteCase(selectedCase.id) },
                    onUpdateFormulation = { updated -> viewModel.updateFormulationManually(selectedCase, updated) },
                    onAskQuestion = { q -> viewModel.askConsultationQuestion(selectedCase, q) },
                    onAddFollowUpAndRefine = { scale, score, note ->
                        viewModel.addFollowUpAndRefine(selectedCase, scale, score, note)
                    }
                )
            }
        }
        return
    }

    if (uiState.activeTab != MainTab.CASES) {
        BackHandler { viewModel.selectTab(MainTab.CASES) }
    }

    val navItems = listOf(
        Triple(MainTab.CASES, Icons.Filled.FolderShared, Icons.Outlined.FolderShared),
        Triple(MainTab.CAPTURE, Icons.Filled.AutoAwesome, Icons.Outlined.AutoAwesome),
        Triple(MainTab.GUIDE, Icons.AutoMirrored.Filled.MenuBook, Icons.AutoMirrored.Outlined.MenuBook),
        Triple(MainTab.SECURITY, Icons.Filled.Security, Icons.Outlined.Security)
    )

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val useRail = maxWidth >= 600.dp

        Scaffold(
            snackbarHost = { SnackbarHost(snackbarHostState) },
            containerColor = MaterialTheme.colorScheme.background,
            contentWindowInsets = WindowInsets.safeDrawing,
            bottomBar = {
                if (!useRail) {
                    NavigationBar(
                        windowInsets = WindowInsets.navigationBars,
                        containerColor = MaterialTheme.colorScheme.surface
                    ) {
                        navItems.forEach { (tab, filledIcon, outlinedIcon) ->
                            val selected = uiState.activeTab == tab
                            NavigationBarItem(
                                selected = selected,
                                onClick = { viewModel.selectTab(tab) },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) filledIcon else outlinedIcon,
                                        contentDescription = tab.labelTh
                                    )
                                },
                                label = { Text(tab.labelTh, maxLines = 1) },
                                modifier = Modifier.testTag("nav_${tab.name.lowercase()}")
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
                    NavigationRail(containerColor = MaterialTheme.colorScheme.surface) {
                        navItems.forEach { (tab, filledIcon, outlinedIcon) ->
                            val selected = uiState.activeTab == tab
                            NavigationRailItem(
                                selected = selected,
                                onClick = { viewModel.selectTab(tab) },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) filledIcon else outlinedIcon,
                                        contentDescription = tab.labelTh
                                    )
                                },
                                label = { Text(tab.labelTh) },
                                modifier = Modifier.testTag("rail_${tab.name.lowercase()}")
                            )
                        }
                    }
                }

                Box(modifier = Modifier.weight(1f).fillMaxSize()) {
                    when (uiState.activeTab) {
                        MainTab.CASES -> CasesListScreen(
                            cases = allCases,
                            searchQuery = uiState.searchQuery,
                            filterRedFlagOnly = uiState.filterRedFlagOnly,
                            onSearchChange = viewModel::updateSearchQuery,
                            onToggleRedFlagFilter = viewModel::toggleRedFlagFilter,
                            onOpenCase = viewModel::openCase,
                            onNewCaseClick = { viewModel.selectTab(MainTab.CAPTURE) },
                            onLockVault = viewModel::lockVault
                        )

                        MainTab.CAPTURE -> CaptureStudioScreen(
                            attachments = uiState.pendingAttachments,
                            autoScrubEnabled = uiState.vault.autoScrubEnabled,
                            aiTaskState = uiState.aiTaskState,
                            onSuppressNextAutoLock = viewModel::suppressNextAutoLock,
                            onAddDocumentUri = viewModel::addDocumentUri,
                            onRemoveAttachment = viewModel::removeAttachment,
                            onTranscribeAudio = viewModel::transcribeRecordedAudio,
                            onSaveDraft = viewModel::saveDraftCase,
                            onAnalyzeCase = viewModel::analyzeAndSaveNewCase,
                            onDismissError = viewModel::dismissAiError
                        )

                        MainTab.GUIDE -> WorksheetGuideScreen()

                        MainTab.SECURITY -> SecuritySettingsScreen(
                            vault = uiState.vault,
                            caseCount = allCases.size,
                            onSuppressNextAutoLock = viewModel::suppressNextAutoLock,
                            onLockNow = viewModel::lockVault,
                            onChangePin = viewModel::changePin,
                            onSetAutoLockMinutes = viewModel::setAutoLockMinutes,
                            onSetAutoScrub = viewModel::setAutoScrubEnabled,
                            onSetScreenProtection = viewModel::setScreenProtectionEnabled,
                            onExportEncryptedBackup = viewModel::exportEncryptedVaultBackup,
                            onImportEncryptedBackup = viewModel::importEncryptedVaultBackup,
                            onWipeVault = viewModel::wipeEntireVault
                        )
                    }
                }
            }
        }
    }
}
