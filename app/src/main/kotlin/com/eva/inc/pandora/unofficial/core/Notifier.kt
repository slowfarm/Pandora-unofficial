package com.eva.inc.pandora.unofficial.core

import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build

/**
 * Системные уведомления о результате действий: «Двигатель запущен»,
 * «Охрана снята» и т.п. Показываются, когда приложение свёрнуто (или всегда),
 * чтобы результат команды не терялся, даже если пользователь не смотрит на экран.
 */
class Notifier(private val context: Context) {

    private val manager: NotificationManager? =
        context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager

    init {
        createChannel()
    }

    private fun createChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                CHANNEL_ID,
                "Команды и события",
                NotificationManager.IMPORTANCE_DEFAULT,
            ).apply {
                description = "Результаты команд и изменения состояния автомобиля"
            }
            manager?.createNotificationChannel(channel)
        }
    }

    /**
     * Показывает системное уведомление. Если нет прав (Android 13+), молча
     * ничего не делает — приложение всё равно покажет свой тост на экране.
     */
    fun notify(title: String, text: String) {
        val nm = manager ?: return
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            if (context.checkSelfPermission(android.Manifest.permission.POST_NOTIFICATIONS)
                != android.content.pm.PackageManager.PERMISSION_GRANTED
            ) {
                return
            }
        }
        val intent = context.packageManager.getLaunchIntentForPackage(context.packageName)
            ?.addFlags(Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP)
        val pending = if (intent != null) {
            PendingIntent.getActivity(
                context,
                0,
                intent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
            )
        } else {
            null
        }
        val notification = android.app.Notification.Builder(context, CHANNEL_ID)
            .setSmallIcon(com.eva.inc.pandora.unofficial.R.drawable.ic_stat_alarm)
            .setContentTitle(title)
            .setContentText(text)
            .setAutoCancel(true)
            .apply { if (pending != null) setContentIntent(pending) }
            .build()
        nm.notify(NOTIFICATION_ID, notification)
    }

    private companion object {
        const val CHANNEL_ID = "pandora_actions"
        const val NOTIFICATION_ID = 1001
    }
}
