package app.obol.di

import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.room.Room
import app.obol.data.changelog.ChangelogLoader
import app.obol.data.local.db.ObolDatabase
import app.obol.data.local.prefs.UserPreferencesRepositoryImpl
import app.obol.data.portability.DataPortabilityManager
import app.obol.data.repository.ObolRepositoryImpl
import app.obol.domain.repository.ObolRepository
import app.obol.domain.repository.PreferencesRepository

class AppContainer(context: Context) {

    private val appContext = context.applicationContext

    val database: ObolDatabase by lazy {
        Room.databaseBuilder(
            appContext,
            ObolDatabase::class.java,
            "obol_budget.db"
        ).addMigrations(ObolDatabase.MIGRATION_1_2)
            .build()
    }

    val repository: ObolRepository by lazy {
        ObolRepositoryImpl(database)
    }

    val preferencesRepository: PreferencesRepository by lazy {
        UserPreferencesRepositoryImpl(appContext)
    }

    val changelogLoader: ChangelogLoader by lazy {
        ChangelogLoader(appContext)
    }

    val dataPortabilityManager: DataPortabilityManager by lazy {
        DataPortabilityManager(
            context = appContext,
            repository = repository,
            preferencesRepository = preferencesRepository
        )
    }
}

inline fun <reified VM : ViewModel> obolViewModelFactory(
    crossinline creator: () -> VM
): ViewModelProvider.Factory {
    return object : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            if (modelClass.isAssignableFrom(VM::class.java)) {
                return creator() as T
            }
            throw IllegalArgumentException("Unknown ViewModel class: ${modelClass.name}")
        }
    }
}
