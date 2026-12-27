package com.example

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.content.pm.ActivityInfo
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Casino
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.Forum
import androidx.compose.material.icons.filled.Person
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.ai.AiCoachViewModel
import com.example.ai.configureAppCheck
import com.example.data.AppDatabase
import com.example.data.FullCezaliRepository
import com.example.data.GiftItem
import com.example.ui.AppDestination
import com.example.ui.AppViewModel
import com.example.ui.screens.*
import com.example.ui.theme.*

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        // Configure Firebase App Check with launch intent before any UI, ViewModels, or Firebase operations.
        configureAppCheck(this, intent)

        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(ObsidianBlack.toArgb()),
            navigationBarStyle = SystemBarStyle.dark(ObsidianBlack.toArgb())
        )
        val db = AppDatabase.getInstance(applicationContext)
        val repository = FullCezaliRepository(db.appDao())

        setContent {
            val viewModel: AppViewModel = viewModel(factory = AppViewModel.Factory(repository))
            val aiCoachViewModel: AiCoachViewModel = viewModel()
            FullCezaliAppRoot(viewModel = viewModel, aiCoachViewModel = aiCoachViewModel)
        }
    }
}

private tailrec fun Context.findActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findActivity()
    else -> null
}

@Composable
fun FullCezaliAppRoot(viewModel: AppViewModel, aiCoachViewModel: AiCoachViewModel) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val coachState by aiCoachViewModel.uiState.collectAsStateWithLifecycle()
    val profile by viewModel.profile.collectAsStateWithLifecycle()
    val ledger by viewModel.ledger.collectAsStateWithLifecycle()
    val gifts by viewModel.gifts.collectAsStateWithLifecycle()
    val tableChat by viewModel.tableChat.collectAsStateWithLifecycle()
    val personalChat by viewModel.personalChat.collectAsStateWithLifecycle()
    val reports by viewModel.reports.collectAsStateWithLifecycle()
    val appeals by viewModel.appeals.collectAsStateWithLifecycle()
    val adminInbox by viewModel.adminInbox.collectAsStateWithLifecycle()
    val auditLog by viewModel.auditLog.collectAsStateWithLifecycle()
    val assistantAdmins by viewModel.assistantAdmins.collectAsStateWithLifecycle()

    val selectedTheme = remember(profile.selectedThemeId) {
        TableThemeId.fromId(profile.selectedThemeId)
    }

    // Automatic orientation management:
    // Game Table runs in Landscape; Personal Chat and Lobby/Profile/Admin run in Portrait!
    val context = LocalContext.current
    LaunchedEffect(uiState.destination) {
        val activity = context.findActivity() ?: return@LaunchedEffect
        val targetOrientation = when (uiState.destination) {
            AppDestination.TABLE -> ActivityInfo.SCREEN_ORIENTATION_SENSOR_LANDSCAPE
            else -> ActivityInfo.SCREEN_ORIENTATION_PORTRAIT
        }
        if (activity.requestedOrientation != targetOrientation) {
            activity.requestedOrientation = targetOrientation
        }
    }

    BackHandler(enabled = uiState.destination != AppDestination.LOBBY) {
        viewModel.navigateBack()
    }

    val snackbarHostState = remember { SnackbarHostState() }
    LaunchedEffect(uiState.snackbarMessage) {
        val msg = uiState.snackbarMessage ?: return@LaunchedEffect
        snackbarHostState.showSnackbar(msg, duration = SnackbarDuration.Short)
        viewModel.clearSnackbar()
    }

    FullCezaliTheme(tableTheme = selectedTheme) {
        val showBottomNav = uiState.destination in setOf(
            AppDestination.LOBBY,
            AppDestination.CHAMPIONSHIP,
            AppDestination.SOCIAL_CHAT,
            AppDestination.PROFILE
        )

        Scaffold(
            containerColor = ObsidianBlack,
            snackbarHost = {
                SnackbarHost(hostState = snackbarHostState) { data ->
                    Snackbar(
                        snackbarData = data,
                        containerColor = ObsidianElevated,
                        contentColor = BrightGold,
                        actionColor = RoyalGold
                    )
                }
            },
            bottomBar = {
                if (showBottomNav) {
                    NavigationBar(
                        containerColor = ObsidianSurface,
                        contentColor = BrightGold,
                        windowInsets = WindowInsets.navigationBars
                    ) {
                        val navItems = listOf(
                            Triple(AppDestination.LOBBY, "Masa", Icons.Default.Casino),
                            Triple(AppDestination.CHAMPIONSHIP, "Şampiyonluk", Icons.Default.EmojiEvents),
                            Triple(AppDestination.SOCIAL_CHAT, "Sohbet", Icons.Default.Forum),
                            Triple(AppDestination.PROFILE, "Profil", Icons.Default.Person)
                        )
                        navItems.forEach { (dest, label, icon) ->
                            val selected = uiState.destination == dest
                            NavigationBarItem(
                                selected = selected,
                                onClick = { viewModel.navigateTo(dest) },
                                icon = { Icon(icon, contentDescription = label) },
                                label = { Text(label, maxLines = 1) },
                                colors = NavigationBarItemDefaults.colors(
                                    selectedIconColor = ObsidianBlack,
                                    selectedTextColor = BrightGold,
                                    indicatorColor = RoyalGold,
                                    unselectedIconColor = MutedSand,
                                    unselectedTextColor = MutedSand
                                ),
                                modifier = Modifier.testTag("nav_${dest.name.lowercase()}")
                            )
                        }
                    }
                }
            }
        ) { innerPadding ->
            val contentModifier = if (uiState.destination == AppDestination.TABLE) {
                Modifier.fillMaxSize()
            } else {
                Modifier.fillMaxSize().padding(innerPadding)
            }
            Box(modifier = contentModifier) {
                when (uiState.destination) {
                    AppDestination.LOBBY -> LobbyScreen(
                        profile = profile,
                        config = uiState.lobbyConfig,
                        hasActiveTable = uiState.tableState != null,
                        onModeChange = viewModel::updateLobbyMode,
                        onFoldingChange = viewModel::updateLobbyFolding,
                        onAssistChange = viewModel::updateLobbyAssist,
                        onEntryFeeChange = viewModel::updateLobbyEntryFee,
                        onStartTable = viewModel::startLocalTable,
                        onResumeTable = viewModel::resumeActiveTable,
                        onClaimDailyBonus = viewModel::claimDailyBonus,
                        onOpenAdminPanel = { viewModel.navigateTo(AppDestination.ADMIN_PANEL) },
                        onOpenPrivacyPolicy = { viewModel.navigateTo(AppDestination.PRIVACY_POLICY) },
                        onOpenAiCoach = { viewModel.navigateTo(AppDestination.AI_COACH) }
                    )

                    AppDestination.TABLE -> {
                        val table = uiState.tableState
                        if (table != null) {
                            GameTableScreen(
                                tableState = table,
                                selectedTileIds = uiState.selectedTileIds,
                                stagedGroups = uiState.stagedGroups,
                                tableChatMessages = tableChat,
                                showWalkingCat = uiState.showWalkingCatAnimation,
                                walkingCatSender = uiState.walkingCatSender,
                                onDrawDeck = viewModel::drawFromDeck,
                                onDrawDiscard = viewModel::drawFromDiscard,
                                onToggleTile = viewModel::toggleTileSelection,
                                onAddStagedGroup = viewModel::addSelectedAsStagedGroup,
                                onClearStaged = viewModel::clearStagedGroups,
                                onOpenSeries = { viewModel.attemptOpen(asPairs = false) },
                                onOpenPairs = { viewModel.attemptOpen(asPairs = true) },
                                onOpenAssisted = viewModel::openWithAssistedSuggestion,
                                onLayOffTileToMeld = viewModel::layOffTileToMeld,
                                onLayOffSelectedToMeld = viewModel::layOffSelectedTileToMeld,
                                onDiscardSelected = viewModel::discardSelectedTile,
                                onDiscardTileById = viewModel::discardTile,
                                onSendQuickTea = { viewModel.sendGift(GiftItem.CAY, "Masa") },
                                onSortColor = viewModel::sortHumanHandByColor,
                                onSortNumber = viewModel::sortHumanHandByNumber,
                                onReorderTile = viewModel::reorderHumanTile,
                                onAdvanceNextHand = viewModel::advanceToNextHand,
                                onToggleTempAuto = viewModel::toggleTemporaryAutoControl,
                                onReclaimControl = viewModel::reclaimHumanControl,
                                onSendTableChat = { viewModel.sendChatMessage("table_chat", it) },
                                onOpenPersonalChat = { viewModel.navigateTo(AppDestination.SOCIAL_CHAT) },
                                onOpenAiCoach = { viewModel.navigateTo(AppDestination.AI_COACH) },
                                onLeaveTable = viewModel::leaveTableToLobby
                            )
                        } else {
                            LaunchedEffect(Unit) { viewModel.navigateTo(AppDestination.LOBBY) }
                        }
                    }

                    AppDestination.CHAMPIONSHIP -> ChampionshipScreen(profile = profile)

                    AppDestination.SOCIAL_CHAT -> SocialAndChatScreen(
                        profile = profile,
                        personalMessages = personalChat,
                        adminInboxMessages = adminInbox,
                        myReports = reports,
                        hasActiveTableToReturn = uiState.tableState != null,
                        onReturnToTable = viewModel::resumeActiveTable,
                        onToggleFriendRequests = viewModel::setFriendRequestsEnabled,
                        onSendPersonalMessage = { txt, uri, viewOnce ->
                            viewModel.sendChatMessage("personal_chat", txt, uri, viewOnce)
                        },
                        onMarkViewOnceOpened = viewModel::markViewOnceMediaOpened,
                        onSendWriteToAdmin = viewModel::sendWriteToAdmin,
                        onSubmitReport = viewModel::submitReport,
                        onSubmitBanAppeal = viewModel::submitBanAppeal
                    )

                    AppDestination.PROFILE -> ProfileAndThemesScreen(
                        profile = profile,
                        ledger = ledger,
                        gifts = gifts,
                        showWalkingCat = uiState.showWalkingCatAnimation,
                        walkingCatSender = uiState.walkingCatSender,
                        onSaveProfile = viewModel::saveProfile,
                        onUpdateAvatar = viewModel::updateAvatar,
                        onSelectTheme = viewModel::selectTheme,
                        onSendGift = viewModel::sendGift,
                        onSwitchRole = viewModel::switchLocalDemoRole,
                        onOpenAdminPanel = { viewModel.navigateTo(AppDestination.ADMIN_PANEL) },
                        onOpenPrivacyPolicy = { viewModel.navigateTo(AppDestination.PRIVACY_POLICY) }
                    )

                    AppDestination.ADMIN_PANEL -> AdminPanelScreen(
                        profile = profile,
                        reports = reports,
                        appeals = appeals,
                        inbox = adminInbox,
                        auditLog = auditLog,
                        assistants = assistantAdmins,
                        onBack = { viewModel.navigateTo(AppDestination.LOBBY) },
                        onToggleUnlimitedTokens = viewModel::toggleUnlimitedAdminTokens,
                        onIssueProgressiveBan = viewModel::issueProgressiveBan,
                        onLiftBan = viewModel::liftBan,
                        onChangeBanDuration = viewModel::changeBanDuration,
                        onToggleChatMute = viewModel::toggleChatMute,
                        onResolveReport = viewModel::resolveReport,
                        onResolveAppeal = viewModel::resolveAppeal,
                        onReplyInbox = viewModel::replyAdminInbox,
                        onAppointAssistant = viewModel::appointAssistantAdmin,
                        onRemoveAssistant = viewModel::removeAssistantAdmin
                    )

                    AppDestination.PRIVACY_POLICY -> PrivacyPolicyScreen(
                        profile = profile,
                        onBack = { viewModel.navigateBack() },
                        onAcceptPolicy = viewModel::acceptPrivacyPolicy,
                        onClearChatHistory = viewModel::clearChatHistory,
                        onResetAllLocalData = viewModel::resetAllLocalData
                    )

                    AppDestination.AI_COACH -> AiCoachScreen(
                        coachState = coachState,
                        activeTable = uiState.tableState,
                        onBack = { viewModel.navigateBack() },
                        onReturnToTable = viewModel::resumeActiveTable,
                        onSendQuestion = aiCoachViewModel::sendQuestion,
                        onAnalyzeActiveTable = aiCoachViewModel::analyzeActiveTable,
                        onRetry = aiCoachViewModel::retryLastError,
                        onClearChat = aiCoachViewModel::clearConversation
                    )
                }
            }
        }
    }
}
