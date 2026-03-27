package com.alsaeeddev.expensetracker.ui.dashboard

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.alsaeeddev.expensetracker.data.Expense
import com.alsaeeddev.expensetracker.data.ExpenseRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.util.Calendar

class ExpenseViewModel(private val expenseRepository: ExpenseRepository) : ViewModel() {

    init {
        // Trigger an initial fetch when the dashboard mounts
        expenseRepository.enqueueSyncWork()
    }

    private val _filterState = MutableStateFlow<FilterState>(FilterState.All)
    val filterState: StateFlow<FilterState> = _filterState

    val dashboardUiState: StateFlow<DashboardUiState> =
        combine(expenseRepository.getAllExpensesStream(), _filterState) { expenses, filter ->
            val filteredExpenses = when (filter) {
                is FilterState.All -> expenses
                is FilterState.Monthly -> {
                    expenses.filter { expense ->
                        val cal = Calendar.getInstance().apply { timeInMillis = expense.timestamp }
                        cal.get(Calendar.MONTH) == filter.month && cal.get(Calendar.YEAR) == filter.year
                    }
                }
                is FilterState.DateRange -> {
                    expenses.filter { it.timestamp in filter.startDate..filter.endDate }

                }
            }

            val totalIncome = filteredExpenses.filter { it.category.lowercase() == "income" }.sumOf { it.amount }
            val totalExpense = filteredExpenses.filter { it.category.lowercase() != "income" }.sumOf { it.amount }
            
            DashboardUiState(
                expenses = filteredExpenses,
                totalIncome = totalIncome,
                totalExpense = totalExpense,
                totalBalance = totalIncome - totalExpense
            )
        }.combine(expenseRepository.getIsSyncingStream()) { state, isSyncing ->
            state.copy(isSyncing = isSyncing)
        }.stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(TIMEOUT_MILLIS),
            initialValue = DashboardUiState()
        )

    var expenseDetails by mutableStateOf(ExpenseDetails())
        private set

    // Multi-selection state
    var selectedExpenseIds by mutableStateOf<Set<Int>>(emptySet())
        private set

    fun toggleSelection(expenseId: Int) {
        selectedExpenseIds = if (selectedExpenseIds.contains(expenseId)) {
            selectedExpenseIds - expenseId
        } else {
            selectedExpenseIds + expenseId
        }
    }

    fun selectAll() {
        selectedExpenseIds = dashboardUiState.value.expenses.map { it.id }.toSet()
    }

    fun clearSelection() {
        selectedExpenseIds = emptySet()
    }

    fun deleteSelectedExpenses() {
        viewModelScope.launch {
            val expensesToDelete = dashboardUiState.value.expenses.filter { it.id in selectedExpenseIds }
            expenseRepository.deleteExpenses(expensesToDelete)
            clearSelection()
        }
    }

    fun updateUiState(details: ExpenseDetails) {
        expenseDetails = details.copy(actionEnabled = validateInput(details))
    }

    fun setFilter(filter: FilterState) {
        _filterState.value = filter
    }

    suspend fun saveExpense() {
        if (validateInput()) {
            val expense = expenseDetails.toExpense()
            if (expense.id == 0) {
                expenseRepository.insertExpense(expense)
            } else {
                expenseRepository.updateExpense(expense)
            }
            resetExpenseDetails()
        }
    }

    fun deleteExpense(expense: Expense) {
        viewModelScope.launch {
            expenseRepository.deleteExpense(expense)
        }
    }

    fun setExpenseForEditing(expense: Expense) {
        expenseDetails = expense.toExpenseDetails().copy(actionEnabled = true)
    }

    private fun validateInput(uiState: ExpenseDetails = expenseDetails): Boolean {
        return with(uiState) {
            amount.isNotBlank() && amount.toDoubleOrNull() != null && description.isNotBlank() && category.isNotBlank()
        }
    }

    fun resetExpenseDetails() {
        expenseDetails = ExpenseDetails()
    }

    companion object {
        private const val TIMEOUT_MILLIS = 5_000L
    }
}

sealed class FilterState {
    object All : FilterState()
    data class Monthly(val month: Int, val year: Int) : FilterState()
    data class DateRange(val startDate: Long, val endDate: Long) : FilterState()
}

data class DashboardUiState(
    val expenses: List<Expense> = emptyList(),
    val totalIncome: Double = 0.0,
    val totalExpense: Double = 0.0,
    val totalBalance: Double = 0.0,
    val totalSpent: Double = totalBalance,
    val isSyncing: Boolean = false
)

data class ExpenseDetails(
    val id: Int = 0,
    val amount: String = "",
    val description: String = "",
    val category: String = "Food",
    val timestamp: Long = System.currentTimeMillis(),
    val actionEnabled: Boolean = false,
    // Sync fields — preserved on edit, invisible to the user
    val firestoreId: String = "",
    val lastUpdated: Long = System.currentTimeMillis()
)

fun ExpenseDetails.toExpense(): Expense = Expense(
    id = id,
    amount = amount.toDoubleOrNull() ?: 0.0,
    description = description,
    category = category,
    timestamp = timestamp,
    firestoreId = firestoreId,
    lastUpdated = lastUpdated
)

fun Expense.toExpenseDetails(): ExpenseDetails = ExpenseDetails(
    id = id,
    amount = amount.toString(),
    description = description,
    category = category,
    timestamp = timestamp,
    firestoreId = firestoreId,
    lastUpdated = lastUpdated
)
