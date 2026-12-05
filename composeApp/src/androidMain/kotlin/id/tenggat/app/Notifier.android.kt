package id.tenggat.app

import android.Manifest
import android.app.AlarmManager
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
import java.util.Calendar

object AppCtx {
    lateinit var app: Context
    /** Diisi MainActivity: meminta izin POST_NOTIFICATIONS (Android 13+). */
    var requestPerm: (((Boolean) -> Unit) -> Unit)? = null
}

actual fun nowLocal(): Stamp {
    val c = Calendar.getInstance()
    return Stamp(c.get(Calendar.YEAR), c.get(Calendar.MONTH) + 1, c.get(Calendar.DAY_OF_MONTH), c.get(Calendar.HOUR_OF_DAY), c.get(Calendar.MINUTE))
}

private const val CHANNEL = "tenggat"

private fun pending(ctx: Context, id: String, title: String, body: String): PendingIntent {
    val i = Intent(ctx, ReminderReceiver::class.java)
        .putExtra("id", id).putExtra("title", title).putExtra("body", body)
    return PendingIntent.getBroadcast(ctx, id.hashCode(), i, PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)
}

actual fun scheduleReminders(list: List<Reminder>) {
    val ctx = AppCtx.app
    val am = ctx.getSystemService(Context.ALARM_SERVICE) as AlarmManager
    val prefs = ctx.getSharedPreferences("tenggat_alarms", Context.MODE_PRIVATE)
    // batalkan jadwal lama, lalu pasang yang baru
    (prefs.getStringSet("ids", emptySet()) ?: emptySet()).forEach { am.cancel(pending(ctx, it, "", "")) }
    val ids = mutableSetOf<String>()
    val now = System.currentTimeMillis()
    val canExact = Build.VERSION.SDK_INT < 31 || am.canScheduleExactAlarms()
    list.forEach { r ->
        val at = Calendar.getInstance().apply { clear(); set(r.at.y, r.at.m - 1, r.at.d, r.at.h, r.at.min, 0) }.timeInMillis
        if (at <= now) return@forEach
        val pi = pending(ctx, r.id, r.title, r.body)
        try {
            if (canExact) am.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, at, pi)
            else am.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, at, pi)
        } catch (_: SecurityException) {
            am.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, at, pi)
        }
        ids += r.id
    }
    prefs.edit().putStringSet("ids", ids).apply()
}

internal fun showNotification(ctx: Context, id: String, title: String, body: String) {
    if (Build.VERSION.SDK_INT >= 33 &&
        ContextCompat.checkSelfPermission(ctx, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
    ) return
    if (Build.VERSION.SDK_INT >= 26) {
        val nm = ctx.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        nm.createNotificationChannel(NotificationChannel(CHANNEL, "Pengingat tenggat", NotificationManager.IMPORTANCE_HIGH))
    }
    val launch = ctx.packageManager.getLaunchIntentForPackage(ctx.packageName)
    val open = launch?.let { PendingIntent.getActivity(ctx, 0, it, PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT) }
    val n = NotificationCompat.Builder(ctx, CHANNEL)
        .setSmallIcon(R.drawable.ic_stat_tenggat)
        .setContentTitle(title)
        .setContentText(body)
        .setAutoCancel(true)
        .setPriority(NotificationCompat.PRIORITY_HIGH)
        .apply { if (open != null) setContentIntent(open) }
        .build()
    try { NotificationManagerCompat.from(ctx).notify(id.hashCode(), n) } catch (_: SecurityException) {}
}

actual fun requestNotificationPermission(onResult: (Boolean) -> Unit) {
    val ctx = AppCtx.app
    if (Build.VERSION.SDK_INT < 33 ||
        ContextCompat.checkSelfPermission(ctx, Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED
    ) { onResult(NotificationManagerCompat.from(ctx).areNotificationsEnabled()); return }
    AppCtx.requestPerm?.invoke(onResult) ?: onResult(false)
}

actual fun showTestNotification() = showNotification(AppCtx.app, "tes", "Tenggat", "Notifikasi berfungsi.")

actual fun shareText(title: String, text: String) {
    val send = Intent(Intent.ACTION_SEND).apply {
        type = "text/plain"
        putExtra(Intent.EXTRA_SUBJECT, title)
        putExtra(Intent.EXTRA_TEXT, text)
    }
    AppCtx.app.startActivity(Intent.createChooser(send, title).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
}
