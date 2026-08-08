package com.devansh.cadence.ui.meals

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.devansh.cadence.data.CadenceRepository
import com.devansh.cadence.data.FoodItem
import com.devansh.cadence.data.MealWithItems
import com.devansh.cadence.data.Supplement
import com.devansh.cadence.data.SupplementIntake
import com.devansh.cadence.data.TemplateWithItems
import com.devansh.cadence.util.todayString
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class MealsViewModel(private val repository: CadenceRepository) : ViewModel() {

    private val date = todayString()

    val templates: StateFlow<List<TemplateWithItems>> = repository.mealTemplates
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val loggedMeals: StateFlow<List<MealWithItems>> = repository.mealsForDate(date)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val supplements: StateFlow<List<Supplement>> = repository.supplements
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val intakes: StateFlow<List<SupplementIntake>> = repository.intakesForDate(date)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    fun logMeal(
        templateId: Long,
        name: String,
        orderIndex: Int,
        entries: List<Pair<FoodItem, Double>>,
    ) {
        viewModelScope.launch {
            repository.logMeal(date, templateId, name, orderIndex, entries)
        }
    }

    fun unlogMeal(templateId: Long) {
        val log = loggedMeals.value.firstOrNull { it.log.templateId == templateId } ?: return
        viewModelScope.launch { repository.deleteMealLog(log.log) }
    }

    fun toggleSupplement(supplementId: Long, taken: Boolean) {
        viewModelScope.launch { repository.setSupplementTaken(date, supplementId, taken) }
    }
}
