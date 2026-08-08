package com.devansh.cadence.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.compose.runtime.Composable

/** Manual, no-DI-framework ViewModel factory: wraps a plain creator lambda. */
class SimpleViewModelFactory<VM : ViewModel>(private val creator: () -> VM) : ViewModelProvider.Factory {
    @Suppress("UNCHECKED_CAST")
    override fun <T : ViewModel> create(modelClass: Class<T>): T = creator() as T
}

@Composable
inline fun <reified VM : ViewModel> simpleViewModel(noinline creator: () -> VM): VM =
    viewModel(factory = SimpleViewModelFactory(creator))
