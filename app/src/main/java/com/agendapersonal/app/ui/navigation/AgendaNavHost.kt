package com.agendapersonal.app.ui.navigation

import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Book
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.EditNote
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Menu
import androidx.compose.material.icons.rounded.MenuBook
import androidx.compose.material.icons.rounded.School
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material3.DrawerValue
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ModalDrawerSheet
import androidx.compose.material3.ModalNavigationDrawer
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationDrawerItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.rememberDrawerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.agendapersonal.app.di.AppContainer
import com.agendapersonal.app.ui.components.TtsMiniPlayerBar
import com.agendapersonal.app.ui.screens.AgendaScreen
import com.agendapersonal.app.ui.screens.AssistantScreen
import com.agendapersonal.app.ui.screens.CoursesScreen
import com.agendapersonal.app.ui.screens.DevotionalScreen
import com.agendapersonal.app.ui.screens.HomeScreen
import com.agendapersonal.app.ui.screens.LibraryScreen
import com.agendapersonal.app.ui.screens.NotesScreen
import com.agendapersonal.app.ui.screens.SettingsScreen
import com.agendapersonal.app.ui.theme.ObsidianBg
import com.agendapersonal.app.ui.theme.SlateSurface
import com.agendapersonal.app.ui.theme.WarmGold
import com.agendapersonal.app.ui.viewmodel.AgendaViewModel
import com.agendapersonal.app.ui.viewmodel.AgendaViewModelFactory
import com.agendapersonal.app.ui.viewmodel.AssistantViewModel
import com.agendapersonal.app.ui.viewmodel.CoursesViewModel
import com.agendapersonal.app.ui.viewmodel.DevotionalViewModel
import com.agendapersonal.app.ui.viewmodel.HomeViewModel
import com.agendapersonal.app.ui.viewmodel.LibraryViewModel
import com.agendapersonal.app.ui.viewmodel.NotesViewModel
import com.agendapersonal.app.ui.viewmodel.SettingsViewModel
import kotlinx.coroutines.launch

