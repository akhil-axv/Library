package com.example

import android.app.Application
import com.example.data.local.FolioDatabase
import com.example.data.repository.LibraryRepository
import com.example.data.repository.PreferencesRepository
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

class FolioApplication : Application() {
    private val applicationScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    val database: FolioDatabase by lazy { FolioDatabase.getInstance(this) }
    val libraryRepository: LibraryRepository by lazy {
        LibraryRepository(applicationContext, database.libraryDao())
    }
    val preferencesRepository: PreferencesRepository by lazy {
        PreferencesRepository(applicationContext)
    }

    override fun onCreate() {
        super.onCreate()
        applicationScope.launch {
            libraryRepository.ensureSeeded()
        }
    }
}
