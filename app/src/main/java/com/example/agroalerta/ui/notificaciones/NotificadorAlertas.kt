package com.example.agroalerta.ui.notificaciones

import android.Manifest
import android.annotation.SuppressLint
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.example.agroalerta.AgroAlertaApp
import com.example.agroalerta.MainActivity
import com.example.agroalerta.data.local.Rol
import com.example.agroalerta.data.model.Alerta

object NotificadorAlertas {

    // Número al que apuntan los botones SMS y Llamar. Pendiente de confirmar con el equipo.
    private const val CONTACTO_EMERGENCIA = "+56900000000"

    @SuppressLint("MissingPermission") // el permiso se comprueba a mano justo abajo
    fun mostrar(context: Context, alerta: Alerta, rol: Rol) {
        // Desde Android 13 hay que tener el permiso concedido; si no, no se notifica.
        if (Build.VERSION.SDK_INT >= 33 &&
            ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS)
            != PackageManager.PERMISSION_GRANTED
        ) return

        val flags = PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT

        // Al tocar la notificación se abre la app.
        val abrirApp = PendingIntent.getActivity(
            context, alerta.id,
            Intent(context, MainActivity::class.java).apply {
                this.flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
            },
            flags
        )

        // SMS y llamada abren la app del teléfono con el número ya puesto; el usuario decide enviar o marcar.
        val sms = PendingIntent.getActivity(
            context, alerta.id * 10 + 1,
            Intent(Intent.ACTION_SENDTO, Uri.parse("smsto:$CONTACTO_EMERGENCIA"))
                .putExtra("sms_body", "Alerta crítica: ${alerta.titulo} (${alerta.ubicacion})"),
            flags
        )
        val llamar = PendingIntent.getActivity(
            context, alerta.id * 10 + 2,
            Intent(Intent.ACTION_DIAL, Uri.parse("tel:$CONTACTO_EMERGENCIA")),
            flags
        )

        // El técnico ve un aviso simple; el supervisor y el gerente, la descripción completa.
        val detalle = if (rol == Rol.TECNICO) alerta.avisoTecnico else alerta.descripcion

        val notificacion = NotificationCompat.Builder(context, AgroAlertaApp.CANAL_ALERTAS)
            .setSmallIcon(android.R.drawable.ic_dialog_alert)
            .setContentTitle(alerta.titulo)
            .setContentText(alerta.ubicacion)
            .setStyle(NotificationCompat.BigTextStyle().bigText("${alerta.ubicacion}\n$detalle"))
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setAutoCancel(true)
            .setContentIntent(abrirApp)
            .addAction(0, "SMS", sms)
            .addAction(0, "Llamar", llamar)
            .build()

        NotificationManagerCompat.from(context).notify(alerta.id, notificacion)
    }
}