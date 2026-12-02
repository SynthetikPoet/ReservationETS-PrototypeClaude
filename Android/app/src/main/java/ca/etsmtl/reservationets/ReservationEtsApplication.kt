package ca.etsmtl.reservationets

import ca.etsmtl.reservationets.data.AppContainer

import android.app.Application

/**
 * Responsibility: own the app container, created once per process.
 */
class ReservationEtsApplication : Application() {
    /** The repositories shared by every screen. */
    lateinit var container: AppContainer
        private set

    override fun onCreate() {
        super.onCreate()
        container = AppContainer(this)
    }
}
