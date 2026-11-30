package com.example.agroalerta.data.remote.dto

import com.example.agroalerta.data.model.EstadoEquipo
import com.example.agroalerta.data.model.EstadoOperativo

data class LoginRequestDto(
    val email: String,
    val password: String
)

data class RegistroRequestDto(
    val nombre: String,
    val email: String,
    val password: String,
    val telefono: String,
    val rol: String
)

data class AuthResponseDto(
    val token: String,
    val usuario: UsuarioDto
)

data class UsuarioDto(
    val id: Int,
    val nombre: String,
    val email: String,
    val rol: String,
    val telefono: String? = null
)

data class CuartelDto(
    val id: Int,
    val nombre: String,
    val estacion: String,
    val estado: String,
    val resumenSupervisor: String? = null,
    val sensores: List<SensorDto>,
    val actuadores: List<ActuadorDto>
)

data class SensorDto(
    val id: Int,
    val tipo: String,
    val nombre: String,
    val valor: String,
    val unidad: String,
    val estado: String,
    val estadoOperativo: String,
    val umbral: String,
    val tendencia: String,
    val historial: List<Float>
)

data class ActuadorDto(
    val id: Int,
    val nombre: String,
    val tipo: String,
    val estado: String
)

data class SistemaDto(
    val tipo: String,
    val nombre: String,
    val valor: String,
    val unidad: String,
    val estado: String,
    val porcentaje: Float? = null
)

data class AccionSugeridaDto(
    val titulo: String,
    val detalleSupervisor: String,
    val detalleTecnico: String
)

data class AlertaDto(
    val id: Int,
    val titulo: String,
    val tipo: String,
    val severidad: String,
    val estado: String,
    val cuartelId: Int?,
    val ubicacion: String,
    val dia: String,
    val hora: String,
    val descripcion: String,
    val avisoTecnico: String,
    val instruccionTecnico: String,
    val valorMedido: String?,
    val umbral: String?,
    val unidad: String = "",
    val accion: AccionSugeridaDto?,
    val detectadaA: String,
    val notificadaA: String,
    val revisadaPor: String? = null,
    val revisadaA: String? = null,
    val resueltaA: String? = null
)

data class ConteoCuartelesDto(
    val total: Int,
    val normal: Int,
    val precaucion: Int,
    val critico: Int
)

data class ConteoSensoresDto(
    val total: Int,
    val ok: Int,
    val mantencion: Int,
    val error: Int
)

data class ConteoActuadoresDto(
    val total: Int,
    val encendidos: Int,
    val apagados: Int,
    val otros: Int
)

data class PromediosDto(
    val humedadSuelo: Double?,
    val temperatura: Double?
)

data class ResumenPredioDto(
    val cuarteles: ConteoCuartelesDto,
    val sensores: ConteoSensoresDto,
    val actuadores: ConteoActuadoresDto,
    val alertasActivas: Int,
    val estanquePct: Double,
    val promedios: PromediosDto
)

data class CambiarEstadoSensorRequestDto(
    val estadoOperativo: EstadoOperativo
)

data class CambiarEstadoActuadorRequestDto(
    val estado: EstadoEquipo
)
