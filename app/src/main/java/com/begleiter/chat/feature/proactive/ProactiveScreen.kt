package com.begleiter.chat.feature.proactive

import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.lifecycle.viewmodel.compose.viewModel

@Composable
fun ProactiveScreen(viewModel: ProactiveViewModel = viewModel()) {
    Text(text = "Proactive Screen")
}