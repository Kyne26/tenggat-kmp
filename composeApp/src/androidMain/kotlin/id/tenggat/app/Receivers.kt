package id.tenggat.app

import android.app.Application
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent

class TenggatApp : Application() {
    override fun onCreate() {
        super.onCreate()
        AppCtx.app = applicationContext
    }
}

/** Dipanggil AlarmManager saat waktu pengingat tiba (aplikasi boleh sedang tertutup). */
class ReminderReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val id = intent.getStringExtra("id") ?: return
        showNotification(context, id, intent.getStringExtra("title") ?: "Tenggat", intent.getStringExtra("body") ?: "")
    }
}

/** Alarm hilang saat HP restart / aplikasi diperbarui, jadi dipasang ulang dari data tersimpan. */
class BootReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        Store.resync()
    }
}
