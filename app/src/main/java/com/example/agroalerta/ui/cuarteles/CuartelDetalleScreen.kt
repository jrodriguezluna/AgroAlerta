package com.example.agroalerta.ui.cuarteles

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.AcUnit
import androidx.compose.material.icons.rounded.Build
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.CloudOff
import androidx.compose.material.icons.rounded.Error
import androidx.compose.material.icons.rounded.PowerSettingsNew
import androidx.compose.material.icons.rounded.WaterDrop
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.agroalerta.data.local.Rol
import com.example.agroalerta.data.model.Actuador
import com.example.agroalerta.data.model.Alerta
import com.example.agroalerta.data.model.Cuartel
import com.example.agroalerta.data.model.EstadoEquipo
import com.example.agroalerta.data.model.EstadoSensor
import com.example.agroalerta.data.model.Sensor
import com.example.agroalerta.data.model.TipoActuador
import com.example.agroalerta.data.model.comoEstadoSensor
import com.example.agroalerta.ui.components.AgroCard
import com.example.agroalerta.ui.components.AgroTopBar
import com.example.agroalerta.ui.components.EncabezadoSeccion
import com.example.agroalerta.ui.components.IconoAlerta
import com.example.agroalerta.ui.components.Sparkline
import com.example.agroalerta.ui.components.StatusChip
import com.example.agroalerta.ui.components.colores
import com.example.agroalerta.ui.components.icono
import com.example.agroalerta.ui.components.paraRol
import com.example.agroalerta.ui.components.tituloResumen
import com.example.agroalerta.ui.components.visual
import com.example.agroalerta.ui.theme.ColoresAgro
import com.example.agroalerta.ui.theme.ColoresEstado
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Switch
import androidx.compose.material3.TextButton
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.foundation.clickable
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.RadioButton
import androidx.compose.ui.draw.alpha
import com.example.agroalerta.data.model.EstadoOperativo
import com.example.agroalerta.ui.components.Etiqueta
import com.example.agroalerta.ui.components.StaleBanner

