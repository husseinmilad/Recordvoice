package com.recordvoice.app.core.di

import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.staticCompositionLocalOf

/** Provides the [AppContainer] to Compose trees without prop drilling. */
val LocalAppContainer = staticCompositionLocalOf<AppContainer> {
    error("AppContainer is not provided")
}

@Composable
fun ProvideAppContainer(container: AppContainer, content: @Composable () -> Unit) {
    CompositionLocalProvider(LocalAppContainer provides container, content = content)
}
