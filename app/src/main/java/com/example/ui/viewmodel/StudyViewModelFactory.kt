package com.example.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import com.example.di.StudyAppContainer

class StudyViewModelFactory(private val container: StudyAppContainer) : ViewModelProvider.Factory {
    @Suppress("UNCHECKED_CAST")
    override fun <T : ViewModel> create(modelClass: Class<T>): T {
        return when {
            modelClass.isAssignableFrom(DashboardViewModel::class.java) ->
                DashboardViewModel(container.repository, container.aiService) as T
            modelClass.isAssignableFrom(StudioViewModel::class.java) ->
                StudioViewModel(container.repository, container.aiService) as T
            modelClass.isAssignableFrom(TutorViewModel::class.java) ->
                TutorViewModel(container.repository, container.aiService) as T
            modelClass.isAssignableFrom(FocusViewModel::class.java) ->
                FocusViewModel(container.repository, container.soundSynthesizer) as T
            modelClass.isAssignableFrom(AnalyticsViewModel::class.java) ->
                AnalyticsViewModel(container.repository, container.aiService) as T
            else -> throw IllegalArgumentException("Unknown ViewModel class: ${modelClass.name}")
        }
    }
}
