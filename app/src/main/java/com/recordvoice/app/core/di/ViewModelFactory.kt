package com.recordvoice.app.core.di

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory

/** Creates ViewModels using the AppContainer provided by the current Compose tree. */
@Composable
inline fun <reified VM : ViewModel> appViewModelFactory(
    crossinline create: (AppContainer) -> VM
): ViewModelProvider.Factory {
    val container = LocalAppContainer.current
    return remember(container) {
        viewModelFactory {
            initializer { create(container) }
        }
    }
}
