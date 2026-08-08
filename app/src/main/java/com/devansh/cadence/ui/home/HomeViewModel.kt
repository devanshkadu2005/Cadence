package com.devansh.cadence.ui.home

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.devansh.cadence.data.CadenceRepository
import com.devansh.cadence.data.HomeData
import com.devansh.cadence.data.HomeWidgetConfig
import com.devansh.cadence.data.UserProfile
import com.devansh.cadence.util.currentMonthPrefix
import com.devansh.cadence.util.todayString
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class HomeViewModel(private val repository: CadenceRepository) : ViewModel() {

    private val today = todayString()

    val data: StateFlow<HomeData> = repository.homeData(today, currentMonthPrefix())
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), HomeData())

    val widgets: StateFlow<List<HomeWidgetConfig>> = repository.homeWidgets
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val profile: StateFlow<UserProfile?> = repository.profile
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), null)

    fun toggleSupplement(id: Long, taken: Boolean) {
        viewModelScope.launch { repository.setSupplementTaken(today, id, taken) }
    }

    fun setVisible(config: HomeWidgetConfig, visible: Boolean) {
        viewModelScope.launch { repository.setWidgetVisible(config, visible) }
    }

    fun setSpan(config: HomeWidgetConfig, full: Boolean) {
        viewModelScope.launch { repository.setWidgetSpan(config, full) }
    }

    /** Moves a widget by one position; simpler and steadier than free dragging. */
    fun move(config: HomeWidgetConfig, up: Boolean) {
        val current = widgets.value.toMutableList()
        val index = current.indexOfFirst { it.id == config.id }
        if (index < 0) return
        val target = if (up) index - 1 else index + 1
        if (target !in current.indices) return
        current[index] = current[target].also { current[target] = current[index] }
        viewModelScope.launch { repository.reorderWidgets(current) }
    }

    fun resetLayout() {
        viewModelScope.launch { repository.resetWidgetLayout() }
    }
}
