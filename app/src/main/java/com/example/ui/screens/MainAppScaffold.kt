package com.example.ui.screens

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.EmojiEvents
import androidx.compose.material.icons.outlined.Forum
import androidx.compose.material.icons.outlined.LiveTv
import androidx.compose.material.icons.outlined.School
import androidx.compose.material.icons.outlined.SportsEsports
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.Forum
import androidx.compose.material.icons.rounded.LiveTv
import androidx.compose.material.icons.rounded.School
import androidx.compose.material.icons.rounded.SportsEsports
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
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.R
import com.example.auth.signOutFromGoogle
import com.example.model.LearningModule
import com.example.viewmodel.BintangPintarViewModel
import com.example.viewmodel.UserViewModel

private enum class AppTab(
    val titleRes: Int,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
    val tag: String
) {
    PLAY(R.string.nav_play, Icons.Rounded.SportsEsports, Icons.Outlined.SportsEsports, "nav_play"),
    LIVE(R.string.nav_live, Icons.Rounded.LiveTv, Icons.Outlined.LiveTv, "nav_live"),
    RANK(R.string.nav_rank, Icons.Rounded.EmojiEvents, Icons.Outlined.EmojiEvents, "nav_rank"),
    COMMUNITY(R.string.nav_community, Icons.Rounded.Forum, Icons.Outlined.Forum, "nav_community"),
    PORTAL(R.string.nav_portal, Icons.Rounded.School, Icons.Outlined.School, "nav_portal")
}

