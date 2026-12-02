package ca.etsmtl.reservationets

import ca.etsmtl.reservationets.ui.navigation.ReservationEtsApp
import ca.etsmtl.reservationets.ui.theme.ReservationEtsTheme

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge

/**
 * Responsibility: the single activity; it only hosts the Compose app.
 */
class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        val container = (application as ReservationEtsApplication).container
        setContent {
            ReservationEtsTheme {
                ReservationEtsApp(container)
            }
        }
    }
}
