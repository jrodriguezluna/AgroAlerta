package com.example.agroalerta.data.remote

import com.example.agroalerta.data.local.Rol
import com.example.agroalerta.data.model.AccionSugerida
import com.example.agroalerta.data.model.Actuador
import com.example.agroalerta.data.model.Alerta
import com.example.agroalerta.data.model.ConteoActuadores
import com.example.agroalerta.data.model.ConteoCuarteles
import com.example.agroalerta.data.model.ConteoSensores
import com.example.agroalerta.data.model.Cuartel
import com.example.agroalerta.data.model.EstadoEquipo
import com.example.agroalerta.data.model.EstadoGestion
import com.example.agroalerta.data.model.EstadoOperativo
import com.example.agroalerta.data.model.EstadoSensor
import com.example.agroalerta.data.model.Promedios
import com.example.agroalerta.data.model.ResumenPredio
import com.example.agroalerta.data.model.Sensor
import com.example.agroalerta.data.model.Severidad
import com.example.agroalerta.data.model.Sistema
import com.example.agroalerta.data.model.Tendencia
import com.example.agroalerta.data.model.TipoAlerta
import com.example.agroalerta.data.model.TipoActuador
import com.example.agroalerta.data.model.TipoSensor
import com.example.agroalerta.data.model.TipoSistema
import com.example.agroalerta.data.model.Usuario
import com.example.agroalerta.data.remote.dto.AccionSugeridaDto
import com.example.agroalerta.data.remote.dto.ActuadorDto
import com.example.agroalerta.data.remote.dto.AlertaDto
import com.example.agroalerta.data.remote.dto.ConteoActuadoresDto
import com.example.agroalerta.data.remote.dto.ConteoCuartelesDto
import com.example.agroalerta.data.remote.dto.ConteoSensoresDto
import com.example.agroalerta.data.remote.dto.CuartelDto
import com.example.agroalerta.data.remote.dto.PromediosDto
import com.example.agroalerta.data.remote.dto.ResumenPredioDto
import com.example.agroalerta.data.remote.dto.SensorDto
import com.example.agroalerta.data.remote.dto.SistemaDto
import com.example.agroalerta.data.remote.dto.UsuarioDto

inline fun <reified T : Enum<T>> String.aEnum(): T? =
    enumValues<T>().firstOrNull { it.name.equals(trim(), ignoreCase = true) }

private inline fun <reified T : Enum<T>> String.aEnumOrThrow(campo: String): T =
    aEnum<T>() ?: throw IllegalArgumentException("Valor desconocido para $campo: $this")

fun UsuarioDto.aModelo(): Usuario = Usuario(
    id = id,
    nombre = nombre,
    email = email,
    rol = rol.aEnumOrThrow("rol"),
    telefono = telefono
)

fun SensorDto.aModelo(): Sensor = Sensor(
    id = id,
    tipo = tipo.aEnumOrThrow("tipo de sensor"),
    nombre = nombre,
    valor = valor,
    unidad = unidad,
    estado = estado.aEnumOrThrow("estado de sensor"),
    estadoOperativo = estadoOperativo.aEnumOrThrow("estado operativo"),
    umbral = umbral,
    tendencia = tendencia.aEnumOrThrow("tendencia"),
    historial = historial
)

fun ActuadorDto.aModelo(): Actuador = Actuador(
    id = id,
    nombre = nombre,
    tipo = tipo.aEnumOrThrow("tipo de actuador"),
    estado = estado.aEnumOrThrow("estado de actuador")
)

fun CuartelDto.aModelo(): Cuartel = Cuartel(
    id = id,
    nombre = nombre,
    estacion = estacion,
    estado = estado.aEnumOrThrow("estado de cuartel"),
    resumenSupervisor = resumenSupervisor,
    sensores = sensores.map(SensorDto::aModelo),
    actuadores = actuadores.map(ActuadorDto::aModelo)
)

fun SistemaDto.aModelo(): Sistema = Sistema(
    tipo = tipo.aEnumOrThrow("tipo de sistema"),
    nombre = nombre,
    valor = valor,
    unidad = unidad,
    estado = estado.aEnumOrThrow("estado de sistema"),
    porcentaje = porcentaje
)

fun AccionSugeridaDto.aModelo(): AccionSugerida = AccionSugerida(
    titulo = titulo,
    detalleSupervisor = detalleSupervisor,
    detalleTecnico = detalleTecnico
)

fun AlertaDto.aModelo(): Alerta = Alerta(
    id = id,
    titulo = titulo,
    tipo = tipo.aEnumOrThrow("tipo de alerta"),
    severidad = severidad.aEnumOrThrow("severidad"),
    estado = estado.aEnumOrThrow("estado de alerta"),
    cuartelId = cuartelId,
    ubicacion = ubicacion,
    dia = dia,
    hora = hora,
    descripcion = descripcion,
    avisoTecnico = avisoTecnico,
    instruccionTecnico = instruccionTecnico,
    valorMedido = valorMedido,
    umbral = umbral,
    unidad = unidad,
    accion = accion?.aModelo(),
    detectadaA = detectadaA,
    notificadaA = notificadaA,
    revisadaPor = revisadaPor,
    revisadaA = revisadaA,
    resueltaA = resueltaA
)

fun ResumenPredioDto.aModelo(): ResumenPredio = ResumenPredio(
    cuarteles = cuarteles.aModelo(),
    sensores = sensores.aModelo(),
    actuadores = actuadores.aModelo(),
    alertasActivas = alertasActivas,
    estanquePct = estanquePct,
    promedios = promedios.aModelo()
)

fun ConteoCuartelesDto.aModelo(): ConteoCuarteles = ConteoCuarteles(
    total = total,
    normal = normal,
    precaucion = precaucion,
    critico = critico
)

fun ConteoSensoresDto.aModelo(): ConteoSensores = ConteoSensores(
    total = total,
    ok = ok,
    mantencion = mantencion,
    error = error
)

fun ConteoActuadoresDto.aModelo(): ConteoActuadores = ConteoActuadores(
    total = total,
    encendidos = encendidos,
    apagados = apagados,
    otros = otros
)

fun PromediosDto.aModelo(): Promedios = Promedios(
    humedadSuelo = humedadSuelo,
    temperatura = temperatura
)
