package com.begleiter.chat.feature.navigation

import androidx.compose.runtime.Composable
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import com.begleiter.chat.feature.chat.ChatScreen
import com.begleiter.chat.feature.chat.ChatViewModel
import com.begleiter.chat.feature.export.ExportScreen
import com.begleiter.chat.feature.export.ExportViewModel
import com.begleiter.chat.feature.imagegen.ImageGenScreen
import com.begleiter.chat.feature.imagegen.ImageGenViewModel
import com.begleiter.chat.feature.onboarding.OnboardingScreen
import com.begleiter.chat.feature.onboarding.OnboardingViewModel
import com.begleiter.chat.feature.proactive.TriggerBuilderScreen
import com.begleiter.chat.feature.proactive.TriggerBuilderViewModel
import com.begleiter.chat.feature.search.SearchScreen
import com.begleiter.chat.feature.search.SearchViewModel
import com.begleiter.chat.feature.settings.SettingsScreen
import com.begleiter.chat.feature.settings.SettingsViewModel
import com.begleiter.chat.feature.tags.TagsManagementScreen
import com.begleiter.chat.feature.tags.TagsViewModel

@Composable
fun AppNavHost(navController: NavHostController = rememberNavController()) {
    NavHost(navController, startDestination = "chat") {
        composable("chat") {
            ChatScreen(viewModel = hiltViewModel<ChatViewModel>())
        }
        composable(
            route = "chat/conversation/{conversationId}",
            arguments = listOf(androidx.navigation.navArgument("conversationId") { type = androidx.navigation.NavType.StringType })
        ) { backStackEntry ->
            val conversationId = backStackEntry.getString()!!
            ChatScreen(viewModel = hiltViewModel<ChatViewModel>(), conversationId = conversationId)
        }
        composable("settings") {
            SettingsScreen(viewModel = hiltViewModel<SettingsViewModel>())
        }
        composable("onboarding") {
            OnboardingScreen(viewModel = hiltViewModel<OnboardingViewModel>())
        }
        composable("triggers") {
            TriggerBuilderScreen(viewModel = hiltViewModel<TriggerBuilderViewModel>())
        }
        composable("image-gen") {
            ImageGenScreen(viewModel = hiltViewModel<ImageGenViewModel>())
        }
        composable("search") {
            SearchScreen(viewModel = hiltViewModel<SearchViewModel>())
        }
        composable("tags") {
            TagsManagementScreen(viewModel = hiltViewModel<TagsViewModel>())
        }
        composable("export") {
            ExportScreen(viewModel = hiltViewModel<ExportViewModel>())
        }
    }
}
