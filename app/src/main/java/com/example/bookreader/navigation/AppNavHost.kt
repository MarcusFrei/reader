package com.example.bookreader.navigation

import androidx.compose.runtime.Composable
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.example.bookreader.di.AppContainer
import com.example.bookreader.ui.library.LibraryScreen
import com.example.bookreader.ui.reader.ReaderScreen

/** Маршруты приложения в одном месте. */
object Routes {
    const val LIBRARY = "library"
    const val ARG_BOOK_ID = "bookId"
    const val READER = "reader/{$ARG_BOOK_ID}"

    fun reader(bookId: Long) = "reader/$bookId"
}

@Composable
fun AppNavHost(container: AppContainer) {
    val nav = rememberNavController()
    NavHost(nav, startDestination = Routes.LIBRARY) {
        composable(Routes.LIBRARY) {
            LibraryScreen(container, onOpenBook = { id -> nav.navigate(Routes.reader(id)) })
        }
        composable(
            Routes.READER,
            arguments = listOf(navArgument(Routes.ARG_BOOK_ID) { type = NavType.LongType })
        ) { entry ->
            val bookId = entry.arguments?.getLong(Routes.ARG_BOOK_ID) ?: return@composable
            ReaderScreen(bookId, container, onClose = { nav.popBackStack() })
        }
    }
}
