package com.alsaeeddev.expensetracker.ui

import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory
import androidx.lifecycle.viewmodel.CreationExtras
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.alsaeeddev.expensetracker.ExpenseApplication
import com.alsaeeddev.expensetracker.ui.dashboard.ExpenseViewModel
import com.alsaeeddev.expensetracker.ui.login.LoginViewModel

object AppViewModelProvider {
    val Factory = viewModelFactory {
        initializer {
            ExpenseViewModel(expenseApplication().container.expenseRepository)
        }
        initializer {
            LoginViewModel(expenseApplication().container.authRepository)
        }
    }
}

fun CreationExtras.expenseApplication(): ExpenseApplication =
    (this[AndroidViewModelFactory.APPLICATION_KEY] as ExpenseApplication)
