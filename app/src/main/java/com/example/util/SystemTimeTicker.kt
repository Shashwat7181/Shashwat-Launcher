package com.example.util

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.core.content.ContextCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner

/**
 * Emits the current epoch milliseconds updated strictly via Android system
 * [Intent.ACTION_TIME_TICK] (once per minute), time/timezone change broadcasts,
 * and lifecycle resume — eliminating all background coroutine polling loops.
 */
@Composable
fun rememberSystemMinuteMillis(): Long {
  val context = LocalContext.current
  val lifecycleOwner = LocalLifecycleOwner.current
  var nowMillis by remember { mutableLongStateOf(System.currentTimeMillis()) }

  DisposableEffect(context, lifecycleOwner) {
    val receiver =
      object : BroadcastReceiver() {
        override fun onReceive(ctx: Context?, intent: Intent?) {
          nowMillis = System.currentTimeMillis()
        }
      }
    val filter =
      IntentFilter().apply {
        addAction(Intent.ACTION_TIME_TICK)
        addAction(Intent.ACTION_TIME_CHANGED)
        addAction(Intent.ACTION_TIMEZONE_CHANGED)
      }
    ContextCompat.registerReceiver(
      context,
      receiver,
      filter,
      ContextCompat.RECEIVER_NOT_EXPORTED,
    )

    val lifecycleObserver =
      LifecycleEventObserver { _, event ->
        if (event == Lifecycle.Event.ON_RESUME) {
          nowMillis = System.currentTimeMillis()
        }
      }
    lifecycleOwner.lifecycle.addObserver(lifecycleObserver)

    onDispose {
      lifecycleOwner.lifecycle.removeObserver(lifecycleObserver)
      try {
        context.unregisterReceiver(receiver)
      } catch (_: IllegalArgumentException) {
        // Already unregistered.
      }
    }
  }

  return nowMillis
}
