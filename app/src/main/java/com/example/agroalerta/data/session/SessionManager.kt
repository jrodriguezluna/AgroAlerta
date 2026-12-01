package com.example.agroalerta.data.session

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.agroalerta.data.local.Rol
import com.example.agroalerta.data.model.Usuario
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

private val Context.sessionDataStore: DataStore<Preferences> by
    preferencesDataStore(name = "agroalerta_session")

data class Sesion(
    val token: String?,
    val usuario: Usuario
)

object SessionManager {
    private val tokenKey = stringPreferencesKey("token")
    private val idKey = intPreferencesKey("usuario_id")
    private val nombreKey = stringPreferencesKey("usuario_nombre")
    private val emailKey = stringPreferencesKey("usuario_email")
    private val rolKey = stringPreferencesKey("usuario_rol")
    private val telefonoKey = stringPreferencesKey("usuario_telefono")

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val _cargada = MutableStateFlow(false)
    private val _sesion = MutableStateFlow<Sesion?>(null)
    private val _motivoCierre = MutableStateFlow<String?>(null)

    @Volatile
    private var dataStore: DataStore<Preferences>? = null

    @Volatile
    private var cachedToken: String? = null

    val cargada: StateFlow<Boolean> = _cargada.asStateFlow()
    val sesion: StateFlow<Sesion?> = _sesion.asStateFlow()
    val motivoCierre: StateFlow<String?> = _motivoCierre.asStateFlow()

    @Synchronized
    fun inicializar(context: Context) {
        if (dataStore != null) return

        val store = context.applicationContext.sessionDataStore
        dataStore = store
        scope.launch {
            store.data.collect { preferences ->
                val usuarioId = preferences[idKey]
                val nombre = preferences[nombreKey]
                val email = preferences[emailKey]
                val rol = preferences[rolKey]?.let { valor ->
                    Rol.entries.firstOrNull { it.name == valor }
                }
                val usuario = if (usuarioId != null && nombre != null && email != null && rol != null) {
                    Usuario(
                        id = usuarioId,
                        nombre = nombre,
                        email = email,
                        rol = rol,
                        telefono = preferences[telefonoKey]
                    )
                } else {
                    null
                }
                val token = preferences[tokenKey]?.takeIf(String::isNotBlank)

                _sesion.value = usuario?.let { Sesion(token, it) }
                cachedToken = token
                _cargada.value = true
            }
        }
    }

    fun tokenActual(): String? = cachedToken

    fun limpiarMotivoCierre() {
        _motivoCierre.value = null
    }

    suspend fun guardar(token: String?, usuario: Usuario) {
        val store = requireDataStore()
        store.edit { preferences ->
            if (token.isNullOrBlank()) {
                preferences.remove(tokenKey)
            } else {
                preferences[tokenKey] = token
            }
            preferences[idKey] = usuario.id
            preferences[nombreKey] = usuario.nombre
            preferences[emailKey] = usuario.email
            preferences[rolKey] = usuario.rol.name
            if (usuario.telefono == null) {
                preferences.remove(telefonoKey)
            } else {
                preferences[telefonoKey] = usuario.telefono
            }
        }

        cachedToken = token?.takeIf(String::isNotBlank)
        _sesion.value = Sesion(cachedToken, usuario)
        _motivoCierre.value = null
        _cargada.value = true
    }

    suspend fun cerrarSesion(motivo: String? = null) {
        requireDataStore().edit { preferences ->
            preferences.remove(tokenKey)
            preferences.remove(idKey)
            preferences.remove(nombreKey)
            preferences.remove(emailKey)
            preferences.remove(rolKey)
            preferences.remove(telefonoKey)
        }

        cachedToken = null
        _sesion.value = null
        _motivoCierre.value = motivo
        _cargada.value = true
    }

    private fun requireDataStore(): DataStore<Preferences> =
        checkNotNull(dataStore) { "SessionManager debe inicializarse antes de usarse" }
}
