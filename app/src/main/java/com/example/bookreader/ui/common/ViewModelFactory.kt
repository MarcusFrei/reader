package com.example.bookreader.ui.common

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider

/** Фабрика ViewModel с зависимостями: `viewModel(factory = VMFactory { MyViewModel(dep1, dep2) })`. */
class VMFactory<T : ViewModel>(private val make: () -> T) : ViewModelProvider.Factory {
    @Suppress("UNCHECKED_CAST")
    override fun <V : ViewModel> create(modelClass: Class<V>): V = make() as V
}
