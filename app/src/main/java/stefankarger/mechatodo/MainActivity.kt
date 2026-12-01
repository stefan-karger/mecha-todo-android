package stefankarger.mechatodo

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import stefankarger.mechatodo.ui.MechaTodoApp
import stefankarger.mechatodo.ui.theme.MechaTodoTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            MechaTodoTheme {
                MechaTodoApp()
            }
        }
    }
}
