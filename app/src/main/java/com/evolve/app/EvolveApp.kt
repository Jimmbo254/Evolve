package com.evolve.app

import com.evolve.app.ui.Strings
import android.Manifest
import android.content.Context
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.ui.platform.LocalContext
import com.evolve.app.notifications.EvolveNotifications

import com.evolve.app.R

import androidx.compose.foundation.layout.padding
import androidx.compose.ui.unit.dp
import androidx.compose.ui.Alignment
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.wrapContentWidth
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.evolve.app.data.AppContainer
import com.evolve.app.data.SessionState
import com.evolve.app.navigation.Destination
import com.evolve.app.ui.screens.AuthScreen
import com.evolve.app.ui.screens.EjerciciosScreen
import com.evolve.app.ui.screens.EntrenamientoScreen
import com.evolve.app.ui.screens.PerfilScreen
import com.evolve.app.ui.screens.PlanEditorScreen
import com.evolve.app.ui.screens.PlanesScreen
import com.evolve.app.ui.screens.PrivacyConsentScreen
import com.evolve.app.ui.screens.ProgresoScreen
import com.evolve.app.ui.screens.SplashScreen
import com.evolve.app.ui.screens.WorkoutScreen
import com.evolve.app.ui.theme.EvolutionLime
import com.evolve.app.ui.theme.ForestCharcoal
import com.evolve.app.ui.theme.ObsidianBlack
import com.evolve.app.ui.theme.SteelGray
import com.evolve.app.ui.LocalWeightUnit

private const val PLAN_EDITOR = "plan-editor?planId={planId}"
private const val WORKOUT = "workout/{workoutId}"

@Composable
fun EvolveApp(container: AppContainer) {
    val session = container.session
    val state by session.state.collectAsState()

    LaunchedEffect(Unit) { session.bootstrap() }

    when (state) {
        SessionState.Loading -> SplashScreen(onFinished = {})
        SessionState.LoggedOut -> AuthScreen(session)
        SessionState.LoggedIn -> MainNavigation(container)
        SessionState.NeedsPrivacyConsent -> PrivacyConsentScreen(session)
    }
}

@Composable
private fun MainNavigation(container: AppContainer) {
    val repo = container.repository
    val unit by container.settings.unit.collectAsState()
    val offline by repo.offline.collectAsState()
    val nav = rememberNavController()
    val backStack by nav.currentBackStackEntryAsState()
    val route = backStack?.destination?.route
    val isTab = Destination.entries.any { it.route == route }

    // Con sesión iniciada: respaldo diario en segundo plano y permiso para notificaciones.
    LaunchedEffect(Unit) { container.backup.schedulePeriodic() }
    AskNotificationPermissionOnce()

    // Fuerza recarga de las pestañas cuando se vuelve de editar un plan o entrenar.
    var dataVersion by remember { mutableIntStateOf(0) }

    CompositionLocalProvider(LocalWeightUnit provides unit) {
        Scaffold(
            containerColor = ObsidianBlack,
            topBar = {
                if (offline) {
                    Text(
                        Strings.get(R.string.offline_banner),
                        style = MaterialTheme.typography.bodySmall,
                        color = ObsidianBlack,
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(EvolutionLime)
                            .padding(horizontal = 16.dp, vertical = 6.dp)
                    )
                }
            },
            floatingActionButton = {
                if (route == Destination.Planes.route) {
                    FloatingActionButton(
                        onClick = { nav.navigate("plan-editor") },
                        containerColor = EvolutionLime,
                        contentColor = ObsidianBlack
                    ) {
                        Icon(Icons.Rounded.Add, contentDescription = Strings.get(R.string.editor_new))
                    }
                }
            },
            bottomBar = {
                if (isTab) {
                    NavigationBar(containerColor = ForestCharcoal) {
                        Destination.entries.forEach { dest ->
                            NavigationBarItem(
                                selected = route == dest.route,
                                onClick = {
                                    if (route != dest.route) {
                                        nav.navigate(dest.route) {
                                            popUpTo(nav.graph.findStartDestination().id) {
                                                saveState = true
                                            }
                                            launchSingleTop = true
                                            restoreState = true
                                        }
                                    }
                                },
                                icon = { Icon(dest.icon, contentDescription = null) },
                                label = { Text(Strings.get(dest.label)) },
                                colors = NavigationBarItemDefaults.colors(
                                    selectedIconColor = EvolutionLime,
                                    selectedTextColor = EvolutionLime,
                                    unselectedIconColor = SteelGray,
                                    unselectedTextColor = SteelGray,
                                    indicatorColor = ObsidianBlack
                                )
                            )
                        }
                    }
                }
            }
        ) { padding ->
            NavHost(
                navController = nav,
                startDestination = Destination.Progreso.route,
                modifier = Modifier
                    .padding(padding)
                    .fillMaxSize()
                    .wrapContentWidth(Alignment.CenterHorizontally)
                    .widthIn(max = 640.dp)
            ) {
                composable(Destination.Progreso.route) { ProgresoScreen(repo, dataVersion) }
                composable(Destination.Entrenamiento.route) {
                    EntrenamientoScreen(
                        repo = repo,
                        version = dataVersion,
                        onOpenWorkout = { workoutId -> nav.navigate("workout/$workoutId") }
                    )
                }
                composable(Destination.Planes.route) {
                    PlanesScreen(
                        repo = repo,
                        version = dataVersion,
                        onCreate = { nav.navigate("plan-editor") },
                        onEdit = { planId -> nav.navigate("plan-editor?planId=$planId") }
                    )
                }
                composable(Destination.Ejercicios.route) { EjerciciosScreen(repo) }
                composable(Destination.Perfil.route) {
                    PerfilScreen(repo, container.session, container.settings, container.reminders, container.backup)
                }

                composable(
                    route = PLAN_EDITOR,
                    arguments = listOf(
                        navArgument("planId") {
                            type = NavType.StringType
                            nullable = true
                            defaultValue = null
                        }
                    )
                ) { entry ->
                    PlanEditorScreen(
                        repo = repo,
                        planId = entry.arguments?.getString("planId"),
                        onBack = { nav.popBackStack() },
                        onSaved = {
                            dataVersion++
                            nav.popBackStack()
                        }
                    )
                }

                composable(
                    route = WORKOUT,
                    arguments = listOf(navArgument("workoutId") { type = NavType.StringType })
                ) { entry ->
                    WorkoutScreen(
                        repo = repo,
                        extrasStore = container.workoutExtras,
                        notifier = container.notifier,
                        workoutId = entry.arguments?.getString("workoutId").orEmpty(),
                        onBack = { nav.popBackStack() },
                        onFinished = {
                            dataVersion++
                            nav.popBackStack()
                        }
                    )
                }
            }
        }
    }
}

/**
 * Android 13+ pide permiso para mostrar notificaciones (push, descanso, recordatorio).
 * Se pregunta una sola vez al entrar; si la persona dice que no, se puede activar en Perfil.
 */
@Composable
private fun AskNotificationPermissionOnce() {
    if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) return
    val context = LocalContext.current
    val launcher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { }
    LaunchedEffect(Unit) {
        val prefs = context.getSharedPreferences("evolve_push", Context.MODE_PRIVATE)
        if (!prefs.getBoolean("asked_permission", false) && !EvolveNotifications.canNotify(context)) {
            prefs.edit().putBoolean("asked_permission", true).apply()
            launcher.launch(Manifest.permission.POST_NOTIFICATIONS)
        }
    }
}