@Composable
fun MainAppScaffold(
    viewModel: BintangPintarViewModel,
    userViewModel: UserViewModel
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }

    val userAccount by viewModel.userAccount.collectAsStateWithLifecycle()
    val userProfileUiState by userViewModel.uiState.collectAsStateWithLifecycle()
    val activeLearner by viewModel.activeLearner.collectAsStateWithLifecycle()
    val allLearners by viewModel.learners.collectAsStateWithLifecycle()
    val quizAttempts by viewModel.quizAttempts.collectAsStateWithLifecycle()
    val leaderboardState by viewModel.leaderboardState.collectAsStateWithLifecycle()
    val communityState by viewModel.communityState.collectAsStateWithLifecycle()
    val classroomsState by viewModel.classroomsState.collectAsStateWithLifecycle()
    val selectedTeacherClassCode by viewModel.selectedTeacherClassCode.collectAsStateWithLifecycle()
    val teacherClassProgress by viewModel.teacherClassProgress.collectAsStateWithLifecycle()
    val liveRoomsState by viewModel.liveRoomsState.collectAsStateWithLifecycle()
    val currentLiveRoom by viewModel.currentLiveRoom.collectAsStateWithLifecycle()
    val currentLiveParticipants by viewModel.currentLiveParticipants.collectAsStateWithLifecycle()
    val offlineMode by viewModel.offlineMode.collectAsStateWithLifecycle()
    val statusMessage by viewModel.statusMessage.collectAsStateWithLifecycle()
    val lastQuizResult by viewModel.lastQuizResult.collectAsStateWithLifecycle()

    var currentTab by remember { mutableStateOf(AppTab.PLAY) }
    var portalInitialSubTab by remember { mutableIntStateOf(0) }
    var activeQuizModule by remember { mutableStateOf<LearningModule?>(null) }

    val snackbarHostState = remember { SnackbarHostState() }

    LaunchedEffect(activeLearner?.id) {
        activeLearner?.id?.let { userViewModel.selectProfile(it) }
    }

    LaunchedEffect(statusMessage) {
        val msg = statusMessage
        if (!msg.isNullOrBlank()) {
            snackbarHostState.showSnackbar(msg)
            viewModel.clearStatusMessage()
        }
    }

    LaunchedEffect(userProfileUiState.errorMessage) {
        val err = userProfileUiState.errorMessage
        if (!err.isNullOrBlank()) {
            snackbarHostState.showSnackbar(err)
            userViewModel.clearErrorMessage()
        }
    }

    // Full-screen interactive Quiz Game mode
    val playingModule = activeQuizModule
    if (playingModule != null) {
        QuizPlayScreen(
            module = playingModule,
            resultSummary = lastQuizResult,
            onFinishQuiz = { correct, total, comboBonus, durationSec ->
                viewModel.completeQuiz(playingModule, correct, total, comboBonus, durationSec)
            },
            onExit = {
                activeQuizModule = null
                viewModel.clearQuizResult()
            }
        )
        return
    }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val useNavigationRail = maxWidth >= 600.dp

        Scaffold(
            snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
            contentWindowInsets = WindowInsets.safeDrawing,
            containerColor = MaterialTheme.colorScheme.background,
            bottomBar = {
                if (!useNavigationRail) {
                    NavigationBar {
                        AppTab.entries.forEach { tab ->
                            val selected = currentTab == tab
                            NavigationBarItem(
                                selected = selected,
                                onClick = { currentTab = tab },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                        contentDescription = stringResource(tab.titleRes)
                                    )
                                },
                                label = { Text(stringResource(tab.titleRes), maxLines = 1) },
                                modifier = Modifier.testTag(tab.tag)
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
                if (useNavigationRail) {
                    NavigationRail {
                        AppTab.entries.forEach { tab ->
                            val selected = currentTab == tab
                            NavigationRailItem(
                                selected = selected,
                                onClick = { currentTab = tab },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                        contentDescription = stringResource(tab.titleRes)
                                    )
                                },
                                label = { Text(stringResource(tab.titleRes)) },
                                modifier = Modifier.testTag(tab.tag)
                            )
                        }
                    }
                }

                Box(
                    modifier = Modifier.fillMaxSize(),
                    contentAlignment = Alignment.TopCenter
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .widthIn(max = 760.dp)
                    ) {
                        when (currentTab) {
                            AppTab.PLAY -> HomeLearnScreen(
                                activeLearner = activeLearner,
                                allLearners = allLearners,
                                offlineMode = offlineMode,
                                weeklyGoalStars = userAccount?.weeklyGoalStars ?: 300,
                                onSelectLearner = viewModel::selectLearner,
                                onToggleOfflineMode = viewModel::toggleOfflineMode,
                                onStartModule = { mod ->
                                    viewModel.clearQuizResult()
                                    activeQuizModule = mod
                                },
                                onOpenAvatarStudio = {
                                    portalInitialSubTab = 0
                                    currentTab = AppTab.PORTAL
                                },
                                onOpenLiveArena = {
                                    currentTab = AppTab.LIVE
                                }
                            )

                            AppTab.LIVE -> LiveArenaScreen(
                                currentUserId = viewModel.currentUserId,
                                roomsState = liveRoomsState,
                                activeRoom = currentLiveRoom,
                                participants = currentLiveParticipants,
                                offlineMode = offlineMode,
                                onCreateRoom = viewModel::createLiveGameRoom,
                                onJoinRoom = viewModel::joinLiveGameRoom,
                                onLeaveRoom = viewModel::leaveLiveGameRoom,
                                onAdvanceRoom = viewModel::advanceLiveRoom,
                                onSubmitAnswer = viewModel::submitLiveRoomAnswer
                            )

                            AppTab.RANK -> LeaderboardAndBadgesScreen(
                                activeLearner = activeLearner,
                                leaderboardState = leaderboardState
                            )

                            AppTab.COMMUNITY -> CommunityScreen(
                                currentUserId = viewModel.currentUserId,
                                communityState = communityState,
                                offlineMode = offlineMode,
                                onCreatePost = viewModel::publishCommunityPost,
                                onAppreciatePost = viewModel::likeCommunityPost,
                                onDeletePost = viewModel::removeCommunityPost
                            )

                            AppTab.PORTAL -> PortalScreen(
                                currentUserId = viewModel.currentUserId,
                                userAccount = userAccount,
                                activeLearner = activeLearner,
                                characterCustomization = userProfileUiState.characterCustomization,
                                allLearners = allLearners,
                                attempts = quizAttempts,
                                classroomsState = classroomsState,
                                selectedTeacherClassCode = selectedTeacherClassCode,
                                teacherClassProgress = teacherClassProgress,
                                offlineMode = offlineMode,
                                initialTab = portalInitialSubTab,
                                onSelectLearner = { learnerId ->
                                    userViewModel.selectProfile(learnerId)
                                    viewModel.selectLearner(learnerId)
                                },
                                onAddFamilyMember = viewModel::addFamilyMember,
                                onSaveAvatar = { species, color, accessory, frame ->
                                    userViewModel.updateCharacterCustomization(species, color, accessory, frame)
                                    viewModel.saveAvatarCustomization(species, color, accessory, frame)
                                },
                                onUpdateReminder = viewModel::updateReminderSettings,
                                onUpdateWeeklyGoal = viewModel::updateWeeklyGoal,
                                onSendPraiseSticker = viewModel::sendPraiseSticker,
                                onCreateClassroom = viewModel::createSchoolClassroom,
                                onSelectTeacherClass = viewModel::selectTeacherClassroom,
                                onJoinClassroom = viewModel::joinSchoolClassroom,
                                onLaunchClassLiveQuiz = { modId ->
                                    viewModel.createLiveGameRoom(modId)
                                    currentTab = AppTab.LIVE
                                },
                                onToggleOfflineMode = viewModel::toggleOfflineMode,
                                onSyncNow = viewModel::syncOfflineNow,
                                onSignOut = {
                                    signOutFromGoogle(credentialManager, scope)
                                }
                            )
                        }
                    }
                }
            }
        }
    }
}
