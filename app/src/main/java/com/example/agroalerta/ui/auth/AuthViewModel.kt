package com.example.agroalerta.ui.auth

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.agroalerta.data.local.Rol
import com.example.agroalerta.data.model.Usuario
import com.example.agroalerta.data.repository.AuthRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

class AuthViewModel(
    private val repository: AuthRepository = AuthRepository()
) : ViewModel() {
    private val _cargando = MutableStateFlow(false)
    val cargando: StateFlow<Boolean> = _cargando.asStateFlow()

    private val _error = MutableStateFlow<String?>(null)
    val error: StateFlow<String?> = _error.asStateFlow()

    private val _eventoExito = MutableStateFlow<Usuario?>(null)
    val eventoExito: StateFlow<Usuario?> = _eventoExito.asStateFlow()

    fun login(email: String, password: String) {
        ejecutar { repository.login(email, password) }
    }

    fun registro(
        nombre: String,
        email: String,
        password: String,
        telefono: String,
        rol: Rol
    ) {
        ejecutar { repository.registro(nombre, email, password, telefono, rol) }
    }

    fun limpiarError() {
        _error.value = null
    }

    fun mostrarError(mensaje: String) {
        _error.value = mensaje
    }

    fun consumirEventoExito() {
        _eventoExito.value = null
    }

    private fun ejecutar(autenticar: suspend () -> Result<Usuario>) {
        if (_cargando.value) return
        viewModelScope.launch {
            _cargando.value = true
            _error.value = null
            _eventoExito.value = null
            try {
                autenticar()
                    .onSuccess { _eventoExito.value = it }
                    .onFailure { _error.value = it.message ?: "No se pudo completar la solicitud" }
            } finally {
                _cargando.value = false
            }
        }
    }
}
