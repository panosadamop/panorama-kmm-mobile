package gr.panoramapolihnitou.app.notifications

import android.Manifest
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.google.firebase.messaging.FirebaseMessaging
import com.google.firebase.messaging.FirebaseMessagingService
import com.google.firebase.messaging.RemoteMessage
import gr.panoramapolihnitou.app.MainActivity
import gr.panoramapolihnitou.app.R

/**
 * Topic every install subscribes to at launch (see `PanoramaApplication.onCreate`).
 * Must match the topic name iOS subscribes to in AppDelegate.swift — no per-device
 * token registry, every install just listens for the same topic.
 */
const val NEW_ARTICLES_TOPIC = "new_articles"

/**
 * FCM data key (and launch-intent extra) holding the WordPress post id; set by
 * `wordpress-integration/push-on-publish.php`, read by MainActivity.
 */
const val EXTRA_POST_ID = "post_id"

/** Matches the manifest's `default_notification_channel_id` meta-data. */
const val NEW_ARTICLES_CHANNEL_ID = "new_articles"

private var notificationId = 1000

/**
 * Renders incoming FCM messages as a system notification tapping into the app.
 * FCM auto-displays "notification"-payload messages itself while the app is
 * backgrounded (using [NEW_ARTICLES_CHANNEL_ID] from the manifest meta-data);
 * this handler covers foreground delivery and data-only payloads so the result
 * looks the same either way.
 */
class PanoramaMessagingService : FirebaseMessagingService() {

    override fun onMessageReceived(message: RemoteMessage) {
        val title = message.notification?.title ?: message.data["title"] ?: return
        val body = message.notification?.body ?: message.data["body"]

        val id = notificationId++
        val intent = Intent(this, MainActivity::class.java)
            .setFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP)
            .putExtra(EXTRA_POST_ID, message.data[EXTRA_POST_ID])
        // Distinct request code per notification, or every PendingIntent would share one post id.
        val pendingIntent = PendingIntent.getActivity(
            this, id, intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val notification = NotificationCompat.Builder(this, NEW_ARTICLES_CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_notification)
            .setContentTitle(title)
            .setContentText(body)
            .setAutoCancel(true)
            .setContentIntent(pendingIntent)
            .build()

        // Android 13+: the user may have declined notifications.
        val canPost = Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU ||
            ContextCompat.checkSelfPermission(this, Manifest.permission.POST_NOTIFICATIONS) ==
            PackageManager.PERMISSION_GRANTED
        if (!canPost) return
        try {
            NotificationManagerCompat.from(this).notify(id, notification)
        } catch (_: SecurityException) {
            // Permission revoked between the check and the call — nothing to show.
        }
    }

    /** A rotated FCM token loses its topic subscriptions; subscribe again. */
    override fun onNewToken(token: String) {
        runCatching { FirebaseMessaging.getInstance().subscribeToTopic(NEW_ARTICLES_TOPIC) }
    }
}

/**
 * Registers [NEW_ARTICLES_CHANNEL_ID] up front so it exists before FCM ever needs
 * it — including for a "notification"-payload message the system displays itself
 * without going through [PanoramaMessagingService.onMessageReceived] at all.
 */
fun ensureNewArticlesChannel(context: Context) {
    if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return
    val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
    if (manager.getNotificationChannel(NEW_ARTICLES_CHANNEL_ID) != null) return
    manager.createNotificationChannel(
        android.app.NotificationChannel(
            NEW_ARTICLES_CHANNEL_ID,
            "Νέα άρθρα",
            NotificationManager.IMPORTANCE_DEFAULT
        )
    )
}
