package ir.roozaneh.app.ui.vm

import androidx.compose.runtime.Composable
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewmodel.compose.viewModel
import ir.roozaneh.app.core.AppContainer


class ContainerFactory(
    private val container: AppContainer,
    private val creator: (AppContainer) -> ViewModel
) : ViewModelProvider.Factory {
    @Suppress("UNCHECKED_CAST")
    override fun <T : ViewModel> create(modelClass: Class<T>): T = creator(container) as T
}

@Composable
inline fun <reified T : ViewModel> containerViewModel(
    container: AppContainer,
    key: String? = null,
    crossinline creator: (AppContainer) -> T
): T = viewModel(key = key, factory = ContainerFactory(container) { creator(it) })
