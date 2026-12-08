package com.example.progr3ssapp.ui.navigation

import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Person
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.example.androidproject.HomeScreen
import com.example.androidproject.LoginScreen
import com.example.androidproject.RegisterScreen
import com.example.androidproject.SplashScreen
import com.example.androidproject.ui.habit.AddHabitScreen
import com.example.androidproject.ui.profile.EditProfileScreen
import com.example.androidproject.ui.profile.ProfileScreen
import com.example.androidproject.ui.schedule.AddProgressScreen
import com.example.androidproject.ui.schedule.CreateScheduleScreen
import com.example.androidproject.ui.schedule.EditScheduleScreen
import com.example.androidproject.ui.schedule.ScheduleDetailsScreen


/**
 * Az összes képernyő útvonala (route) egy helyen.
 * A {scheduleId} részek paraméterek: a createRoute() függvények behelyettesítik az azonosítót.
 */
sealed class Screen(val route: String, val title: String) {
    object Splash : Screen("splash", "Splash")
    object Login : Screen("login", "Login")
    object Home : Screen("home", "Home")
    object Profile : Screen("profile", "Profile")
    object EditProfile : Screen("edit_profile", "Edit profile")
    object Register : Screen("register", "Register")
    object AddHabit : Screen("add_habit", "Add habit")
    object CreateSchedule : Screen("create_schedule", "New schedule")

    object ScheduleDetails : Screen("schedule_details/{scheduleId}", "Schedule details") {
        const val ARG_ID = "scheduleId"
        fun createRoute(id: Long) = "schedule_details/$id"
    }

    object EditSchedule : Screen("edit_schedule/{scheduleId}", "Edit schedule") {
        const val ARG_ID = "scheduleId"
        fun createRoute(id: Long) = "edit_schedule/$id"
    }

    object AddProgress : Screen("add_progress/{scheduleId}", "Add progress") {
        const val ARG_ID = "scheduleId"
        fun createRoute(id: Long) = "add_progress/$id"
    }
}

/**
 * A teljes navigáció: az alsó sáv (Home / Profile) és a NavHost, ami az útvonalakhoz képernyőket rendel.
 * A képernyők nem ismerik egymást: callback-eken (onBack, onSaved...) keresztül kérik a navigációt.
 */
