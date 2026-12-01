package com.example.agroalerta.ui.main

import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Dashboard
import androidx.compose.material.icons.rounded.GridView
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Notifications
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.example.agroalerta.data.local.Rol
import com.example.agroalerta.data.model.EstadoGestion
import com.example.agroalerta.data.session.SessionManager
import com.example.agroalerta.ui.alertas.AlertaDetalleScreen
import com.example.agroalerta.ui.alertas.AlertasScreen
import com.example.agroalerta.ui.cuarteles.CuartelDetalleScreen
import com.example.agroalerta.ui.cuarteles.CuartelesScreen
import com.example.agroalerta.ui.home.HomeScreen
import com.example.agroalerta.ui.navigation.Pestana
import com.example.agroalerta.ui.navigation.puedeAcceder
import com.example.agroalerta.ui.navigation.rutaInicial
import com.example.agroalerta.ui.navigation.tabsPara
import com.example.agroalerta.ui.perfil.PerfilScreen
import com.example.agroalerta.ui.resumen.ResumenScreen
import com.example.agroalerta.ui.theme.FondoApp
import com.example.agroalerta.ui.theme.FondoNav
import com.example.agroalerta.ui.theme.RojoCritico
import com.example.agroalerta.ui.theme.VerdeContenedor
import com.example.agroalerta.ui.theme.VerdeTexto
import android.Manifest
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.ui.platform.LocalContext
import com.example.agroalerta.ui.components.PantallaSinDatos
import com.example.agroalerta.ui.notificaciones.NotificadorAlertas

/** Rutas internas de la zona con barra de navegación inferior. */
object RutasMain {
    const val HOME = "home"
    const val CUARTELES = "cuarteles"
    const val CUARTEL = "cuartel/{id}"
    const val ALERTAS = "alertas"
    const val ALERTA = "alerta/{id}"
    const val PERFIL = "perfil"
    const val RESUMEN = "resumen"

    fun cuartel(id: Int) = "cuartel/$id"
    fun alerta(id: Int) = "alerta/$id"
}

private data class DestinoTab(
    val ruta: String,
    /** Prefijo para saber que estamos en esta pestaña (incluye sus pantallas de detalle). */
    val prefijo: String,
    val etiqueta: String,
    val icono: ImageVector
)

/** Cada pestaña de Permisos.kt necesita además un texto y un ícono para dibujarse. */
private fun Pestana.aDestino(): DestinoTab = when (this) {
    Pestana.INICIO -> DestinoTab(ruta, "home", "Inicio", Icons.Rounded.Home)
    Pestana.RESUMEN -> DestinoTab(ruta, "resumen", "Resumen", Icons.Rounded.Dashboard)
    Pestana.CUARTELES -> DestinoTab(ruta, "cuartel", "Cuarteles", Icons.Rounded.GridView)
    Pestana.ALERTAS -> DestinoTab(ruta, "alerta", "Alertas", Icons.Rounded.Notifications)
}

private fun iniciales(nombre: String): String =
    nombre.trim().split(" ")
        .filter { it.isNotBlank() }
        .take(2)
        .map { it.first().uppercaseChar() }
        .joinToString("")
        .ifEmpty { "?" }

