package com.example.agroalerta.ui

import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.runtime.Composable
import androidx.compose.runtime.rememberCoroutineScope
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import com.example.agroalerta.data.local.UsuarioDao
import com.example.agroalerta.data.local.Rol
import com.example.agroalerta.data.model.Usuario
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
fun AppNavigation(dao: UsuarioDao) {
    val navController = rememberNavController()
    val scope = rememberCoroutineScope()

    NavHost(
        navController = navController,
        startDestination = Rutas.LOGIN,
        enterTransition = { slideInHorizontally(initialOffsetX = { it }) + fadeIn() },
        exitTransition = { slideOutHorizontally(targetOffsetX = { -it / 3 }) + fadeOut() },
        popEnterTransition = { slideInHorizontally(initialOffsetX = { -it / 3 }) + fadeIn() },
        popExitTransition = { slideOutHorizontally(targetOffsetX = { it }) + fadeOut() }

    ) {
        composable(Rutas.LOGIN) {
            LoginScreen(
                dao = dao,
                onLoginOk = { usuario ->
                    val rol = Rol.entries.firstOrNull { it.name == usuario.rol }
                        ?: error("Rol no válido: ${usuario.rol}")
                    scope.launch {
                        SessionManager.guardar(
                            token = null,
                            usuario = Usuario(
                                id = usuario.id,
                                nombre = usuario.nombre,
                                email = usuario.email,
                                rol = rol
                            )
                        )
                        navController.navigate(Rutas.MAIN) {
                            popUpTo(Rutas.LOGIN) { inclusive = true }
                        }
                    }
                },
                onIrARegistro = { navController.navigate(Rutas.REGISTER)}
            )
        }

        composable(Rutas.REGISTER) {
            RegisterScreen(
                dao = dao,
                onRegisterOk = { navController.popBackStack() },
                onVolver = { navController.popBackStack() }
            )
        }

        composable(Rutas.MAIN) {
            MainScreen(
                onCerrarSesion = {
                    scope.launch {
                        SessionManager.cerrarSesion()
                        navController.navigate(Rutas.LOGIN) {
                            popUpTo(navController.graph.id) { inclusive = true }
                        }
                    }
                }
            )

        }
    }
}