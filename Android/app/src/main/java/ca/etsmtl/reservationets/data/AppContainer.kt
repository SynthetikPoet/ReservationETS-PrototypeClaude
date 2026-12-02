package ca.etsmtl.reservationets.data

import ca.etsmtl.reservationets.domain.time.SimulatedClock

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.preferencesDataStore
import java.time.LocalDateTime
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob

private val Context.userDataStore: DataStore<Preferences> by preferencesDataStore(name = "reservation_ets_user")

/**
 * Responsibility: container of the Dependency Injection pattern (manual, no library): create the app's
 * single repositories once and hand them to the ViewModels through their constructors.
 *
 * Not a Singleton on purpose: the Application owns the only instance and passes it down, so tests can
 * build their own (Dependency Injection is not in the refactoring.guru catalog).
 * @param context The application context.
 */
class AppContainer(context: Context) {
    private val applicationScope = CoroutineScope(SupervisorJob() + Dispatchers.Default)

    /** Live campus data. */
    val campusRepository: LiveCampusRepository

    /** Favorites and reservations. */
    val userRepository: UserRepository = UserRepository(context.userDataStore)

    /** Home-screen filters, shared with the building and floor screens. */
    val filterRepository: FilterRepository

    init {
        val text = context.assets.open(CAMPUS_FILE).bufferedReader(Charsets.UTF_8).use { it.readText() }
        val campus = CampusJson.parseCampus(text)
        campusRepository = LiveCampusRepository(campus, SimulatedClock { LocalDateTime.now() }, applicationScope)
        filterRepository = FilterRepository(campus.rules.defaultTeamSize)
    }

    private companion object {
        const val CAMPUS_FILE = "campus.json"
    }
}
