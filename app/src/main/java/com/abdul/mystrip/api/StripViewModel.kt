package com.abdul.mystrip.api

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.abdul.mystrip.backend.StripProject
import com.abdul.mystrip.backend.StripProjectRepository
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class StripViewModel(private val repository: StripProjectRepository) : ViewModel() {
    // State for save activated edit project
    var selectedProjectToEdit by mutableStateOf<StripProject?>(null)
        private set
    // Function for set project
    fun setEditingProject(project: StripProject?) {
        selectedProjectToEdit = project
    }
    // 1. DATA PROJECT (StateFlow)
    // Change "Water Flow" (Flow) from room to "Water Bucket" (StateFlow)
    val allProjects: StateFlow<List<StripProject>> = repository.allProjects
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000), // Battery saving while it's minimized screen
            initialValue = emptyList()
        )
    // 2. SAVE FUNCTION
    // viewModelScope make sure the auto save process will not run if the apps is closed
    fun insert(project: StripProject) {
        viewModelScope.launch {
            repository.insert(project)
        }
    }
    // 3. DELETE FUNCTION
    fun delete(project: StripProject) {
        viewModelScope.launch {
            repository.delete(project)
        }
    }

    // 4. UPDATE FUNCTION
    fun update(project: StripProject) = viewModelScope.launch {
        repository.update(project)
    }

    // ======= FACTORY FOR VIEW MODEL =========
    // Because viewModel need Repository for alive
    class StripViewModelFactory(private val repository: StripProjectRepository) : ViewModelProvider.Factory {
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            if (modelClass.isAssignableFrom(StripViewModel::class.java)) {
                @Suppress("UNCHECKED_CAST")
                return StripViewModel(repository) as T
            }
            throw IllegalArgumentException("Unknown ViewModel class")
        }
    }
}