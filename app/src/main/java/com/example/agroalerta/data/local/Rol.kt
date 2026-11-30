package com.example.agroalerta.data.local

enum class Rol { TECNICO, SUPERVISOR, GERENTE }

val Rol.etiqueta: String
    get() = when (this) {
        Rol.TECNICO -> "Técnico"
        Rol.SUPERVISOR -> "Supervisor"
        Rol.GERENTE -> "Gerente"
    }