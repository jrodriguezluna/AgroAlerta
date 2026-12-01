package com.example.agroalerta.data.repository

import com.example.agroalerta.data.local.Rol
import com.example.agroalerta.data.model.Usuario
import com.example.agroalerta.data.remote.ApiClient
import com.example.agroalerta.data.remote.ApiService
import com.example.agroalerta.data.remote.aModelo
import com.example.agroalerta.data.remote.dto.AuthResponseDto
import com.example.agroalerta.data.remote.dto.LoginRequestDto
import com.example.agroalerta.data.remote.dto.RegistroRequestDto
import com.example.agroalerta.data.session.SessionManager
import kotlinx.coroutines.CancellationException
import org.json.JSONException
import org.json.JSONObject
import retrofit2.HttpException
import java.io.IOException

class AuthRepository(
    private val api: ApiService = ApiClient.api
) {
    suspend fun login(email: String, password: String): Result<Usuario> =
        autenticar {
            api.login(
                LoginRequestDto(
                    email = email.trim().lowercase(),
                    password = password
                )
            )
        }

    suspend fun registro(
        nombre: String,
        email: String,
        password: String,
        telefono: String,
        rol: Rol
    ): Result<Usuario> = autenticar {
        api.registrar(
            RegistroRequestDto(
                nombre = nombre.trim(),
                email = email.trim().lowercase(),
                password = password,
                telefono = telefono.trim(),
                rol = rol.name
            )
        )
    }

    private suspend fun autenticar(
        solicitud: suspend () -> AuthResponseDto
    ): Result<Usuario> = try {
        val respuesta = solicitud()
        val usuario = respuesta.usuario.aModelo()
        SessionManager.guardar(respuesta.token, usuario)
        Result.success(usuario)
    } catch (error: CancellationException) {
        throw error
    } catch (error: HttpException) {
        Result.failure(IllegalStateException(mensajeHttp(error), error))
    } catch (error: IOException) {
        Result.failure(IllegalStateException("Sin conexión con el servidor", error))
    } catch (error: Exception) {
        Result.failure(error)
    }

    private fun mensajeHttp(error: HttpException): String {
        if (error.code() == 401) return "Correo o contraseña incorrectos"
        if (error.code() == 409) return "Ese correo ya está registrado"

        val json = try {
            error.response()?.errorBody()?.string()
        } catch (_: IOException) {
            null
        } ?: return "Error del servidor"
        return try {
            JSONObject(json).optString("error").takeIf(String::isNotBlank)
                ?: "Error del servidor"
        } catch (_: JSONException) {
            "Error del servidor"
        }
    }
}
