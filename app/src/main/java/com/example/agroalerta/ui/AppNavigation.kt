package com.example.agroalerta.ui

import android.app.Activity
import androidx.activity.compose.BackHandler
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.example.agroalerta.data.session.SessionManager
import com.example.agroalerta.ui.login.LoginScreen
import com.example.agroalerta.ui.main.MainScreen
import com.example.agroalerta.ui.register.RegisterScreen
import kotlinx.coroutines.launch

object Rutas {
    const val LOGIN = "login"
    const val REGISTER = "register"
    const val MAIN = "main"
}
@Composable
fun AppNavigation() {
    val navController = rememberNavController()
    val scope = rememberCoroutineScope()
    val cargada by SessionManager.cargada.collectAsState()
    val sesion by SessionManager.sesion.collectAsState()
    val backStackEntry by navController.currentBackStackEntryAsState()
    val rutaActual = backStackEntry?.destination?.route
    val context = LocalContext.current

    val irAMain = {
        navController.navigate(Rutas.MAIN) {
            popUpTo(Rutas.LOGIN) { inclusive = true }
        }
    }

    LaunchedEffect(sesion, cargada, rutaActual) {
        if (cargada && sesion == null && rutaActual != null &&
            rutaActual != Rutas.LOGIN && rutaActual != Rutas.REGISTER
        ) {
            navController.navigate(Rutas.LOGIN) {
                popUpTo(0) { inclusive = true }
                launchSingleTop = true
            }
        }
    }

    BackHandler(enabled = rutaActual == Rutas.MAIN) {
        (context as? Activity)?.finish()
    }

    if (!cargada) {
        Box(
            modifier = Modifier.fillMaxSize(),
            contentAlignment = Alignment.Center
        ) {
            CircularProgressIndicator()
        }
    } else {
        NavHost(
            navController = navController,
            startDestination = if (sesion != null) Rutas.MAIN else Rutas.LOGIN,
            enterTransition = { slideInHorizontally(initialOffsetX = { it }) + fadeIn() },
            exitTransition = { slideOutHorizontally(targetOffsetX = { -it / 3 }) + fadeOut() },
            popEnterTransition = { slideInHorizontally(initialOffsetX = { -it / 3 }) + fadeIn() },
            popExitTransition = { slideOutHorizontally(targetOffsetX = { it }) + fadeOut() }
        ) {
            composable(Rutas.LOGIN) {
                LoginScreen(
                    onLoginOk = irAMain,
                    onIrARegistro = { navController.navigate(Rutas.REGISTER) }
                )
            }

            composable(Rutas.REGISTER) {
                RegisterScreen(
                    onRegisterOk = irAMain,
                    onVolver = { navController.popBackStack() }
                )
            }

            composable(Rutas.MAIN) {
                MainScreen(
                    onCerrarSesion = {
                        scope.launch {
                            SessionManager.cerrarSesion()
                        }
                    }
                )
            }
        }
    }
}