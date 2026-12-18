package com.ivangames.pymaster.ui.navigation

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.exclude
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.ScaffoldDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.ivangames.pymaster.R
import com.ivangames.pymaster.ui.achievements.AchievementsScreen
import com.ivangames.pymaster.ui.courses.CourseDetailScreen
import com.ivangames.pymaster.ui.courses.CoursesScreen
import com.ivangames.pymaster.ui.home.HomeScreen
import com.ivangames.pymaster.ui.lesson.LessonScreen
import com.ivangames.pymaster.ui.notifications.NotificationsScreen
import com.ivangames.pymaster.ui.practice.ExerciseScreen
import com.ivangames.pymaster.ui.practice.PracticeScreen
import com.ivangames.pymaster.ui.profile.ProfileScreen
import com.ivangames.pymaster.ui.progress.ProgressScreen
import com.ivangames.pymaster.ui.reward.RewardHost
import com.ivangames.pymaster.ui.search.SearchScreen
import com.ivangames.pymaster.ui.settings.SettingsScreen
import com.ivangames.pymaster.ui.common.LocalAppContainer
import com.ivangames.pymaster.ui.theme.LocalPyPalette
import com.ivangames.pymaster.ui.theme.PmPrimary
import androidx.compose.foundation.layout.statusBarsPadding

/** Маршруты приложения. Аргументы передаются в виде id. */
object Routes {
    const val HOME = "home"
    const val COURSES = "courses"
    const val PRACTICE = "practice"
    const val PROFILE = "profile"
    const val PROGRESS = "progress"
    const val ACHIEVEMENTS = "achievements"
    const val SETTINGS = "settings"
    const val SEARCH = "search"
    const val NOTIFICATIONS = "notifications"

    const val COURSE = "course/{courseId}"
    const val LESSON = "lesson/{lessonId}"
    const val EXERCISE = "exercise/{exerciseId}"

    fun course(id: String) = "course/$id"
    fun lesson(id: String) = "lesson/$id"
    fun exercise(id: String) = "exercise/$id"
}

private val bottomRoutes = listOf(Routes.HOME, Routes.COURSES, Routes.PRACTICE, Routes.PROFILE)

