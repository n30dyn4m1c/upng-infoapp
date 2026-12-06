package app.upnghub.push

import android.Manifest
import android.annotation.SuppressLint
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import app.upnghub.MainActivity
import app.upnghub.R
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Shows notice notifications. Two channels, per the plan: Urgent (sound and heads-up) and
 * General (quiet). Students can change either in Android's settings.
 */
@Singleton
class NoticeNotifier @Inject constructor(
    @ApplicationContext private val context: Context,
) {
    fun createChannels() {
        val manager = context.getSystemService(NotificationManager::class.java) ?: return
        manager.createNotificationChannels(
            listOf(
                NotificationChannel(CHANNEL_URGENT, context.getString(R.string.channel_urgent), NotificationManager.IMPORTANCE_HIGH)
                    .apply { description = context.getString(R.string.channel_urgent_description) },
                NotificationChannel(CHANNEL_GENERAL, context.getString(R.string.channel_general), NotificationManager.IMPORTANCE_LOW)
                    .apply { description = context.getString(R.string.channel_general_description) },
            ),
        )
    }

    @SuppressLint("MissingPermission") // Checked just below; notify() also throws if it was revoked meanwhile.
    fun show(push: PushMessage) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
        ) {
            return
        }
        val open = Intent(Intent.ACTION_VIEW, Uri.parse(push.target), context, MainActivity::class.java)
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP)
        val pending = PendingIntent.getActivity(
            context,
            push.notificationId,
            open,
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
        )
        val notification = NotificationCompat.Builder(context, if (push.urgent) CHANNEL_URGENT else CHANNEL_GENERAL)
            .setSmallIcon(R.drawable.ic_stat_notice)
            .setColor(ContextCompat.getColor(context, R.color.notification_accent))
            .setContentTitle(push.title)
            .setContentText(push.body)
            .setStyle(NotificationCompat.BigTextStyle().bigText(push.body))
            .setCategory(NotificationCompat.CATEGORY_MESSAGE)
            .setPriority(if (push.urgent) NotificationCompat.PRIORITY_HIGH else NotificationCompat.PRIORITY_LOW)
            .setContentIntent(pending)
            .setAutoCancel(true)
            .build()
        try {
            NotificationManagerCompat.from(context).notify(push.notificationId, notification)
        } catch (_: SecurityException) {
            // Permission revoked between the check and the call.
        }
    }

    companion object {
        /** Also set as FCM's default channel in AndroidManifest.xml, for console-sent messages. */
        const val CHANNEL_GENERAL = "general"
        const val CHANNEL_URGENT = "urgent"
    }
}
