package com.toobeloong.trove

import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.lifecycle.viewmodel.compose.viewModel
import com.toobeloong.trove.ui.AppRoot
import com.toobeloong.trove.ui.AppViewModel
import com.toobeloong.trove.ui.theme.ThemeMode
import com.toobeloong.trove.ui.theme.WardrobeTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            window.isNavigationBarContrastEnforced = false
        }
        val prefs = getSharedPreferences("wardrobe_prefs", MODE_PRIVATE)
        setContent {
            var themeMode by remember {
                mutableStateOf(
                    ThemeMode.values().firstOrNull {
                        it.name == prefs.getString("theme_mode", null)
                    } ?: ThemeMode.SYSTEM
                )
            }
            WardrobeTheme(themeMode = themeMode) {
                val vm: AppViewModel = viewModel(
                    factory = AppViewModel.factory(application as WardrobeApplication)
                )
                AppRoot(
                    vm = vm,
                    themeMode = themeMode,
                    onThemeModeChange = { mode ->
                        themeMode = mode
                        prefs.edit().putString("theme_mode", mode.name).apply()
                    }
                )
            }
        }
    }
}
