package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.lifecycle.ViewModelProvider
import com.example.ai.configureAppCheck
import com.example.di.StudyAppContainer
import com.example.ui.screens.StudyPulseRoot
import com.example.ui.viewmodel.AnalyticsViewModel
import com.example.ui.viewmodel.DashboardViewModel
import com.example.ui.viewmodel.FocusViewModel
import com.example.ui.viewmodel.StudioViewModel
import com.example.ui.viewmodel.StudyViewModelFactory
import com.example.ui.viewmodel.TutorViewModel

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // STEP 1: Configure Firebase App Check with launch intent before any UI or ViewModels
        configureAppCheck(this, intent)

        enableEdgeToEdge()

        val container = StudyAppContainer(applicationContext)
        val factory = StudyViewModelFactory(container)
        val provider = ViewModelProvider(this, factory)

        val dashboardViewModel = provider[DashboardViewModel::class.java]
        val studioViewModel = provider[StudioViewModel::class.java]
        val tutorViewModel = provider[TutorViewModel::class.java]
        val focusViewModel = provider[FocusViewModel::class.java]
        val analyticsViewModel = provider[AnalyticsViewModel::class.java]

        setContent {
            StudyPulseRoot(
                dashboardViewModel = dashboardViewModel,
                studioViewModel = studioViewModel,
                tutorViewModel = tutorViewModel,
                focusViewModel = focusViewModel,
                analyticsViewModel = analyticsViewModel
            )
        }
    }
}
