package com.gnav.band

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat

object BandNotifier {
    const val CHANNEL_ID = "band_nav_turns"
    private const val NOTIFY_ID_TURN = 1001

    fun ensureChannel(context: Context) {
        val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        if (manager.getNotificationChannel(CHANNEL_ID) != null) return

        val channel = NotificationChannel(
            CHANNEL_ID,
            context.getString(R.string.channel_turns_name),
            NotificationManager.IMPORTANCE_HIGH
        ).apply {
            description = context.getString(R.string.channel_turns_desc)
            enableVibration(true)
            setShowBadge(false)
        }
        manager.createNotificationChannel(channel)
    }

    fun postTurn(context: Context, title: String, body: String): Boolean {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            val granted = ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
            if (!granted) {
                BridgeState.log("Missing POST_NOTIFICATIONS permission")
                return false
            }
        }

        ensureChannel(context)
        val nm = NotificationManagerCompat.from(context)

        // Cancel first so Huawei Health treats each turn as a fresh alert for the Band 10.
        nm.cancel(NOTIFY_ID_TURN)

        val notification = NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_nav_arrow)
            .setContentTitle(title)
            .setContentText(body)
            .setStyle(NotificationCompat.BigTextStyle().bigText(body))
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setCategory(NotificationCompat.CATEGORY_NAVIGATION)
            .setOngoing(false)
            .setOnlyAlertOnce(false)
            .setAutoCancel(true)
            .build()

        nm.notify(NOTIFY_ID_TURN, notification)
        return true
    }

    fun clear(context: Context) {
        NotificationManagerCompat.from(context).cancel(NOTIFY_ID_TURN)
    }
}
