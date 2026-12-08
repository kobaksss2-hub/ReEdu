package com.example.di

import android.content.Context
import com.example.ai.StudyAiService
import com.example.audio.FocusSoundSynthesizer
import com.example.data.local.AppPreferencesManager
import com.example.data.local.StudyDatabase
import com.example.data.local.StudyRepository

class StudyAppContainer(context: Context) {
    private val appContext = context.applicationContext
    private val database by lazy { StudyDatabase.getInstance(appContext) }
    private val preferencesManager by lazy { AppPreferencesManager(appContext) }

    val repository: StudyRepository by lazy {
        StudyRepository(database, preferencesManager)
    }

    val aiService: StudyAiService by lazy {
        StudyAiService()
    }

    val soundSynthesizer: FocusSoundSynthesizer by lazy {
        FocusSoundSynthesizer()
    }
}
