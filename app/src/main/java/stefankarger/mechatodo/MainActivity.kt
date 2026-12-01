package stefankarger.mechatodo

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import stefankarger.mechatodo.ui.MechaTodoApp
import stefankarger.mechatodo.ui.theme.MechaTodoTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        // Before super.onCreate. No keep-on-screen condition: slow storage shows the Opening screen.
        installSplashScreen()
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            MechaTodoTheme {
                MechaTodoApp()
            }
        }
    }
}
