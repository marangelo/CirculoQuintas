package app.endscom.quintas

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.wear.compose.material.MaterialTheme
import androidx.wear.compose.navigation.SwipeDismissableNavHost
import androidx.wear.compose.navigation.composable
import androidx.wear.compose.navigation.rememberSwipeDismissableNavController
import app.endscom.quintas.ui.CircleScreen
import app.endscom.quintas.ui.GeneralCircleScreen
import app.endscom.quintas.ui.MenuScreen
import app.endscom.quintas.ui.TunerScreen

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            MaterialTheme {
                // Deslizar de izquierda a derecha vuelve a la pantalla anterior; en el menú cierra la app
                val navController = rememberSwipeDismissableNavController()
                SwipeDismissableNavHost(navController = navController, startDestination = MENU) {
                    composable(MENU) {
                        MenuScreen(
                            onOpenCircle = { navController.navigate(CIRCLE) },
                            onOpenGeneral = { navController.navigate(GENERAL) },
                            onOpenTuner = { navController.navigate(TUNER) },
                        )
                    }
                    composable(CIRCLE) { CircleScreen() }
                    composable(GENERAL) { GeneralCircleScreen(onExit = { navController.popBackStack() }) }
                    composable(TUNER) { TunerScreen() }
                }
            }
        }
    }

    private companion object {
        const val MENU = "menu"
        const val CIRCLE = "circle"
        const val GENERAL = "general"
        const val TUNER = "tuner"
    }
}
