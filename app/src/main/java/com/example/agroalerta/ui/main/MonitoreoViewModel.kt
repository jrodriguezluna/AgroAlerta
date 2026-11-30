package com.example.agroalerta.ui.main

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.agroalerta.data.model.Alerta
import com.example.agroalerta.data.model.Cuartel
import com.example.agroalerta.data.model.EstadoGestion
import com.example.agroalerta.data.model.Sistema
import com.example.agroalerta.data.repository.MonitoreoRepository
import com.example.agroalerta.data.repository.MonitoreoRepositoryFalso
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * ViewModel compartido por todas las pantallas de monitoreo.
 * Hoy lee de [MonitoreoRepositoryFalso]; en la próxima entrega se reemplaza por la API (Retrofit).
 */
class MonitoreoViewModel : ViewModel() {

    private val repositorio: MonitoreoRepository = MonitoreoRepositoryFalso()

    private val _cuarteles = MutableStateFlow<List<Cuartel>>(emptyList())
    val cuarteles: StateFlow<List<Cuartel>> = _cuarteles.asStateFlow()

    private val _sistemas = MutableStateFlow<List<Sistema>>(emptyList())
    val sistemas: StateFlow<List<Sistema>> = _sistemas.asStateFlow()

    private val _alertas = MutableStateFlow<List<Alerta>>(emptyList())
    val alertas: StateFlow<List<Alerta>> = _alertas.asStateFlow()

    init {
        viewModelScope.launch {
            _cuarteles.value = repositorio.cuarteles().getOrThrow()
            _sistemas.value = repositorio.sistemas().getOrThrow()
            _alertas.value = repositorio.alertas().getOrThrow()
        }
    }

    /** Simula la conectividad intermitente: muestra el banner de "últimas lecturas". */
    private val _datosDesactualizados = MutableStateFlow(false)
    val datosDesactualizados: StateFlow<Boolean> = _datosDesactualizados.asStateFlow()

    fun alternarDatosDesactualizados() {
        _datosDesactualizados.update { !it }
    }

    /** Solo el supervisor llega a esta acción desde la UI. Deja registro de quién y cuándo. */
    fun marcarRevisada(idAlerta: Int, usuario: String) {
        val hora = SimpleDateFormat("HH:mm", Locale.getDefault()).format(Date())
        _alertas.update { lista ->
            lista.map { alerta ->
                if (alerta.id == idAlerta && alerta.estado == EstadoGestion.NUEVA) {
                    alerta.copy(estado = EstadoGestion.REVISADA, revisadaPor = usuario, revisadaA = hora)
                } else alerta
            }
        }
    }
}