@Composable
fun MainScreen(
    onCerrarSesion: () -> Unit,
    vm: MonitoreoViewModel = viewModel()
) {
    val sesion by SessionManager.sesion.collectAsState()
    val nombre = sesion?.usuario?.nombre.orEmpty()
    val rol = sesion?.usuario?.rol ?: Rol.TECNICO
    val nav = rememberNavController()
    val entradaActual by nav.currentBackStackEntryAsState()
    val rutaActual = entradaActual?.destination?.route

    val estadoAlertas by vm.alertas.collectAsState()
    val estadoCuarteles by vm.cuarteles.collectAsState()
    val estadoSistemas by vm.sistemas.collectAsState()
    val estadoResumen by vm.resumen.collectAsState()
    val enCurso by vm.enCurso.collectAsState()
    val snackbarHostState = remember { SnackbarHostState() }

    // Cada mensaje del ViewModel ("Actuador actualizado", errores...) se muestra una vez.
    LaunchedEffect(Unit) {
        vm.mensajes.collect { snackbarHostState.showSnackbar(it) }
    }
    val contexto = LocalContext.current

    // Android 13+ exige pedir el permiso de notificaciones en tiempo de ejecución.
    val pedirPermiso = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { }
    LaunchedEffect(Unit) {
        if (Build.VERSION.SDK_INT >= 33) pedirPermiso.launch(Manifest.permission.POST_NOTIFICATIONS)
    }

    // Cuando el ViewModel avisa de una alerta crítica nueva, se muestra la notificación.
    LaunchedEffect(rol) {
        vm.alertasParaNotificar.collect { alerta ->
            NotificadorAlertas.mostrar(contexto, alerta, rol)
        }
    }
    val alertas = estadoAlertas.datos.orEmpty()
    val cuarteles = estadoCuarteles.datos.orEmpty()
    val sistemas = estadoSistemas.datos.orEmpty()
    // Hay error pero aún tenemos datos viejos: se muestra el banner "últimas lecturas".
    val desactualizado = estadoCuarteles.error != null && estadoCuarteles.datos != null
    val actualizadoEn = estadoCuarteles.actualizadoEn
    val alertasActivas = alertas.count { it.estado != EstadoGestion.RESUELTA }
    val iniciales = remember(nombre) { iniciales(nombre) }

    val tabs = remember(rol) { tabsPara(rol).map { it.aDestino() } }

    fun irATab(ruta: String) {
        nav.navigate(ruta) {
            popUpTo(rutaInicial(rol)) { inclusive = false }
            launchSingleTop = true
        }
    }
    // Segunda capa de seguridad: si por cualquier motivo se llega a una ruta no permitida, se redirige.
    LaunchedEffect(rutaActual, rol) {
        if (rutaActual != null && !puedeAcceder(rol, rutaActual)) {
            irATab(rutaInicial(rol))
        }
    }

    Scaffold(
        containerColor = FondoApp,
        snackbarHost = { SnackbarHost(snackbarHostState) },
        bottomBar = {
            // El perfil se abre desde la barra superior y no muestra la barra inferior.
            if (rutaActual != RutasMain.PERFIL) {
                BarraInferior(tabs, rutaActual, alertasActivas, onSeleccionar = ::irATab)
            }
        }
    ) { padding ->
        NavHost(
            navController = nav,
            startDestination = rutaInicial(rol),
            modifier = Modifier.padding(padding)
        ) {

            composable(RutasMain.HOME) {
                if (estadoCuarteles.datos == null) {
                    PantallaSinDatos(
                        titulo = "Inicio", rol = rol, iniciales = iniciales,
                        onPerfil = { nav.navigate(RutasMain.PERFIL) },
                        cargando = estadoCuarteles.cargando, error = estadoCuarteles.error,
                        onReintentar = vm::cargarTodo
                    )
                } else {
                    HomeScreen(
                        rol = rol,
                        iniciales = iniciales,
                        cuarteles = cuarteles,
                        sistemas = sistemas,
                        alertasActivas = alertasActivas,
                        actualizadoEn = actualizadoEn,
                        desactualizado = desactualizado,
                        onPerfil = { nav.navigate(RutasMain.PERFIL) },
                        onIrAlertas = { irATab(RutasMain.ALERTAS) },
                        onAbrirCuartel = { nav.navigate(RutasMain.cuartel(it)) }
                    )
                }
            }

            composable(RutasMain.CUARTELES) {
                if (estadoCuarteles.datos == null) {
                    PantallaSinDatos(
                        titulo = "Cuarteles", rol = rol, iniciales = iniciales,
                        onPerfil = { nav.navigate(RutasMain.PERFIL) },
                        cargando = estadoCuarteles.cargando, error = estadoCuarteles.error,
                        onReintentar = vm::cargarTodo
                    )
                } else {
                    CuartelesScreen(
                        rol = rol,
                        iniciales = iniciales,
                        cuarteles = cuarteles,
                        actualizadoEn = actualizadoEn,
                        desactualizado = desactualizado,
                        onPerfil = { nav.navigate(RutasMain.PERFIL) },
                        onAbrirCuartel = { nav.navigate(RutasMain.cuartel(it)) }
                    )
                }

            }

            composable(RutasMain.RESUMEN) {
                ResumenScreen(
                    estado = estadoResumen,
                    iniciales = iniciales,
                    rol = rol,
                    onPerfil = { nav.navigate(RutasMain.PERFIL) },
                    onReintentar = vm::cargarTodo
                )
            }

            composable(
                route = RutasMain.CUARTEL,
                arguments = listOf(navArgument("id") { type = NavType.IntType })
            ) { entrada ->
                val id = entrada.arguments?.getInt("id") ?: 0
                val cuartel = cuarteles.firstOrNull { it.id == id }
                if (cuartel != null) {
                    CuartelDetalleScreen(
                        cuartel = cuartel,
                        alertas = alertas.filter { it.cuartelId == id && it.estado != EstadoGestion.RESUELTA },
                        rol = rol,
                        desactualizado = desactualizado,
                        actualizadoEn = actualizadoEn,
                        enCurso = enCurso,
                        onCambiarActuador = vm::cambiarEstadoActuador,
                        onCambiarSensor = vm::cambiarEstadoSensor,
                        onAtras = { nav.popBackStack() },
                        onAbrirAlerta = { nav.navigate(RutasMain.alerta(it)) }
                    )
                }
            }

            composable(RutasMain.ALERTAS) {
                if (estadoCuarteles.datos == null) {
                    PantallaSinDatos(
                        titulo = "Alertas", rol = rol, iniciales = iniciales,
                        onPerfil = { nav.navigate(RutasMain.PERFIL) },
                        cargando = estadoCuarteles.cargando, error = estadoCuarteles.error,
                        onReintentar = vm::cargarTodo
                    )
                } else {
                    AlertasScreen(
                        rol = rol,
                        iniciales = iniciales,
                        alertas = alertas,
                        desactualizado = desactualizado,
                        actualizadoEn = actualizadoEn,
                        onPerfil = { nav.navigate(RutasMain.PERFIL) },
                        onAbrirAlerta = { nav.navigate(RutasMain.alerta(it)) }
                    )
                }
            }

            composable(
                route = RutasMain.ALERTA,
                arguments = listOf(navArgument("id") { type = NavType.IntType })
            ) { entrada ->
                val id = entrada.arguments?.getInt("id") ?: 0
                val alerta = alertas.firstOrNull { it.id == id }
                if (alerta != null) {
                    AlertaDetalleScreen(
                        alerta = alerta,
                        rol = rol,
                        onAtras = { nav.popBackStack() }
                    )
                }
            }

            composable(RutasMain.PERFIL) {
                PerfilScreen(
                    nombre = nombre,
                    iniciales = iniciales,
                    rol = rol,
                    onAtras = { nav.popBackStack() },
                    onCerrarSesion = onCerrarSesion
                )
            }
        }
    }
}

