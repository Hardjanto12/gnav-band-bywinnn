package com.gnav.band

import android.app.Notification
import android.service.notification.NotificationListenerService
import android.service.notification.StatusBarNotification

class MapsNotificationListener : NotificationListenerService() {

    private val throttler = NavigationThrottler()

    override fun onListenerConnected() {
        super.onListenerConnected()
        BandNotifier.ensureChannel(this)
        BridgeState.log("Listener connected")
    }

    override fun onNotificationPosted(sbn: StatusBarNotification?) {
        if (sbn == null || sbn.packageName != GOOGLE_MAPS_PACKAGE) return
        if (!BridgeState.isEnabled(this)) return

        // Only mirror active ongoing navigation notifications (ignore promos, reviews, etc.)
        if (!sbn.isOngoing) return

        val extras = sbn.notification.extras ?: return
        val title = extras.getCharSequence(Notification.EXTRA_TITLE)?.toString()
        val text = extras.getCharSequence(Notification.EXTRA_TEXT)?.toString()
        val subText = extras.getCharSequence(Notification.EXTRA_SUB_TEXT)?.toString()
        val bigText = extras.getCharSequence(Notification.EXTRA_BIG_TEXT)?.toString()

        val turn = TurnParser.parse(
            title = title,
            text = text,
            subText = subText,
            bigText = bigText
        )

        if (turn == null) {
            BridgeState.log("Maps ongoing notif had empty text extras")
            return
        }

        when (val decision = throttler.evaluate(turn)) {
            NavigationThrottler.Decision.SEND_NEW_MANEUVER,
            NavigationThrottler.Decision.SEND_DISTANCE_THRESHOLD -> {
                val style = BridgeState.getVisualStyle(this)
                val lang = BridgeState.getLanguage(this)
                val formattedTitle = turn.formatTitle(style, lang)
                val formattedBody = turn.formatBody(style, lang)
                val posted = BandNotifier.postTurn(this, formattedTitle, formattedBody)
                if (posted) {
                    BridgeState.log("SENT [$decision] $formattedTitle | ${turn.instruction}")
                }
            }
            NavigationThrottler.Decision.SKIP_DUPLICATE,
            NavigationThrottler.Decision.SKIP_COOLDOWN -> {
                // Intentionally quiet in log to avoid spamming every second
            }
        }
    }

    override fun onNotificationRemoved(sbn: StatusBarNotification?) {
        if (sbn == null || sbn.packageName != GOOGLE_MAPS_PACKAGE) return
        if (sbn.isOngoing) {
            throttler.reset()
            BandNotifier.clear(this)
            BridgeState.log("Navigation ended — throttler reset")
        }
    }

    companion object {
        const val GOOGLE_MAPS_PACKAGE = "com.google.android.apps.maps"
    }
}
