package com.example.agroalerta.ui.resumen

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.agroalerta.data.local.Rol
import com.example.agroalerta.data.model.ResumenPredio
import com.example.agroalerta.ui.components.AgroCard
import com.example.agroalerta.ui.components.AgroTopBar
import com.example.agroalerta.ui.components.BotonContorno
import com.example.agroalerta.ui.components.StaleBanner
import com.example.agroalerta.ui.main.Cargable
import java.util.Locale
import kotlin.math.roundToInt

@Composable
fun ResumenScreen(
    estado: Cargable<ResumenPredio>,
    iniciales: String,
    rol: Rol,
    onPerfil: () -> Unit,
    onReintentar: () -> Unit
) {
    Column(Modifier.fillMaxSize()) {
        AgroTopBar(
            titulo = "Resumen del predio",
            rol = rol,
            iniciales = iniciales,
            onPerfil = onPerfil
        )

        // Hay error, pero todavía tenemos datos viejos: los mostramos con un aviso.
        if (estado.error != null && estado.datos != null) {
            StaleBanner(hace = "Última actualización: ${estado.actualizadoEn ?: "sin registro"}")
        }

        when {
            estado.datos != null -> ContenidoResumen(estado.datos)
            estado.cargando -> Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                CircularProgressIndicator()
            }
            else -> Column(
                modifier = Modifier.fillMaxSize().padding(24.dp),
                verticalArrangement = Arrangement.Center,
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(estado.error ?: "No se pudo cargar el resumen", fontSize = 14.sp)
                Spacer(Modifier.height(12.dp))
                BotonContorno(texto = "Reintentar", onClick = onReintentar)
            }
        }
    }
}

@Composable
private fun ContenidoResumen(resumen: ResumenPredio) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        TarjetaResumen(
            titulo = "Cuarteles",
            principal = "${resumen.cuarteles.total}",
            detalle = listOf(
                "Normal" to "${resumen.cuarteles.normal}",
                "Precaución" to "${resumen.cuarteles.precaucion}",
                "Crítico" to "${resumen.cuarteles.critico}"
            )
        )
        TarjetaResumen(
            titulo = "Sensores",
            principal = "${resumen.sensores.total}",
            detalle = listOf(
                "OK" to "${resumen.sensores.ok}",
                "En mantención" to "${resumen.sensores.mantencion}",
                "Con error" to "${resumen.sensores.error}"
            )
        )
        TarjetaResumen(
            titulo = "Actuadores",
            principal = "${resumen.actuadores.total}",
            detalle = listOf(
                "Encendidos" to "${resumen.actuadores.encendidos}",
                "Apagados" to "${resumen.actuadores.apagados}",
                "Otros estados" to "${resumen.actuadores.otros}"
            )
        )
        TarjetaResumen(titulo = "Alertas activas", principal = "${resumen.alertasActivas}")
        TarjetaResumen(titulo = "Nivel del estanque", principal = "${resumen.estanquePct.roundToInt()} %")
        TarjetaResumen(
            titulo = "Promedios del predio",
            detalle = listOf(
                "Humedad de suelo" to resumen.promedios.humedadSuelo.formato("%"),
                "Temperatura" to resumen.promedios.temperatura.formato("°C")
            )
        )
    }
}

@Composable
private fun TarjetaResumen(
    titulo: String,
    principal: String? = null,
    detalle: List<Pair<String, String>> = emptyList()
) {
    AgroCard(modifier = Modifier.fillMaxWidth()) {
        Column(Modifier.padding(16.dp)) {
            Text(titulo, fontSize = 13.sp, fontWeight = FontWeight.Bold, color = Color(0xFF697369))
            if (principal != null) {
                Text(principal, fontSize = 28.sp, fontWeight = FontWeight.ExtraBold)
            }
            detalle.forEach { (nombre, valor) ->
                Row(
                    modifier = Modifier.fillMaxWidth().padding(top = 6.dp),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(nombre, fontSize = 13.sp)
                    Text(valor, fontSize = 13.sp, fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}

/** Un promedio puede no existir (null) si no hay sensores de ese tipo. */
private fun Double?.formato(unidad: String): String =
    if (this == null) "—" else String.format(Locale.getDefault(), "%.1f %s", this, unidad)