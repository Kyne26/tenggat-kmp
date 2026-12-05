@file:OptIn(kotlinx.cinterop.ExperimentalForeignApi::class)

package id.tenggat.app

import platform.UIKit.popoverPresentationController
import platform.Foundation.NSCalendar
import platform.Foundation.NSCalendarUnitDay
import platform.Foundation.NSCalendarUnitHour
import platform.Foundation.NSCalendarUnitMinute
import platform.Foundation.NSCalendarUnitMonth
import platform.Foundation.NSCalendarUnitYear
import platform.Foundation.NSDate
import platform.Foundation.NSDateComponents
import platform.UIKit.UIActivityViewController
import platform.UIKit.UIApplication
import platform.UserNotifications.UNAuthorizationOptionAlert
import platform.UserNotifications.UNAuthorizationOptionBadge
import platform.UserNotifications.UNAuthorizationOptionSound
import platform.UserNotifications.UNCalendarNotificationTrigger
import platform.UserNotifications.UNMutableNotificationContent
import platform.UserNotifications.UNNotificationRequest
import platform.UserNotifications.UNNotificationSound
import platform.UserNotifications.UNTimeIntervalNotificationTrigger
import platform.UserNotifications.UNUserNotificationCenter
import platform.darwin.dispatch_async
import platform.darwin.dispatch_get_main_queue

actual fun nowLocal(): Stamp {
    val units = NSCalendarUnitYear or NSCalendarUnitMonth or NSCalendarUnitDay or NSCalendarUnitHour or NSCalendarUnitMinute
    val c = NSCalendar.currentCalendar.components(units, fromDate = NSDate())
    return Stamp(c.year.toInt(), c.month.toInt(), c.day.toInt(), c.hour.toInt(), c.minute.toInt())
}

private fun content(title: String, body: String): UNMutableNotificationContent =
    UNMutableNotificationContent().apply {
        setTitle(title)
        setBody(body)
        setSound(UNNotificationSound.defaultSound)
    }

actual fun scheduleReminders(list: List<Reminder>) {
    val center = UNUserNotificationCenter.currentNotificationCenter()
    center.removeAllPendingNotificationRequests()
    list.forEach { r ->
        val comps = NSDateComponents()
        comps.year = r.at.y.toLong()
        comps.month = r.at.m.toLong()
        comps.day = r.at.d.toLong()
        comps.hour = r.at.h.toLong()
        comps.minute = r.at.min.toLong()
        val trigger = UNCalendarNotificationTrigger.triggerWithDateMatchingComponents(comps, repeats = false)
        val req = UNNotificationRequest.requestWithIdentifier(r.id, content(r.title, r.body), trigger)
        center.addNotificationRequest(req, withCompletionHandler = null)
    }
}

actual fun requestNotificationPermission(onResult: (Boolean) -> Unit) {
    UNUserNotificationCenter.currentNotificationCenter().requestAuthorizationWithOptions(
        UNAuthorizationOptionAlert or UNAuthorizationOptionSound or UNAuthorizationOptionBadge,
    ) { granted, _ -> dispatch_async(dispatch_get_main_queue()) { onResult(granted) } }
}

// iOS hanya menampilkan notifikasi saat aplikasi di latar belakang: tutup/geser aplikasi dalam 3 detik.
actual fun showTestNotification() {
    val trigger = UNTimeIntervalNotificationTrigger.triggerWithTimeInterval(3.0, repeats = false)
    val req = UNNotificationRequest.requestWithIdentifier("tes", content("Tenggat", "Notifikasi berfungsi."), trigger)
    UNUserNotificationCenter.currentNotificationCenter().addNotificationRequest(req, withCompletionHandler = null)
}

actual fun shareText(title: String, text: String) {
    val vc = UIActivityViewController(activityItems = listOf(text), applicationActivities = null)
    val root = UIApplication.sharedApplication.keyWindow?.rootViewController
    vc.popoverPresentationController?.sourceView = root?.view // iPad butuh titik jangkar
    root?.presentViewController(vc, animated = true, completion = null)
}