@Composable
fun PyMasterRoot() {
    val container = LocalAppContainer.current
    val palette = LocalPyPalette.current
    val navController = rememberNavController()
    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = backStackEntry?.destination?.route
    val showBottomBar = currentRoute != null && currentRoute in bottomRoutes

    fun openTab(route: String) {
        navController.navigate(route) {
            popUpTo(navController.graph.startDestinationId) { saveState = true }
            launchSingleTop = true
            restoreState = true
        }
    }

    Box(modifier = Modifier.fillMaxSize()) {
        Scaffold(
            modifier = Modifier.fillMaxSize(),
            containerColor = palette.background,
            // Клавиатуру обрабатывают сами экраны с вводом (imePadding), поэтому Scaffold её не учитывает.
            contentWindowInsets = ScaffoldDefaults.contentWindowInsets.exclude(WindowInsets.ime),
            bottomBar = {
                if (showBottomBar) {
                    PyBottomBar(currentRoute = currentRoute, onSelect = ::openTab)
                }
            },
        ) { innerPadding ->
            NavHost(
                navController = navController,
                startDestination = Routes.HOME,
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding),
            ) {
                composable(Routes.HOME) {
                    HomeScreen(
                        onOpenContinue = { navController.navigate(Routes.lesson(it)) },
                        onOpenCourses = { openTab(Routes.COURSES) },
                        onOpenPractice = { openTab(Routes.PRACTICE) },
                        onOpenAchievements = { navController.navigate(Routes.ACHIEVEMENTS) },
                        onOpenSettings = { navController.navigate(Routes.SETTINGS) },
                        onOpenProgress = { navController.navigate(Routes.PROGRESS) },
                        onOpenNotifications = { navController.navigate(Routes.NOTIFICATIONS) },
                        onOpenSearch = { navController.navigate(Routes.SEARCH) },
                    )
                }

                composable(Routes.COURSES) {
                    CoursesScreen(
                        onOpenCourse = { navController.navigate(Routes.course(it)) },
                        onOpenSearch = { navController.navigate(Routes.SEARCH) },
                    )
                }

                composable(
                    route = Routes.COURSE,
                    arguments = listOf(navArgument("courseId") { type = NavType.StringType }),
                ) { entry ->
                    CourseDetailScreen(
                        courseId = entry.arguments?.getString("courseId").orEmpty(),
                        onBack = { navController.popBackStack() },
                        onOpenLesson = { navController.navigate(Routes.lesson(it)) },
                    )
                }

                composable(
                    route = Routes.LESSON,
                    arguments = listOf(navArgument("lessonId") { type = NavType.StringType }),
                ) { entry ->
                    LessonScreen(
                        lessonId = entry.arguments?.getString("lessonId").orEmpty(),
                        onBack = { navController.popBackStack() },
                        onOpenLesson = { navController.navigate(Routes.lesson(it)) },
                        onOpenExercise = { navController.navigate(Routes.exercise(it)) },
                    )
                }

                composable(Routes.PRACTICE) {
                    PracticeScreen(
                        onOpenExercise = { navController.navigate(Routes.exercise(it)) },
                        onOpenSearch = { navController.navigate(Routes.SEARCH) },
                    )
                }

                composable(
                    route = Routes.EXERCISE,
                    arguments = listOf(navArgument("exerciseId") { type = NavType.StringType }),
                ) { entry ->
                    ExerciseScreen(
                        exerciseId = entry.arguments?.getString("exerciseId").orEmpty(),
                        onOpenLesson = { navController.navigate(Routes.lesson(it)) },
                        onBack = { navController.popBackStack() },
                        onOpenExercise = { navController.navigate(Routes.exercise(it)) },
                    )
                }

                composable(Routes.PROFILE) {
                    ProfileScreen(
                        onOpenLesson = { navController.navigate(Routes.lesson(it)) },
                        onOpenAchievements = { navController.navigate(Routes.ACHIEVEMENTS) },
                        onOpenProgress = { navController.navigate(Routes.PROGRESS) },
                        onOpenSettings = { navController.navigate(Routes.SETTINGS) },
                    )
                }

                composable(Routes.PROGRESS) {
                    ProgressScreen(
                        onBack = { navController.popBackStack() },
                        onOpenCourse = { navController.navigate(Routes.course(it)) },
                    )
                }

                composable(Routes.ACHIEVEMENTS) {
                    AchievementsScreen(onBack = { navController.popBackStack() })
                }

                composable(Routes.SETTINGS) {
                    SettingsScreen(onBack = { navController.popBackStack() })
                }

                composable(Routes.NOTIFICATIONS) {
                    NotificationsScreen(onBack = { navController.popBackStack() })
                }

                composable(Routes.SEARCH) {
                    SearchScreen(
                        onBack = { navController.popBackStack() },
                        onOpenCourse = { navController.navigate(Routes.course(it)) },
                        onOpenLesson = { navController.navigate(Routes.lesson(it)) },
                        onOpenExercise = { navController.navigate(Routes.exercise(it)) },
                    )
                }
            }
        }

        // Оверлей наград (XP, достижения, уровень) поверх любого экрана.
        RewardHost(
            bus = container.rewardBus,
            modifier = Modifier
                .align(Alignment.TopCenter)
                .statusBarsPadding(),
        )
    }
}

@Composable
private fun PyBottomBar(currentRoute: String?, onSelect: (String) -> Unit) {
    val palette = LocalPyPalette.current
    val tabs = listOf(
        Triple(Routes.HOME, R.string.tab_home, "🏠"),
        Triple(Routes.COURSES, R.string.tab_courses, "📚"),
        Triple(Routes.PRACTICE, R.string.tab_practice, "🧩"),
        Triple(Routes.PROFILE, R.string.tab_profile, "👤"),
    )
    NavigationBar(containerColor = palette.surface) {
        tabs.forEach { (route, labelRes, emoji) ->
            val selected = currentRoute == route
            NavigationBarItem(
                selected = selected,
                onClick = { onSelect(route) },
                icon = { Text(text = emoji, fontSize = 20.sp) },
                label = {
                    Text(
                        text = stringResource(labelRes),
                        fontSize = 12.sp,
                        fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal,
                    )
                },
                colors = NavigationBarItemDefaults.colors(
                    selectedIconColor = PmPrimary,
                    selectedTextColor = PmPrimary,
                    selectedIndicatorColor = PmPrimary.copy(alpha = 0.2f),
                    unselectedIconColor = palette.textSecondary,
                    unselectedTextColor = palette.textSecondary,
                ),
            )
        }
    }
}
