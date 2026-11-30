package com.example.agroalerta.data.repository

import com.example.agroalerta.data.model.Actuador
import com.example.agroalerta.data.model.Alerta
import com.example.agroalerta.data.model.Cuartel
import com.example.agroalerta.data.model.EstadoEquipo
import com.example.agroalerta.data.model.EstadoOperativo
import com.example.agroalerta.data.model.ResumenPredio
import com.example.agroalerta.data.model.Sensor
import com.example.agroalerta.data.model.Sistema
import com.example.agroalerta.data.remote.ApiService
import com.example.agroalerta.data.remote.aModelo
import com.example.agroalerta.data.remote.dto.CambiarEstadoActuadorRequestDto
import com.example.agroalerta.data.remote.dto.CambiarEstadoSensorRequestDto
import retrofit2.HttpException
import java.io.IOException
import kotlin.coroutines.cancellation.CancellationException

class MonitoreoRepositoryRemoto(private val api: ApiService) : MonitoreoRepository {

    override suspend fun cuarteles(): Result<List<Cuartel>> =
        llamar { api.obtenerCuarteles().map { it.aModelo() } }

    override suspend fun sistemas(): Result<List<Sistema>> =
        llamar { api.obtenerSistemas().map { it.aModelo() } }

    override suspend fun alertas(): Result<List<Alerta>> =
        llamar { api.obtenerAlertas().map { it.aModelo() } }

    override suspend fun resumen(): Result<ResumenPredio> =
        llamar { api.obtenerResumen().aModelo() }

    override suspend fun cambiarEstadoSensor(id: Int, estado: EstadoOperativo): Result<Sensor> =
        llamar { api.cambiarEstadoSensor(id, CambiarEstadoSensorRequestDto(estado)).aModelo() }

    override suspend fun cambiarEstadoActuador(id: Int, estado: EstadoEquipo): Result<Actuador> =
        llamar { api.cambiarEstadoActuador(id, CambiarEstadoActuadorRequestDto(estado)).aModelo() }

    /** Hace la llamada y traduce los errores a mensajes que entienda el usuario. */
    private suspend fun <T> llamar(bloque: suspend () -> T): Result<T> = try {
        Result.success(bloque())
    } catch (e: CancellationException) {
        throw e // si la pantalla se cierra y cancela la corrutina, no hay que tratarlo como error
    } catch (e: HttpException) {
        val mensaje = when (e.code()) {
            401 -> "Tu sesión expiró. Vuelve a iniciar sesión."
            403 -> "No tienes permiso para esta acción."
            else -> "El servidor respondió con un error (${e.code()})."
        }
        Result.failure(Exception(mensaje))
    } catch (e: IOException) {
        Result.failure(Exception("Sin conexión con el servidor."))
    } catch (e: Exception) {
        Result.failure(Exception("Ocurrió un error inesperado."))
    }
}