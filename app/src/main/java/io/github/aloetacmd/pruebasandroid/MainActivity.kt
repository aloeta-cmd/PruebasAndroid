package io.github.aloetacmd.pruebasandroid

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import io.github.aloetacmd.pruebasandroid.ui.PantallaHabitos
import io.github.aloetacmd.pruebasandroid.ui.TemaHabitos

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            TemaHabitos {
                PantallaHabitos()
            }
        }
    }
}
