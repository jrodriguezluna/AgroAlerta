package com.example.agroalerta.ui.main

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.agroalerta.data.model.Alerta
import com.example.agroalerta.data.model.Cuartel
import com.example.agroalerta.data.model.EstadoEquipo
import com.example.agroalerta.data.model.EstadoOperativo
import com.example.agroalerta.data.model.ResumenPredio
import com.example.agroalerta.data.model.Sistema
import com.example.agroalerta.data.repository.MonitoreoRepository
import com.example.agroalerta.data.repository.Repositorios
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import com.example.agroalerta.data.model.EstadoGestion
import com.example.agroalerta.data.model.Severidad
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.receiveAsFlow

/** Estado de una carga de datos (si es que ya hay)*/
data class Cargable<T>(
    val datos: T? = null,
    val cargando: Boolean = false,
    val error: String? = null,
    val actualizadoEn: String? = null
)

class MonitoreoViewModel(
    private val repositorio: MonitoreoRepository = Repositorios.monitoreo
) : ViewModel() {

    private val _cuarteles = MutableStateFlow(Cargable<List<Cuartel>>(cargando = true))
    val cuarteles: StateFlow<Cargable<List<Cuartel>>> = _cuarteles.asStateFlow()

    private val _sistemas = MutableStateFlow(Cargable<List<Sistema>>(cargando = true))
    val sistemas: StateFlow<Cargable<List<Sistema>>> = _sistemas.asStateFlow()

    private val _alertas = MutableStateFlow(Cargable<List<Alerta>>(cargando = true))
    val alertas: StateFlow<Cargable<List<Alerta>>> = _alertas.asStateFlow()

    private val _resumen = MutableStateFlow(Cargable<ResumenPredio>(cargando = true))
    val resumen: StateFlow<Cargable<ResumenPredio>> = _resumen.asStateFlow()

    /** Lo que se esta guardando ahora ("sensor-3", "actuador-67"), para mostrar el progreso. */
    private val _enCurso = MutableStateFlow<Set<String>>(emptySet())
    val enCurso: StateFlow<Set<String>> = _enCurso.asStateFlow()

    /** Mensajes de una sola vez (exito o error) para mostrar en un Snackbar. */
    private val _mensajes = MutableSharedFlow<String>()
    val mensajes: SharedFlow<String> = _mensajes.asSharedFlow()

    /** Ids de alertas que ya avisamos, para no notificar dos veces la misma. */
    private val yaNotificadas = mutableSetOf<Int>()

    /** Alertas críticas nuevas que la pantalla debe mostrar como notificación. */
    private val _alertasParaNotificar = Channel<Alerta>(Channel.BUFFERED)
    val alertasParaNotificar: Flow<Alerta> = _alertasParaNotificar.receiveAsFlow()

    init {
        cargarTodo()

        // Cada vez que cambia la lista de alertas, buscamos críticas nuevas que no hayamos avisado.
        viewModelScope.launch {
            _alertas.collect { estado ->
                estado.datos.orEmpty()
                    .filter { it.severidad == Severidad.CRITICA && it.estado == EstadoGestion.NUEVA }
                    .filter { yaNotificadas.add(it.id) } // add devuelve true solo si era nueva
                    .forEach { _alertasParaNotificar.send(it) }
            }
        }

        // Sondeo: se vuelve a pedir todo cada 20 segundos mientras la app esté abierta.
        viewModelScope.launch {
            while (true) {
                delay(20_000)
                cargarTodo()
            }
        }
    }

    fun cargarTodo() {
        cargar(_cuarteles) { repositorio.cuarteles() }
        cargar(_sistemas) { repositorio.sistemas() }
        cargar(_alertas) { repositorio.alertas() }
        cargar(_resumen) { repositorio.resumen() }
    }

    /** Si falla converva los datos anteriores y solo agrega el error. */
    private fun <T> cargar(destino: MutableStateFlow<Cargable<T>>, pedir: suspend () -> Result<T>) {
        viewModelScope.launch {
            destino.update { it.copy(cargando = true, error = null) }
            pedir()
                .onSuccess { datos ->
                    destino.value = Cargable(datos = datos, actualizadoEn = horaActual())
                }
                .onFailure { e ->
                    destino.update { it.copy(cargando = false, error = e.message ?: "Error desconocido") }
                }
        }
    }

    /** Supervisor: enciende o apaga un actuador. */
    fun cambiarEstadoActuador(id: Int, estado: EstadoEquipo) {
        ejecutar("actuador-$id", "Actuador actualizado") {
            repositorio.cambiarEstadoActuador(id, estado).map { }
        }
    }

    /** Tecnico: cambia el estado operativo de un sensor. */
    fun cambiarEstadoSensor(id: Int, estado: EstadoOperativo) {
        ejecutar("sensor-$id", "Sensor actualizado") {
            repositorio.cambiarEstadoSensor(id, estado).map { }
        }
    }

    private fun ejecutar(clave: String, exito: String, accion: suspend () -> Result<Unit>) {
        if (clave in _enCurso.value) return
        viewModelScope.launch {
            _enCurso.update { it + clave }
            accion()
                .onSuccess {
                    _mensajes.emit(exito)
                    cargarTodo()
                }
                .onFailure { _mensajes.emit(it.message ?: "No se pudo guardar el cambio") }
            _enCurso.update { it - clave }
        }
    }

    private fun horaActual(): String =
        SimpleDateFormat("HH:mm", Locale.getDefault()).format(Date())
}