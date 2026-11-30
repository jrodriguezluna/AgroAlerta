package com.example.agroalerta.ui.navigation

import com.example.agroalerta.data.local.Rol

enum class Pestana(val ruta: String) {
    INICIO("home"),
    RESUMEN("resumen"),
    CUARTELES("cuarteles"),
    ALERTAS("alertas")
}

fun tabsPara(rol: Rol): List<Pestana> = when (rol) {
    Rol.TECNICO, Rol.SUPERVISOR -> listOf(
        Pestana.INICIO,
        Pestana.CUARTELES,
        Pestana.ALERTAS
    )
    Rol.GERENTE -> listOf(Pestana.RESUMEN, Pestana.ALERTAS)
}

fun rutaInicial(rol: Rol): String = when (rol) {
    Rol.GERENTE -> Pestana.RESUMEN.ruta
    Rol.TECNICO, Rol.SUPERVISOR -> Pestana.INICIO.ruta
}

fun puedeAcceder(rol: Rol, ruta: String): Boolean {
    val rutaNormalizada = ruta.substringBefore('?').trimEnd('/')
    return when {
        rutaNormalizada == Pestana.RESUMEN.ruta -> rol == Rol.GERENTE
        rutaNormalizada == Pestana.INICIO.ruta ||
            rutaNormalizada == Pestana.CUARTELES.ruta ||
            rutaNormalizada == "cuartel/{id}" ||
            rutaNormalizada.startsWith("cuartel/") -> rol != Rol.GERENTE
        rutaNormalizada == Pestana.ALERTAS.ruta ||
            rutaNormalizada == "alerta/{id}" ||
            rutaNormalizada.startsWith("alerta/") ||
            rutaNormalizada == "perfil" -> true
        else -> false
    }
}
