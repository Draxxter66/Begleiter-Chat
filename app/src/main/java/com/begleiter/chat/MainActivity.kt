package com.begleiter.chat

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.begleiter.chat.feature.navigation.AppNavHost
import com.begleiter.chat.feature.onboarding.OnboardingScreen
import com.begleiter.chat.feature.onboarding.OnboardingViewModel
import com.begleiter.chat.ui.theme.BegleiterChatTheme
import dagger.hilt.android.AndroidEntryPoint

@AndroidEntryPoint
class MainActivity : ComponentActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            BegleiterChatTheme {
                Surface {
                    MainScreen()
                }
            }
        }
    }
}

@Composable
fun MainScreen() {
    val onboardingViewModel: OnboardingViewModel = hiltViewModel()
    val hasCompletedOnboarding by onboardingViewModel.hasCompletedOnboarding.collectAsStateWithLifecycle()

    if (hasCompletedOnboarding) {
        AppNavHost()
    } else {
        OnboardingScreen(viewModel = onboardingViewModel, onComplete = {
            onboardingViewModel.completeOnboarding()
        })
    }
}