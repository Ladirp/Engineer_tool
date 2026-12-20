package cz.ohybacka

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.lifecycle.viewmodel.compose.viewModel
import cz.ohybacka.ui.App
import cz.ohybacka.ui.MainViewModel
import cz.ohybacka.ui.OhybackaTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        // hlavička je vždy tmavá, proto světlé ikony ve stavovém řádku
        enableEdgeToEdge(statusBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT))
        setContent {
            val vm: MainViewModel = viewModel()
            OhybackaTheme(vm.themeMode) { App(vm) }
        }
    }
}
