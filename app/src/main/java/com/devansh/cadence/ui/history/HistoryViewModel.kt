package com.devansh.cadence.ui.history

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.devansh.cadence.data.CadenceRepository
import com.devansh.cadence.data.DayRecord
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn

class HistoryViewModel(repository: CadenceRepository) : ViewModel() {
    val days: StateFlow<List<DayRecord>> = repository.history()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())
}
