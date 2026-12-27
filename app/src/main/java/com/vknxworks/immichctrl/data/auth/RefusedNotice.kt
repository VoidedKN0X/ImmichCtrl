package com.vknxworks.immichctrl.data.auth

import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import androidx.core.app.NotificationCompat
import androidx.core.content.ContextCompat
import com.vknxworks.immichctrl.MainActivity
import com.vknxworks.immichctrl.R
import com.vknxworks.immichctrl.Strings
import com.vknxworks.immichctrl.container
import com.vknxworks.immichctrl.data.api.ImmichClient

/** Says once that Immich refused the saved sign-in, because everything in the background waits from then on. */
object RefusedNotice {
    private const val ID = 5100

    /** [channel]: the one of what has stopped. No name of anybody or a server in it, so it may be on the lock screen. */
    fun tell(context: Context, client: ImmichClient, channel: String) {
        val refused = context.container.sessions.refusedSignIns
        val nm = context.getSystemService(NotificationManager::class.java)
        // Notifications aren't allowed now: the next run looks again.
        if (refused.isTold(client) || !nm.areNotificationsEnabled()) return
        val open = Intent(context, MainActivity::class.java).setAction(Intent.ACTION_MAIN).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP)
        val text = Strings.str(R.string.refused_notice_text)
        nm.notify(
            ID,
            NotificationCompat.Builder(context, channel)
                .setSmallIcon(R.drawable.ic_notification)
                .setColor(ContextCompat.getColor(context, R.color.accent_text))
                .setContentTitle(Strings.str(R.string.refused_notice_title))
                .setContentText(text)
                .setStyle(NotificationCompat.BigTextStyle().bigText(text))
                .setCategory(NotificationCompat.CATEGORY_ERROR)
                .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
                .setContentIntent(PendingIntent.getActivity(context, ID, open, PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT))
                .build(),
        )
        refused.told(client)
    }

    fun cancel(context: Context) = context.getSystemService(NotificationManager::class.java).cancel(ID)
}
