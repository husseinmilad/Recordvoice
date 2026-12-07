package com.recordvoice.app.core.di

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory

/**
 * Creates a [ViewModelProvider.Factory] that builds view models with the
 * app container as a constructor dependency.
 */
inline fun <reified VM : ViewModel> appViewModelFactory(
    crossinline create: (AppContainer) -> VM
): ViewModelProvider.Factory = viewModelFactory {
    initializer {
        val container = this[LocalAppContainer]
            ?: error("AppContainer is not provided to appViewModelFactory")
        create(container)
    }
}
