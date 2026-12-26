package com.xiaoxlh.holerord.sync

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.xiaoxlh.holerord.MainActivity
import com.xiaoxlh.holerord.R
import com.xiaoxlh.holerord.data.model.MailMessage

class MailNotifier(private val context: Context) {

    fun ensureChannel(accentColorArgb: Int = DEFAULT_ACCENT_ARGB) {
        val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        val channel = NotificationChannel(
            CHANNEL_ID,
            context.getString(R.string.notif_channel_new_mail),
            NotificationManager.IMPORTANCE_DEFAULT
        ).apply {
            description = context.getString(R.string.notif_channel_new_mail_desc)
            enableLights(true)
            lightColor = accentColorArgb
        }
        manager.createNotificationChannel(channel)
    }

    fun notifyNewMessages(
        messages: List<MailMessage>,
        accentColorArgb: Int = DEFAULT_ACCENT_ARGB
    ) {
        if (messages.isEmpty()) return
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
        ) {
            return
        }
        ensureChannel(accentColorArgb)
        val notifier = NotificationManagerCompat.from(context)

        for (msg in messages.take(3)) {
            val intent = Intent(context, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP
                putExtra(EXTRA_MESSAGE_ID, msg.id)
                putExtra(EXTRA_ACCOUNT_ID, msg.accountId)
            }
            val pending = PendingIntent.getActivity(
                context,
                msg.id.toInt(),
                intent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
            val notification = NotificationCompat.Builder(context, CHANNEL_ID)
                .setSmallIcon(R.drawable.ic_brand_mailbox)
                .setColor(accentColorArgb)
                .setContentTitle(msg.senderLabel)
                .setContentText(msg.subject.ifBlank { "(No subject)" })
                .setStyle(
                    NotificationCompat.BigTextStyle()
                        .bigText(listOf(msg.subject, msg.snippet).filter { it.isNotBlank() }.joinToString("\n"))
                )
                .setAutoCancel(true)
                .setContentIntent(pending)
                .setCategory(NotificationCompat.CATEGORY_EMAIL)
                .build()
            notifier.notify(msg.id.toInt(), notification)
        }
    }

    companion object {
        const val CHANNEL_ID = "holerord_new_mail"
        const val EXTRA_MESSAGE_ID = "extra_message_id"
        const val EXTRA_ACCOUNT_ID = "extra_account_id"
        const val DEFAULT_ACCENT_ARGB = 0xFFFF5757.toInt()
    }
}