@Composable
private fun BarraInferior(
    tabs: List<DestinoTab>,
    rutaActual: String?,
    alertasActivas: Int,
    onSeleccionar: (String) -> Unit
) {
    NavigationBar(containerColor = FondoNav) {
        tabs.forEach { tab ->
            val seleccionada = rutaActual?.startsWith(tab.prefijo) == true
            val badge = if (tab.ruta == RutasMain.ALERTAS) alertasActivas else 0

            NavigationBarItem(
                selected = seleccionada,
                onClick = { onSeleccionar(tab.ruta) },
                icon = {
                    if (badge > 0) {
                        BadgedBox(badge = {
                            Badge(containerColor = RojoCritico, contentColor = Color.White) { Text(badge.toString()) }
                        }) {
                            Icon(tab.icono, contentDescription = tab.etiqueta)
                        }
                    } else {
                        Icon(tab.icono, contentDescription = tab.etiqueta)
                    }
                },
                label = { Text(tab.etiqueta, fontSize = 12.sp) },
                colors = NavigationBarItemDefaults.colors(
                    indicatorColor = VerdeContenedor,
                    selectedIconColor = VerdeTexto,
                    selectedTextColor = VerdeTexto,
                    unselectedIconColor = Color(0xFF586257),
                    unselectedTextColor = Color(0xFF586257)
                )
            )
        }
    }
}
