package com.example.agroalerta.ui.resumen

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.example.agroalerta.data.local.Rol
import com.example.agroalerta.data.model.ResumenPredio
import com.example.agroalerta.ui.main.Cargable

@Composable
fun ResumenScreen(
    estado: Cargable<ResumenPredio>,
    iniciales: String,
    rol: Rol,
    onPerfil: () -> Unit,
    onReintentar: () -> Unit
) {
    // Versión provisoria: se completa en B5.
    Column(modifier = Modifier.fillMaxSize().padding(16.dp)) {
        Text("Resumen del predio")
        Text("Cuarteles: ${estado.datos?.cuarteles?.total ?: "—"}")
    }
}