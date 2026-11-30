package com.example.agroalerta.data.repository

import com.example.agroalerta.data.remote.ApiClient

/**
 * USAR_API = false -> datos falsos en memoria
 * USAR_API = true -> servidor real
 */
object Repositorios {
    const val USAR_API = false

    val monitoreo: MonitoreoRepository by lazy {
        if (USAR_API) MonitoreoRepositoryRemoto(ApiClient.api) else MonitoreoRepositoryFalso()
    }
}