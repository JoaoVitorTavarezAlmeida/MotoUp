package com.example.motoup.viewmodel

import android.app.Application
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.AndroidViewModel
import com.example.motoup.model.AppPreferences
import com.example.motoup.repository.PreferencesRepository

class PreferencesViewModel(application: Application) : AndroidViewModel(application) {
    private val repository = PreferencesRepository(application)

    var preferences by mutableStateOf(repository.getPreferences())
        private set

    fun savePreferences(updated: AppPreferences) {
        repository.savePreferences(updated)
        preferences = repository.getPreferences()
    }
}
