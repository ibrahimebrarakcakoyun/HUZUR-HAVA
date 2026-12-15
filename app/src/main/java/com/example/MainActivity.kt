package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.ui.VakitHavaAppScreen
import com.example.ui.VakitHavaViewModel
import com.example.ui.theme.VakitHavaTheme

class MainActivity : ComponentActivity() {
  override fun onCreate(savedInstanceState: Bundle?) {
    super.onCreate(savedInstanceState)
    enableEdgeToEdge(
      statusBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT),
      navigationBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT),
    )
    val app = application as VakitHavaApp
    setContent {
      VakitHavaTheme {
        val vm: VakitHavaViewModel = viewModel(factory = VakitHavaViewModel.Factory(app))
        VakitHavaAppScreen(viewModel = vm)
      }
    }
  }
}