@Composable
fun AppNavGraph() {
    // A navController kezeli a visszalépést és az útvonalakat.
    val navController = rememberNavController()
    val navBackStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = navBackStackEntry?.destination?.route

    // Az alsó navigációs sáv csak a Home és a Profile képernyőn látszik.
    val showBottomBar = currentRoute == Screen.Home.route || currentRoute == Screen.Profile.route

    Scaffold(
        bottomBar = {
            if (showBottomBar) {
                // Alsó sáv két elemmel. A popUpTo + saveState/restoreState miatt a fülek közt váltva megmarad az állapot.
                NavigationBar {
                    NavigationBarItem(
                        icon = { Icon(Icons.Default.Home, contentDescription = "Home") },
                        label = { Text("Home") },
                        selected = currentRoute == Screen.Home.route,
                        onClick = {
                            navController.navigate(Screen.Home.route) {
                                popUpTo(navController.graph.findStartDestination().id) {
                                    saveState = true
                                }
                                launchSingleTop = true
                                restoreState = true
                            }
                        }
                    )
                    NavigationBarItem(
                        icon = { Icon(Icons.Default.Person, contentDescription = "Profile") },
                        label = { Text("Profile") },
                        selected = currentRoute == Screen.Profile.route,
                        onClick = {
                            navController.navigate(Screen.Profile.route) {
                                popUpTo(navController.graph.findStartDestination().id) {
                                    saveState = true
                                }
                                launchSingleTop = true
                                restoreState = true
                            }
                        }
                    )
                }
            }
        }
    ) { innerPadding ->
        NavHost(
            navController = navController,
            // Az app a Splash képernyővel indul: ott dől el, hogy Home vagy Login jön.
            startDestination = Screen.Splash.route,
            modifier = Modifier.padding(innerPadding)
        ) {
            // Splash: a popUpTo(inclusive) kiveszi a Splash-t a vissza-veremből, így a Vissza gomb nem viszi oda vissza.
            composable(Screen.Splash.route) {
                SplashScreen(
                    onNavigateToHome = {
                        navController.navigate(Screen.Home.route) {
                            popUpTo(Screen.Splash.route) { inclusive = true }
                        }
                    },
                    onNavigateToLogin = {
                        navController.navigate(Screen.Login.route) {
                            popUpTo(Screen.Splash.route) { inclusive = true }
                        }
                    }
                )
            }
            // Login: siker esetén Home, a Register linkre a regisztráció nyílik.
            composable(Screen.Login.route) {
                LoginScreen(
                    onLoginSuccess = {
                        navController.navigate(Screen.Home.route) {
                            popUpTo(Screen.Login.route) { inclusive = true }
                        }
                    },
                    onNavigateToRegister = {
                        navController.navigate(Screen.Register.route)
                    }
                )
            }
            // Register: sikeres regisztráció után a teljes verem törlődik (popUpTo(0)), és a Home jön.
            composable(Screen.Register.route) {
                RegisterScreen(
                    onRegisterSuccess = {
                        navController.navigate(Screen.Home.route) {
                            popUpTo(0) { inclusive = true }
                        }
                    },
                    onNavigateToLogin = {
                        navController.popBackStack()
                    }
                )
            }
            // Home: a mai ütemezések; innen nyílik a habit felvétel, az ütemezés létrehozás és a részletek.
            composable(Screen.Home.route) {
                HomeScreen(
                    onAddHabit = { navController.navigate(Screen.AddHabit.route) },
                    onCreateSchedule = { navController.navigate(Screen.CreateSchedule.route) },
                    onScheduleClick = { id ->
                        navController.navigate(Screen.ScheduleDetails.createRoute(id))
                    }
                )
            }
            // Profile: kijelentkezés után a verem törlődik és a Login jön, így Vissza gombbal nem lehet visszalépni.
            composable(Screen.Profile.route) {
                ProfileScreen(
                    onEditProfile = { navController.navigate(Screen.EditProfile.route) },
                    onAddHabit = { navController.navigate(Screen.AddHabit.route) },
                    onLogout = {
                        navController.navigate(Screen.Login.route) {
                            popUpTo(0) { inclusive = true }
                            launchSingleTop = true
                        }
                    }
                )
            }
            // Profil szerkesztése: mentés után visszalép a Profile képernyőre.
            composable(Screen.EditProfile.route) {
                EditProfileScreen(
                    onBack = { navController.popBackStack() },
                    onSaved = { navController.popBackStack() }
                )
            }
            // Új habit: mentés után a Home újratöltődik (a friss adatok miatt).
            composable(Screen.AddHabit.route) {
                AddHabitScreen(
                    onBack = { navController.popBackStack() },
                    onSaved = {
                        navController.navigate(Screen.Home.route) {
                            popUpTo(Screen.Home.route) { inclusive = true }
                            launchSingleTop = true
                        }
                    },
                    onNavigateToCreateSchedule = {
                        navController.navigate(Screen.CreateSchedule.route)
                    }
                )
            }

            // Új ütemezés: mentés után a Home-ra lép; innen is felvehető új habit.
            composable(Screen.CreateSchedule.route) {
                CreateScheduleScreen(
                    onBack = { navController.popBackStack() },
                    onSaved = {
                        navController.navigate(Screen.Home.route) {
                            popUpTo(Screen.Home.route) { inclusive = true }
                            launchSingleTop = true
                        }
                    },
                    onNavigateToAddHabit = {
                        navController.navigate(Screen.AddHabit.route)
                    }
                )
            }

            composable(
                // Ütemezés részletei: a scheduleId útvonal-paramétert Long típusként olvassuk ki.
                route = Screen.ScheduleDetails.route,
                arguments = listOf(navArgument(Screen.ScheduleDetails.ARG_ID) { type = NavType.LongType })
            ) { entry ->
                val scheduleId = entry.arguments?.getLong(Screen.ScheduleDetails.ARG_ID)
                    ?: return@composable
                ScheduleDetailsScreen(
                    scheduleId = scheduleId,
                    onBack = { navController.popBackStack() },
                    onEdit = { id -> navController.navigate(Screen.EditSchedule.createRoute(id)) },
                    onAddProgress = { id -> navController.navigate(Screen.AddProgress.createRoute(id)) },
                    onDeleted = { navController.popBackStack() }
                )
            }

            composable(
                // Ütemezés szerkesztése (idők, státusz, jegyzet).
                route = Screen.EditSchedule.route,
                arguments = listOf(navArgument(Screen.EditSchedule.ARG_ID) { type = NavType.LongType })
            ) { entry ->
                val scheduleId = entry.arguments?.getLong(Screen.EditSchedule.ARG_ID)
                    ?: return@composable
                EditScheduleScreen(
                    scheduleId = scheduleId,
                    onBack = { navController.popBackStack() },
                    onSaved = { navController.popBackStack() }
                )
            }

            composable(
                // Haladás rögzítése az adott ütemezéshez.
                route = Screen.AddProgress.route,
                arguments = listOf(navArgument(Screen.AddProgress.ARG_ID) { type = NavType.LongType })
            ) { entry ->
                val scheduleId = entry.arguments?.getLong(Screen.AddProgress.ARG_ID)
                    ?: return@composable
                AddProgressScreen(
                    scheduleId = scheduleId,
                    onBack = { navController.popBackStack() },
                    onSaved = { navController.popBackStack() }
                )
            }
        }
    }
}