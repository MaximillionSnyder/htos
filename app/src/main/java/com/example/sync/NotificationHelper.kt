package com.example.sync

import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import android.util.Log
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import com.example.MainActivity
import com.example.R

/**
 * Helper object handles notification channels and posting standard Android system notifications
 * when workouts are successfully synchronized with Strava or if a synchronization error occurs.
 */
object NotificationHelper {
    private const val TAG = "NotificationHelper"
    private const val CHANNEL_ID = "workout_sync_channel_ids"
    private const val CHANNEL_NAME = "SyncHealth Sincronizaciones"
    private const val CHANNEL_DESC = "Notificaciones del estado de sincronización con Strava"

    /**
     * Initializes the notification channel on Oreo (SDK 26) and above.
     */
    fun createNotificationChannel(context: Context) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val importance = NotificationManager.IMPORTANCE_DEFAULT
            val channel = NotificationChannel(CHANNEL_ID, CHANNEL_NAME, importance).apply {
                description = CHANNEL_DESC
                enableLights(true)
                lightColor = 0xFFD0BCFF.toInt() // Purple accent matching sophisticated theme
            }
            val notificationManager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
            notificationManager.createNotificationChannel(channel)
            Log.d(TAG, "Notification channel registered.")
        }
    }

    /**
     * Displays a success notification for a single synchronized workout.
     */
    fun showSuccessNotification(context: Context, workoutName: String) {
        createNotificationChannel(context)

        val intent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
        }
        val pendingIntent = PendingIntent.getActivity(
            context,
            workoutName.hashCode(),
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or (if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) PendingIntent.FLAG_IMMUTABLE else 0)
        )

        val builder = NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(R.mipmap.ic_launcher)
            .setContentTitle("¡Sincronización Exitosa!")
            .setContentText("El entrenamiento '$workoutName' se sincronizó con Strava.")
            .setPriority(NotificationCompat.PRIORITY_DEFAULT)
            .setContentIntent(pendingIntent)
            .setAutoCancel(true)

        try {
            with(NotificationManagerCompat.from(context)) {
                notify(workoutName.hashCode(), builder.build())
            }
            Log.d(TAG, "Successfully posted success notification for $workoutName.")
        } catch (e: SecurityException) {
            Log.e(TAG, "Permission POST_NOTIFICATIONS is disabled or missing.", e)
        }
    }

    /**
     * Displays an error notification for a failed synchronization of a single workout.
     */
    fun showFailureNotification(context: Context, workoutName: String, errorMessage: String) {
        createNotificationChannel(context)

        val intent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
        }
        val pendingIntent = PendingIntent.getActivity(
            context,
            workoutName.hashCode() + 1,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or (if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) PendingIntent.FLAG_IMMUTABLE else 0)
        )

        val builder = NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(R.mipmap.ic_launcher)
            .setContentTitle("Falla de Sincronización")
            .setContentText("No se pudo subir '$workoutName' a Strava: $errorMessage")
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setContentIntent(pendingIntent)
            .setAutoCancel(true)

        try {
            with(NotificationManagerCompat.from(context)) {
                notify(workoutName.hashCode() + 1, builder.build())
            }
            Log.d(TAG, "Successfully posted failure notification for $workoutName: $errorMessage.")
        } catch (e: SecurityException) {
            Log.e(TAG, "Permission POST_NOTIFICATIONS is disabled or missing.", e)
        }
    }

    /**
     * Displays a success notification representing multiple batch synchronized workouts.
     */
    fun showBatchSuccessNotification(context: Context, count: Int) {
        createNotificationChannel(context)

        val intent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
        }
        val pendingIntent = PendingIntent.getActivity(
            context,
            201,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or (if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) PendingIntent.FLAG_IMMUTABLE else 0)
        )

        val builder = NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(R.mipmap.ic_launcher)
            .setContentTitle("Sincronización Completada")
            .setContentText("Se han sincronizado $count entrenamientos con Strava con éxito.")
            .setPriority(NotificationCompat.PRIORITY_DEFAULT)
            .setContentIntent(pendingIntent)
            .setAutoCancel(true)

        try {
            with(NotificationManagerCompat.from(context)) {
                notify(201, builder.build())
            }
            Log.d(TAG, "Successfully posted batch success notification.")
        } catch (e: SecurityException) {
            Log.e(TAG, "Permission POST_NOTIFICATIONS is disabled or missing.", e)
        }
    }

    /**
     * Displays a failure notification representing multiple batch sync errors.
     */
    fun showBatchFailureNotification(context: Context, successCount: Int, failCount: Int) {
        createNotificationChannel(context)

        val intent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
        }
        val pendingIntent = PendingIntent.getActivity(
            context,
            202,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or (if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) PendingIntent.FLAG_IMMUTABLE else 0)
        )

        val builder = NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(R.mipmap.ic_launcher)
            .setContentTitle("Sincronización Incompleta")
            .setContentText("Sincronizados: $successCount, Fallidos: $failCount.")
            .setPriority(NotificationCompat.PRIORITY_DEFAULT)
            .setContentIntent(pendingIntent)
            .setAutoCancel(true)

        try {
            with(NotificationManagerCompat.from(context)) {
                notify(202, builder.build())
            }
            Log.d(TAG, "Successfully posted batch failure notification.")
        } catch (e: SecurityException) {
            Log.e(TAG, "Permission POST_NOTIFICATIONS is disabled or missing.", e)
        }
    }
}
