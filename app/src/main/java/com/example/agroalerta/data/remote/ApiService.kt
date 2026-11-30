package com.example.agroalerta.data.remote

import com.example.agroalerta.data.model.EstadoEquipo
import com.example.agroalerta.data.model.EstadoOperativo
import com.example.agroalerta.data.remote.dto.ActuadorDto
import com.example.agroalerta.data.remote.dto.AlertaDto
import com.example.agroalerta.data.remote.dto.AuthResponseDto
import com.example.agroalerta.data.remote.dto.CambiarEstadoActuadorRequestDto
import com.example.agroalerta.data.remote.dto.CambiarEstadoSensorRequestDto
import com.example.agroalerta.data.remote.dto.CuartelDto
import com.example.agroalerta.data.remote.dto.LoginRequestDto
import com.example.agroalerta.data.remote.dto.RegistroRequestDto
import com.example.agroalerta.data.remote.dto.ResumenPredioDto
import com.example.agroalerta.data.remote.dto.SensorDto
import com.example.agroalerta.data.remote.dto.SistemaDto
import retrofit2.http.Body
import retrofit2.http.GET
import retrofit2.http.PATCH
import retrofit2.http.POST
import retrofit2.http.Path

interface ApiService {
    @POST("auth/login")
    suspend fun login(@Body request: LoginRequestDto): AuthResponseDto

    @POST("auth/registro")
    suspend fun registrar(@Body request: RegistroRequestDto): AuthResponseDto

    @GET("cuarteles")
    suspend fun obtenerCuarteles(): List<CuartelDto>

    @GET("sistemas")
    suspend fun obtenerSistemas(): List<SistemaDto>

    @PATCH("sensores/{id}/estado")
    suspend fun cambiarEstadoSensor(
        @Path("id") id: Int,
        @Body request: CambiarEstadoSensorRequestDto
    ): SensorDto

    @PATCH("actuadores/{id}/estado")
    suspend fun cambiarEstadoActuador(
        @Path("id") id: Int,
        @Body request: CambiarEstadoActuadorRequestDto
    ): ActuadorDto

    @GET("resumen")
    suspend fun obtenerResumen(): ResumenPredioDto

    @GET("alertas")
    suspend fun obtenerAlertas(): List<AlertaDto>
}