sealed class Dest(val route: String, val label: String, val icon: ImageVector) {
    data object Home : Dest("home", "Inicio", Icons.Rounded.Home)
    data object Agenda : Dest("agenda", "Agenda", Icons.Rounded.CalendarMonth)
    data object Notes : Dest("notes", "Apuntes", Icons.Rounded.EditNote)
    data object Assistant : Dest("assistant", "Asistente", Icons.Rounded.AutoAwesome)
    data object Courses : Dest("courses", "Cursos", Icons.Rounded.School)
    data object Library : Dest("library", "Biblioteca", Icons.Rounded.MenuBook)
    data object Devotional : Dest("devotional", "Devocional", Icons.Rounded.Book)
    data object Settings : Dest("settings", "Ajustes", Icons.Rounded.Settings)
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AgendaNavHost(
    container: AppContainer,
    onOpenExactAlarmSettings: () -> Unit
) {
    val navController = rememberNavController()
    val factory = AgendaViewModelFactory(container)
    val navBackStack by navController.currentBackStackEntryAsState()
    val currentRoute = navBackStack?.destination?.route
    val ttsState by container.ttsManager.state.collectAsState()
    val drawerState = rememberDrawerState(DrawerValue.Closed)
    val scope = rememberCoroutineScope()

    val allDestinations = listOf(
        Dest.Home, Dest.Agenda, Dest.Notes, Dest.Assistant,
        Dest.Courses, Dest.Library, Dest.Devotional, Dest.Settings
    )
    val bottomItems = listOf(Dest.Home, Dest.Agenda, Dest.Notes, Dest.Assistant, Dest.Courses)

    fun navigateTo(route: String) {
        navController.navigate(route) {
            popUpTo(Dest.Home.route) { saveState = true }
            launchSingleTop = true
            restoreState = true
        }
    }

    ModalNavigationDrawer(
        drawerState = drawerState,
        drawerContent = {
            ModalDrawerSheet(drawerContainerColor = SlateSurface) {
                Text(
                    text = "Agenda Personal",
                    color = WarmGold,
                    modifier = Modifier.padding(horizontal = 24.dp, vertical = 20.dp)
                )
                allDestinations.forEach { dest ->
                    NavigationDrawerItem(
                        selected = currentRoute == dest.route,
                        onClick = {
                            scope.launch { drawerState.close() }
                            navigateTo(dest.route)
                        },
                        icon = { Icon(dest.icon, contentDescription = null) },
                        label = { Text(dest.label) },
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 2.dp)
                    )
                }
            }
        }
    ) {
        Scaffold(
            containerColor = ObsidianBg,
            topBar = {
                TopAppBar(
                    colors = TopAppBarDefaults.topAppBarColors(containerColor = ObsidianBg),
                    navigationIcon = {
                        IconButton(onClick = { scope.launch { drawerState.open() } }) {
                            Icon(Icons.Rounded.Menu, contentDescription = "Menú", tint = WarmGold)
                        }
                    },
                    title = {
                        val title = allDestinations.firstOrNull { it.route == currentRoute }?.label
                            ?: "Agenda Personal"
                        Text(title, maxLines = 1)
                    },
                    actions = {
                        IconButton(onClick = { navigateTo(Dest.Settings.route) }) {
                            Icon(Icons.Rounded.Settings, contentDescription = "Ajustes", tint = Color(0xFF9CA3AF))
                        }
                    }
                )
            },
            bottomBar = {
                Column {
                    TtsMiniPlayerBar(
                        state = ttsState,
                        onPause = { container.ttsManager.pause() },
                        onResume = { container.ttsManager.resume() },
                        onStop = { container.ttsManager.stop() }
                    )
                    NavigationBar(containerColor = SlateSurface) {
                        bottomItems.forEach { dest ->
                            NavigationBarItem(
                                selected = currentRoute == dest.route,
                                onClick = { navigateTo(dest.route) },
                                icon = {
                                    Icon(
                                        dest.icon,
                                        contentDescription = dest.label,
                                        tint = if (currentRoute == dest.route) WarmGold else Color(0xFF9CA3AF)
                                    )
                                },
                                label = { Text(dest.label, maxLines = 1) }
                            )
                        }
                    }
                }
            }
        ) { innerPadding ->
            NavHost(
                navController = navController,
                startDestination = Dest.Home.route,
                modifier = Modifier.padding(innerPadding),
                enterTransition = { fadeIn() },
                exitTransition = { fadeOut() }
            ) {
                composable(Dest.Home.route) {
                    val vm: HomeViewModel = viewModel(factory = factory)
                    HomeScreen(
                        viewModel = vm,
                        onNavigate = { route -> navigateTo(route) }
                    )
                }
                composable(Dest.Agenda.route) {
                    val vm: AgendaViewModel = viewModel(factory = factory)
                    AgendaScreen(vm, container.alarmScheduler, onOpenExactAlarmSettings)
                }
                composable(Dest.Notes.route) {
                    val vm: NotesViewModel = viewModel(factory = factory)
                    NotesScreen(vm)
                }
                composable(Dest.Assistant.route) {
                    val vm: AssistantViewModel = viewModel(factory = factory)
                    AssistantScreen(vm)
                }
                composable(Dest.Courses.route) {
                    val vm: CoursesViewModel = viewModel(factory = factory)
                    CoursesScreen(vm)
                }
                composable(Dest.Library.route) {
                    val vm: LibraryViewModel = viewModel(factory = factory)
                    LibraryScreen(vm)
                }
                composable(Dest.Devotional.route) {
                    val vm: DevotionalViewModel = viewModel(factory = factory)
                    DevotionalScreen(vm)
                }
                composable(Dest.Settings.route) {
                    val vm: SettingsViewModel = viewModel(factory = factory)
                    SettingsScreen(vm, container.alarmScheduler, onOpenExactAlarmSettings)
                }
            }
        }
    }
}
