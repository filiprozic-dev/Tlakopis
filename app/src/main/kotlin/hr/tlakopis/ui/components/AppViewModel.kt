package hr.tlakopis.ui.components

import androidx.compose.runtime.Composable
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import hr.tlakopis.TlakopisApp

/** Kreira ViewModel s pristupom aplikacijskim repozitorijima. */
@Composable
inline fun <reified VM : ViewModel> appViewModel(crossinline create: (TlakopisApp) -> VM): VM {
    val app = LocalContext.current.applicationContext as TlakopisApp
    return viewModel(factory = viewModelFactory { initializer { create(app) } })
}
