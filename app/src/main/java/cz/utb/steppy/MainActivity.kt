package cz.utb.steppy

import android.graphics.Color
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import cz.utb.steppy.ui.SteppyApp
import cz.utb.steppy.ui.theme.SteppyTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        // Must be called before super.onCreate() to switch to the post-splash theme
        installSplashScreen()
        super.onCreate(savedInstanceState)
        // The app has only a light theme, so system bars must not follow the system dark mode
        val lightBars = SystemBarStyle.light(Color.TRANSPARENT, Color.TRANSPARENT)
        enableEdgeToEdge(statusBarStyle = lightBars, navigationBarStyle = lightBars)
        setContent {
            SteppyTheme {
                SteppyApp()
            }
        }
    }
}
