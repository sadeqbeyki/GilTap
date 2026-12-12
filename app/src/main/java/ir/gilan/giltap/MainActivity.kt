package ir.gilan.giltap

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import ir.gilan.giltap.ui.GilTapAppRoot
import ir.gilan.giltap.ui.theme.GilTapTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            GilTapTheme {
                GilTapAppRoot()
            }
        }
    }
}
