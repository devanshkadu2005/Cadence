package com.devansh.cadence.ui.budget

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.devansh.cadence.data.CadenceRepository
import com.devansh.cadence.data.ExpenseEntry
import com.devansh.cadence.util.currentMonthPrefix
import com.devansh.cadence.util.todayString
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class BudgetViewModel(private val repository: CadenceRepository) : ViewModel() {

    private val date = todayString()

    val expensesToday: StateFlow<List<ExpenseEntry>> = repository.expensesForDate(date)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val expensesMonth: StateFlow<List<ExpenseEntry>> = repository.expensesForMonth(currentMonthPrefix())
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    fun addExpense(description: String, amount: Double) {
        if (amount <= 0.0) return
        viewModelScope.launch {
            repository.addExpense(date, description.ifBlank { "Expense" }, amount)
        }
    }

    fun deleteExpense(entry: ExpenseEntry) {
        viewModelScope.launch { repository.deleteExpense(entry) }
    }
}
