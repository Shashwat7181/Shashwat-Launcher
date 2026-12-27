package com.example

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.ui.screens.LauncherRootScreen
import com.example.ui.theme.ShashwatLauncherTheme
import com.example.ui.viewmodel.LauncherViewModel
import com.example.util.LauncherWidgetHost

/**
 * Main entry activity for Shashwat Launcher.
 * Designed and developed by Shashwat Mishra.
 */
class MainActivity : ComponentActivity() {

  private val launcherViewModel: LauncherViewModel by viewModels {
    LauncherViewModel.factory(application)
  }

  private lateinit var widgetHost: LauncherWidgetHost

  override fun onCreate(savedInstanceState: Bundle?) {
    super.onCreate(savedInstanceState)
    widgetHost = LauncherWidgetHost(this)
    WindowCompat.setDecorFitsSystemWindows(window, false)
    enableEdgeToEdge()

    setContent {
      val state by launcherViewModel.uiState.collectAsStateWithLifecycle()
      val lifecycleOwner = LocalLifecycleOwner.current

      // Keep status bar visibility synced with Home Screen Layout settings
      LaunchedEffect(state.preferences.showStatusBar) {
        val controller = WindowInsetsControllerCompat(window, window.decorView)
        controller.systemBarsBehavior =
          WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
        if (state.preferences.showStatusBar) {
          controller.show(WindowInsetsCompat.Type.statusBars())
        } else {
          controller.hide(WindowInsetsCompat.Type.statusBars())
        }
      }

      DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
          if (event == Lifecycle.Event.ON_RESUME) {
            launcherViewModel.refreshSystemSnapshot()
          }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
      }

      val wallpaperSeedLong =
        state.wallpaper.dominantColorArgb ?: state.preferences.wallpaperDominantColorArgb
      val wallpaperSeedColor =
        wallpaperSeedLong?.let { androidx.compose.ui.graphics.Color(it) }

      ShashwatLauncherTheme(
        themeMode = state.preferences.themeMode,
        accentColor = state.preferences.accentColor,
        autoWallpaperTint = state.preferences.autoWallpaperTint,
        wallpaperSeedColor = wallpaperSeedColor,
      ) {
        LauncherRootScreen(
          state = state,
          viewModel = launcherViewModel,
          widgetHost = widgetHost,
        )
      }
    }
  }

  override fun onStart() {
    super.onStart()
    widgetHost.startListening()
  }

  override fun onStop() {
    super.onStop()
    widgetHost.stopListening()
  }

  /**
   * With launchMode="singleTask", pressing the system Home button delivers a new
   * HOME intent here instead of recreating the activity — smoothly return to Page 1.
   */
  override fun onNewIntent(intent: Intent) {
    super.onNewIntent(intent)
    setIntent(intent)
    if (intent.action == Intent.ACTION_MAIN && intent.hasCategory(Intent.CATEGORY_HOME)) {
      launcherViewModel.onSystemHomePressed()
    }
  }
}
