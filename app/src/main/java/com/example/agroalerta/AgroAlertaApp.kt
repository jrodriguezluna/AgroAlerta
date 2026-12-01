package com.example.agroalerta

import android.app.Application
import android.app.NotificationChannel
import android.app.NotificationManager
import android.os.Build

class AgroAlertaApp : Application() {

    override fun onCreate() {
        super.onCreate()
        crearCanalAlertas()
    }

    private fun crearCanalAlertas() {
        // Los canales existen desde Android 8 (API 26). Nuestro minSdk es 24, por eso la comprobación.
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val canal = NotificationChannel(
                CANAL_ALERTAS,
                "Alertas críticas",
                NotificationManager.IMPORTANCE_HIGH
            )
            canal.description = "Avisos de alertas críticas del predio"
            getSystemService(NotificationManager::class.java).createNotificationChannel(canal)
        }
    }

    companion object {
        const val CANAL_ALERTAS = "alertas"
    }
}