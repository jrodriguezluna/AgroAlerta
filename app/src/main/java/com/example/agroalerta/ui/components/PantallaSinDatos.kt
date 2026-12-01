package com.example.agroalerta.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.agroalerta.data.local.Rol

/** Se muestra mientras no hay datos: cargando por primera vez, o fallo sin nada guardado. */
@Composable
fun PantallaSinDatos(
    titulo: String,
    rol: Rol,
    iniciales: String,
    onPerfil: () -> Unit,
    cargando: Boolean,
    error: String?,
    onReintentar: () -> Unit
) {
    Column(Modifier.fillMaxSize()) {
        // La barra se mantiene para poder abrir el perfil y cerrar sesión aunque falle el servidor.
        AgroTopBar(titulo = titulo, rol = rol, iniciales = iniciales, onPerfil = onPerfil)
        Column(
            modifier = Modifier.fillMaxSize().padding(24.dp),
            verticalArrangement = Arrangement.Center,
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            if (cargando) {
                CircularProgressIndicator()
            } else {
                Text(error ?: "No se pudieron cargar los datos", fontSize = 14.sp)
                Spacer(Modifier.height(12.dp))
                BotonContorno(texto = "Reintentar", onClick = onReintentar)
            }
        }
    }
}