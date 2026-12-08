package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AutoStories
import androidx.compose.material.icons.outlined.Dashboard
import androidx.compose.material.icons.outlined.Insights
import androidx.compose.material.icons.outlined.Psychology
import androidx.compose.material.icons.outlined.Timer
import androidx.compose.material.icons.rounded.AutoStories
import androidx.compose.material.icons.rounded.Dashboard
import androidx.compose.material.icons.rounded.Insights
import androidx.compose.material.icons.rounded.Psychology
import androidx.compose.material.icons.rounded.Timer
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
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.model.StudyTab
import com.example.ui.components.StudyPulseTopBar
import com.example.ui.theme.StudyPulseTheme
import com.example.ui.viewmodel.AnalyticsViewModel
import com.example.ui.viewmodel.DashboardViewModel
import com.example.ui.viewmodel.FocusViewModel
import com.example.ui.viewmodel.StudioViewModel
import com.example.ui.viewmodel.TutorViewModel
import kotlinx.coroutines.flow.merge

@Composable
fun StudyPulseRoot(
    dashboardViewModel: DashboardViewModel,
    studioViewModel: StudioViewModel,
    tutorViewModel: TutorViewModel,
    focusViewModel: FocusViewModel,
    analyticsViewModel: AnalyticsViewModel
) {
    val context = LocalContext.current
    val dashboardState by dashboardViewModel.uiState.collectAsStateWithLifecycle()
    val studioState by studioViewModel.uiState.collectAsStateWithLifecycle()
    val tutorState by tutorViewModel.uiState.collectAsStateWithLifecycle()
    val focusState by focusViewModel.uiState.collectAsStateWithLifecycle()
    val analyticsState by analyticsViewModel.uiState.collectAsStateWithLifecycle()

    var selectedTab by rememberSaveable { mutableStateOf(StudyTab.DASHBOARD) }
    val snackbarHostState = remember { SnackbarHostState() }

    // Return to Dashboard on system back press from secondary tabs
    BackHandler(enabled = selectedTab != StudyTab.DASHBOARD) {
        selectedTab = StudyTab.DASHBOARD
    }

    LaunchedEffect(Unit) {
        merge(
            dashboardViewModel.toastEvents,
            studioViewModel.toastEvents,
            tutorViewModel.toastEvents,
            focusViewModel.toastEvents,
            analyticsViewModel.toastEvents
        ).collect { msg ->
            snackbarHostState.showSnackbar(msg)
        }
    }

    StudyPulseTheme(darkTheme = dashboardState.isDarkMode) {
        BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
            val useRail = maxWidth >= 600.dp

            Scaffold(
                modifier = Modifier.fillMaxSize(),
                containerColor = MaterialTheme.colorScheme.background,
                contentWindowInsets = WindowInsets(0, 0, 0, 0),
                topBar = {
                    StudyPulseTopBar(
                        isDarkMode = dashboardState.isDarkMode,
                        onToggleTheme = dashboardViewModel::toggleTheme
                    )
                },
                snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
                bottomBar = {
                    if (!useRail) {
                        NavigationBar(
                            containerColor = MaterialTheme.colorScheme.surface,
                            modifier = Modifier.navigationBarsPadding()
                        ) {
                            StudyTab.entries.forEach { tab ->
                                val selected = selectedTab == tab
                                NavigationBarItem(
                                    selected = selected,
                                    onClick = { selectedTab = tab },
                                    icon = {
                                        Icon(
                                            imageVector = tabIcon(tab, selected),
                                            contentDescription = tab.label
                                        )
                                    },
                                    label = { Text(tab.label, maxLines = 1) },
                                    modifier = Modifier.testTag("nav_tab_${tab.name.lowercase()}")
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
                            containerColor = MaterialTheme.colorScheme.surface,
                            modifier = Modifier.fillMaxHeight()
                        ) {
                            StudyTab.entries.forEach { tab ->
                                val selected = selectedTab == tab
                                NavigationRailItem(
                                    selected = selected,
                                    onClick = { selectedTab = tab },
                                    icon = {
                                        Icon(
                                            imageVector = tabIcon(tab, selected),
                                            contentDescription = tab.label
                                        )
                                    },
                                    label = { Text(tab.label) },
                                    modifier = Modifier.testTag("nav_rail_${tab.name.lowercase()}")
                                )
                            }
                        }
                    }

                    Box(modifier = Modifier.weight(1f).fillMaxHeight()) {
                        when (selectedTab) {
                            StudyTab.DASHBOARD -> DashboardScreen(
                                uiState = dashboardState,
                                onSelectEnergy = dashboardViewModel::selectEnergyLevel,
                                onAddTask = dashboardViewModel::addTask,
                                onToggleTask = dashboardViewModel::toggleTaskCompleted,
                                onDeleteTask = dashboardViewModel::deleteTask,
                                onSortTasksAi = dashboardViewModel::sortTasksWithAi
                            )
                            StudyTab.STUDIO -> StudioScreen(
                                uiState = studioState,
                                onInputTextChange = studioViewModel::updateInputText,
                                onSelectSampleOop = studioViewModel::selectSampleOop,
                                onSelectSampleSriwijaya = studioViewModel::selectSampleSriwijaya,
                                onSelectImageUri = studioViewModel::setSelectedImage,
                                onGeneratePackage = { studioViewModel.generateStudyPackage(context) },
                                onSelectDeck = studioViewModel::selectDeck,
                                onSelectMode = studioViewModel::selectMode,
                                onToggleCardFlip = studioViewModel::toggleCardFlip,
                                onMoveCard = studioViewModel::moveCard,
                                onRateCard = studioViewModel::rateFlashcard,
                                onSelectQuizAnswer = studioViewModel::selectQuizAnswer,
                                onSubmitQuiz = studioViewModel::submitQuiz,
                                onResetQuiz = studioViewModel::resetQuiz,
                                onFeynmanInputChange = studioViewModel::updateFeynmanInput,
                                onEvaluateFeynman = studioViewModel::evaluateFeynman
                            )
                            StudyTab.TUTOR -> TutorScreen(
                                uiState = tutorState,
                                onInputTextChange = tutorViewModel::updateInputText,
                                onAttachImage = tutorViewModel::setAttachedImage,
                                onSendMessage = { tutorViewModel.sendMessage(context) },
                                onQuickPrompt = { prompt -> tutorViewModel.applyQuickPrompt(prompt, context) },
                                onResetSession = tutorViewModel::resetSession
                            )
                            StudyTab.FOKUS -> FocusScreen(
                                uiState = focusState,
                                onSelectSubject = focusViewModel::selectSubject,
                                onSelectPreset = focusViewModel::selectPreset,
                                onSetCustomDurations = focusViewModel::setCustomDurations,
                                onToggleStartPause = focusViewModel::toggleStartPause,
                                onResetTimer = focusViewModel::resetTimer,
                                onCompleteEarly = focusViewModel::completeSessionEarlyForDemo,
                                onSelectNoise = focusViewModel::setNoiseType,
                                onVolumeChange = focusViewModel::setVolume,
                                onParkingInputChange = focusViewModel::updateParkingInput,
                                onAddParkingItem = focusViewModel::addParkingItem,
                                onConvertParkingToTask = focusViewModel::convertParkingToTask,
                                onDeleteParkingItem = focusViewModel::deleteParkingItem
                            )
                            StudyTab.ANALITIK -> AnalyticsScreen(
                                uiState = analyticsState,
                                onGenerateEvaluation = analyticsViewModel::generateWeeklyEvaluation
                            )
                        }
                    }
                }
            }
        }
    }
}

private fun tabIcon(tab: StudyTab, selected: Boolean) = when (tab) {
    StudyTab.DASHBOARD -> if (selected) Icons.Rounded.Dashboard else Icons.Outlined.Dashboard
    StudyTab.STUDIO -> if (selected) Icons.Rounded.AutoStories else Icons.Outlined.AutoStories
    StudyTab.TUTOR -> if (selected) Icons.Rounded.Psychology else Icons.Outlined.Psychology
    StudyTab.FOKUS -> if (selected) Icons.Rounded.Timer else Icons.Outlined.Timer
    StudyTab.ANALITIK -> if (selected) Icons.Rounded.Insights else Icons.Outlined.Insights
}
