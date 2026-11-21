package com.ironmind.shayed.app.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.ironmind.shayed.app.data.local.datastore.UserPreferencesDataStore
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class ActionsViewModel @Inject constructor(
    private val userPreferencesDataStore: UserPreferencesDataStore
) : ViewModel() {

    val activeQuickActions: StateFlow<List<String>> = userPreferencesDataStore.homeQuickActions
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = UserPreferencesDataStore.DEFAULT_QUICK_ACTIONS
        )

    fun toggleAction(actionId: String, enable: Boolean) {
        viewModelScope.launch {
            val current = activeQuickActions.value.toMutableList()
            if (enable) {
                if (!current.contains(actionId)) {
                    current.add(actionId)
                }
            } else {
                current.remove(actionId)
            }
            userPreferencesDataStore.saveHomeQuickActions(current)
        }
    }

    fun moveActionUp(actionId: String) {
        viewModelScope.launch {
            val current = activeQuickActions.value.toMutableList()
            val index = current.indexOf(actionId)
            if (index > 0) {
                val item = current.removeAt(index)
                current.add(index - 1, item)
                userPreferencesDataStore.saveHomeQuickActions(current)
            }
        }
    }

    fun moveActionDown(actionId: String) {
        viewModelScope.launch {
            val current = activeQuickActions.value.toMutableList()
            val index = current.indexOf(actionId)
            if (index != -1 && index < current.size - 1) {
                val item = current.removeAt(index)
                current.add(index + 1, item)
                userPreferencesDataStore.saveHomeQuickActions(current)
            }
        }
    }

    fun resetToDefault() {
        viewModelScope.launch {
            userPreferencesDataStore.saveHomeQuickActions(UserPreferencesDataStore.DEFAULT_QUICK_ACTIONS)
        }
    }
}
