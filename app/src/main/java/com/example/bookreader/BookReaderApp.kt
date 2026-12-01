package com.example.bookreader

import android.app.Application
import com.example.bookreader.di.AppContainer

class BookReaderApp : Application() {
    lateinit var container: AppContainer
        private set

    override fun onCreate() {
        super.onCreate()
        container = AppContainer(this)
    }
}