@Composable
fun CuartelDetalleScreen(
    cuartel: Cuartel,
    alertas: List<Alerta>,
    rol: Rol,
    desactualizado: Boolean,
    actualizadoEn: String?,
    enCurso: Set<String>,
    onCambiarActuador: (Int, EstadoEquipo) -> Unit,
    onCambiarSensor: (Int, EstadoOperativo) -> Unit,
    onAtras: () -> Unit,
    onAbrirAlerta: (Int) -> Unit
) {
    val visual = cuartel.estado.visual(rol)

    Column(Modifier.fillMaxSize()) {
        AgroTopBar(titulo = cuartel.nombre, rol = rol, onAtras = onAtras)
        if (desactualizado) StaleBanner(compacto = true, hace = "Última actualización: ${actualizadoEn ?: "—"}")
        Column(
            modifier = Modifier
                .weight(1f)
                .verticalScroll(rememberScrollState())
                .padding(start = 16.dp, end = 16.dp, top = 16.dp, bottom = 24.dp)
        ) {
            // Resumen del cuartel
            AgroCard(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(15.dp),
                container = visual.colores.suave,
                borde = visual.colores.borde
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 15.dp, vertical = 13.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(Modifier.weight(1f)) {
                        Text(
                            cuartel.estacion.uppercase(),
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 0.8.sp,
                            color = visual.colores.texto.copy(alpha = 0.75f)
                        )
                        Text(
                            cuartel.estado.paraRol(rol).tituloResumen(),
                            fontSize = 15.sp,
                            fontWeight = FontWeight.Bold,
                            color = visual.colores.texto,
                            modifier = Modifier.padding(top = 3.dp)
                        )
                    }
                    StatusChip(cuartel.estado, rol)
                }
            }

            EncabezadoSeccion("Sensores", detalle = actualizadoEn?.let { "Actualizado a las $it" })
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                cuartel.sensores.forEach {
                    FilaSensor(
                        sensor = it,
                        rol = rol,
                        enCurso = "sensor-${it.id}" in enCurso,
                        onCambiarEstado = onCambiarSensor
                    )
                }
            }

            if (cuartel.actuadores.isNotEmpty()) {
                EncabezadoSeccion(
                    "Actuadores",
                    detalle = "${cuartel.actuadores.size} monitoreados"
                )
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    cuartel.actuadores.forEach {
                        FilaActuador(
                            actuador = it,
                            rol = rol,
                            enCurso = "actuador-${it.id}" in enCurso,
                            onCambiar = onCambiarActuador
                        )
                    }
                }
            }

            EncabezadoSeccion("Alertas de este cuartel")
            if (alertas.isEmpty()) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Icon(Icons.Rounded.CheckCircle, null, tint = Color(0xFF1F6B2D), modifier = Modifier.size(18.dp))
                    Text("Sin alertas activas en este cuartel", fontSize = 13.sp, color = Color(0xFF59635A))
                }
            } else {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    alertas.take(2).forEach { alerta ->
                        val colores = alerta.severidad.colores()
                        AgroCard(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(14.dp),
                            container = colores.suave,
                            borde = colores.borde,
                            onClick = { onAbrirAlerta(alerta.id) }
                        ) {
                            Row(
                                modifier = Modifier.padding(12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                IconoAlerta(alerta, tamano = 36)
                                Column(Modifier.weight(1f)) {
                                    Text(alerta.titulo, fontSize = 13.sp, fontWeight = FontWeight.Bold, color = colores.texto)
                                    Text(alerta.momento, fontSize = 11.sp, color = colores.texto.copy(alpha = 0.75f), modifier = Modifier.padding(top = 3.dp))
                                }
                                Icon(Icons.AutoMirrored.Rounded.KeyboardArrowRight, null, tint = colores.texto)
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun FilaActuador(
    actuador: Actuador,
    rol: Rol,
    enCurso: Boolean,
    onCambiar: (Int, EstadoEquipo) -> Unit
) {
    val (colores, icono) = aparienciaActuador(actuador)
    var confirmando by remember { mutableStateOf(false) }

    val encendido = actuador.estado == EstadoEquipo.ENCENDIDO
    // Solo se puede operar un equipo que está encendido o apagado. En falla, mantención o sin respuesta, no.
    val sePuedeOperar = actuador.estado == EstadoEquipo.ENCENDIDO || actuador.estado == EstadoEquipo.APAGADO
    val nuevoEstado = if (encendido) EstadoEquipo.APAGADO else EstadoEquipo.ENCENDIDO

    AgroCard(modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(14.dp)) {
        Row(
            modifier = Modifier.padding(11.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(35.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(colores.fondo),
                contentAlignment = Alignment.Center
            ) {
                Icon(icono, contentDescription = null, tint = colores.texto)
            }
            Text(actuador.nombre, modifier = Modifier.weight(1f), fontSize = 13.sp, fontWeight = FontWeight.Bold)
            StatusChip(
                estado = actuador.estado.comoEstadoSensor(),
                rol = rol,
                etiqueta = if (rol == Rol.SUPERVISOR) actuador.estado.etiqueta else null
            )
            if (rol == Rol.SUPERVISOR) {
                if (enCurso) {
                    CircularProgressIndicator(modifier = Modifier.size(24.dp), strokeWidth = 2.dp)
                } else {
                    Switch(
                        checked = encendido,
                        onCheckedChange = { confirmando = true },
                        enabled = sePuedeOperar
                    )
                }
            }
        }
    }

    if (confirmando) {
        AlertDialog(
            onDismissRequest = { confirmando = false },
            title = { Text(if (encendido) "¿Apagar equipo?" else "¿Encender equipo?") },
            text = { Text(actuador.nombre) },
            confirmButton = {
                TextButton(onClick = {
                    confirmando = false
                    onCambiar(actuador.id, nuevoEstado)
                }) { Text("Confirmar") }
            },
            dismissButton = { TextButton(onClick = { confirmando = false }) { Text("Cancelar") } }
        )
    }
}

private fun aparienciaActuador(actuador: Actuador): Pair<ColoresEstado, ImageVector> {
    val icono = when (actuador.tipo) {
        TipoActuador.ELECTROVALVULA -> Icons.Rounded.WaterDrop
        TipoActuador.BOMBA -> Icons.Rounded.PowerSettingsNew
        TipoActuador.TORRE_ANTIHELO -> Icons.Rounded.AcUnit
    }
    return when (actuador.estado) {
        EstadoEquipo.ENCENDIDO -> ColoresAgro.normal to icono
        EstadoEquipo.APAGADO -> ColoresAgro.apagado to icono
        EstadoEquipo.FALLA -> ColoresAgro.critico to Icons.Rounded.Error
        EstadoEquipo.MANTENCION -> ColoresAgro.mantencion to Icons.Rounded.Build
        EstadoEquipo.SIN_RESPUESTA -> ColoresAgro.sinDatos to Icons.Rounded.CloudOff
    }
}

@Composable
@OptIn(ExperimentalMaterial3Api::class)
private fun FilaSensor(
    sensor: Sensor,
    rol: Rol,
    enCurso: Boolean,
    onCambiarEstado: (Int, EstadoOperativo) -> Unit
    ) {
    var abierto by remember { mutableStateOf(false) }
    val tecnico = rol == Rol.TECNICO
    val supervisor = rol == Rol.SUPERVISOR
    val critico = sensor.estado == EstadoSensor.CRITICO
    val colorTendencia = when (sensor.estado) {
        EstadoSensor.CRITICO -> Color(0xFFA32329)
        EstadoSensor.PRECAUCION -> Color(0xFF8A6000)
        else -> Color(0xFF4F6B52)
    }

    AgroCard(
        modifier = Modifier
            .fillMaxWidth()
            .alpha(if (sensor.estadoOperativo == EstadoOperativo.OK) 1f else 0.55f),
        shape = RoundedCornerShape(14.dp)
    ) {
        Row(
            modifier = Modifier.padding(11.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(35.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(Color(0xFFE5F2E2)),
                contentAlignment = Alignment.Center
            ) {
                Icon(sensor.tipo.icono(), contentDescription = null, tint = Color(0xFF266E30))
            }

            Column(Modifier.weight(1f)) {
                Text(sensor.nombre, fontSize = 13.sp, fontWeight = FontWeight.Bold)
                if (supervisor) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            "Umbral",
                            fontSize = 11.sp,
                            color = ColoresAgro.normal.texto,
                            fontWeight = FontWeight.Bold
                        )
                        Text(": ${sensor.umbral}", fontSize = 11.sp, color = Color(0xFF737D73))
                    }
                }
            }

            if (supervisor) {
                Column(horizontalAlignment = Alignment.End) {
                    Row(verticalAlignment = Alignment.Bottom) {
                        Text(
                            sensor.valor,
                            fontSize = 18.sp,
                            fontWeight = FontWeight.ExtraBold,
                            color = if (critico) Color(0xFFA32329) else Color(0xFF1A1C19)
                        )
                        if (sensor.unidad.isNotEmpty()) {
                            Text(" ${sensor.unidad}", fontSize = 11.sp, color = Color(0xFF677268), modifier = Modifier.padding(bottom = 2.dp))
                        }
                    }
                    if (sensor.historial.size > 1) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text(sensor.tendencia.simbolo, fontSize = 13.sp, fontWeight = FontWeight.ExtraBold, color = colorTendencia)
                            Sparkline(sensor.historial, colorTendencia)
                        }
                    }
                    Spacer(Modifier.height(3.dp))
                    StatusChip(sensor.estado, rol, compacto = true)
                }
            } else {
                Column(horizontalAlignment = Alignment.End, verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    StatusChip(sensor.estado, rol)
                    if (tecnico) {
                        if (enCurso) {
                            CircularProgressIndicator(modifier = Modifier.size(20.dp), strokeWidth = 2.dp)
                        } else {
                            Etiqueta(
                                texto = sensor.estadoOperativo.etiqueta,
                                colores = when (sensor.estadoOperativo) {
                                    EstadoOperativo.OK -> ColoresAgro.normal
                                    EstadoOperativo.MANTENCION -> ColoresAgro.mantencion
                                    EstadoOperativo.ERROR -> ColoresAgro.critico
                                },
                                modifier = Modifier.clickable { abierto = true },
                                compacta = true
                            )
                        }
                    }
                }
            }
        }

        if (abierto) {
            // Se elige primero y se guarda después: tocar una opción no manda nada al servidor.
            var elegido by remember { mutableStateOf(sensor.estadoOperativo) }
            ModalBottomSheet(onDismissRequest = { abierto = false }) {
                Column(Modifier.padding(horizontal = 16.dp, vertical = 8.dp)) {
                    Text("Estado de ${sensor.nombre}", fontSize = 16.sp, fontWeight = FontWeight.Bold)
                    EstadoOperativo.entries.forEach { opcion ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { elegido = opcion }
                                .padding(vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            RadioButton(selected = elegido == opcion, onClick = { elegido = opcion })
                            Text(opcion.etiqueta)
                        }
                    }
                    Button(
                        onClick = {
                            abierto = false
                            onCambiarEstado(sensor.id, elegido)
                        },
                        enabled = elegido != sensor.estadoOperativo,
                        modifier = Modifier.fillMaxWidth().padding(top = 8.dp, bottom = 16.dp)
                    ) { Text("Guardar") }
                }
            }
        }
    }
}
