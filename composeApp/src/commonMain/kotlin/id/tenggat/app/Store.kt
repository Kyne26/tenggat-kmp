package id.tenggat.app

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import com.russhwolf.settings.Settings
import kotlinx.serialization.Serializable
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.jsonObject
import kotlin.random.Random

// Skema JSON sama dengan versi web ("tenggat:v1"), jadi file cadangan lama bisa diimpor.
@Serializable
data class Task(
    val id: String = "",
    val done: Boolean = false,
    val note: String = "",
    val course: String = "",
    val title: String = "",
    val date: String = "",
    val time: String = "",
    val remind: String = "",
    val reminded: Boolean = false,
)

@Serializable
data class AppData(val v: Int = 1, val theme: String = "auto", val tasks: List<Task> = emptyList())

fun Task.label(): String = course + if (title.isNotBlank()) " · $title" else ""

class Reminder(val id: String, val at: Stamp, val title: String, val body: String)

private class DemoRow(val course: String, val title: String, val n: Int, val time: String)

object Store {
    private const val KEY = "tenggat:v1"
    private val settings: Settings = Settings()
    private val compact = Json { ignoreUnknownKeys = true; coerceInputValues = true; encodeDefaults = true }
    private val pretty = Json { ignoreUnknownKeys = true; coerceInputValues = true; encodeDefaults = true; prettyPrint = true }

    /** State Compose: setiap perubahan otomatis menggambar ulang layar yang membacanya. */
    var data by mutableStateOf(load())
        private set

    private fun load(): AppData =
        settings.getStringOrNull(KEY)
            ?.let { runCatching { compact.decodeFromString<AppData>(it) }.getOrNull() }
            ?.let { it.copy(tasks = dedupe(it.tasks)) }
            ?: AppData()

    /** Pastikan setiap tugas punya id unik (id ganda bisa membuat daftar error). */
    private fun dedupe(list: List<Task>): List<Task> {
        val seen = HashSet<String>()
        return list.map { t -> if (t.id.isBlank() || !seen.add(t.id)) t.copy(id = uid()).also { seen.add(it.id) } else t }
    }

    private fun commit(d: AppData) {
        data = d
        settings.putString(KEY, compact.encodeToString(d))
        resync()
    }

    private fun uid(): String = "${nowLocal().minutes}-${Random.nextInt().toUInt().toString(16)}"

    fun task(id: String): Task? = data.tasks.firstOrNull { it.id == id }
    fun add(t: Task) = commit(data.copy(tasks = data.tasks + t.copy(id = uid())))
    fun update(id: String, f: (Task) -> Task) =
        commit(data.copy(tasks = data.tasks.map { if (it.id == id) f(it) else it }))
    /** Mengembalikan tugas yang baru dihapus (tombol "Urungkan"). */
    fun restore(t: Task) {
        if (data.tasks.none { it.id == t.id }) commit(data.copy(tasks = data.tasks + t))
    }
    fun toggle(id: String) = update(id) { it.copy(done = !it.done) }
    fun delete(id: String) = commit(data.copy(tasks = data.tasks.filter { it.id != id }))
    fun clearAll() = commit(data.copy(tasks = emptyList()))
    fun clearDone(): Int {
        val n = data.tasks.count { it.done }
        commit(data.copy(tasks = data.tasks.filter { !it.done }))
        return n
    }
    fun setTheme(t: String) = commit(data.copy(theme = t))

    fun wipeAll() {
        settings.clear()
        data = AppData()
        scheduleReminders(emptyList())
    }

    fun exportJson(): String = pretty.encodeToString(data)

    fun importJson(text: String) {
        val root = Json.parseToJsonElement(text).jsonObject
        if (root["tasks"] !is JsonArray) error("format salah")
        val d = compact.decodeFromString<AppData>(text)
        commit(AppData(1, d.theme, dedupe(d.tasks)))
    }

    fun seedDemo() {
        val t = today()
        val rows = listOf(
            DemoRow("Bahasa Inggris", "Presentasi", 0, "13:00"),
            DemoRow("Pemrograman Web", "Tugas", 2, "23:59"),
            DemoRow("Statistika", "Kuis", 3, "10:00"),
            DemoRow("Jaringan Komputer", "Praktikum", 4, "08:00"),
            DemoRow("Basis Data", "Laporan", 4, "16:00"),
            DemoRow("Kalkulus 2", "Tugas", 10, "23:59"),
        )
        commit(data.copy(tasks = data.tasks + rows.map {
            Task(id = uid(), course = it.course, title = it.title, date = (t + it.n).toString(), time = it.time)
        }))
    }

    /** Jadwalkan ulang semua pengingat ke sistem (AlarmManager di Android, UNUserNotificationCenter di iOS). */
    fun resync() {
        val now = nowLocal().minutes
        val list = data.tasks
            .filter { !it.done && it.remind.isNotBlank() }
            .mapNotNull { t ->
                remindStamp(t.remind)?.takeIf { it.minutes > now }?.let {
                    Reminder(t.id, it, t.label(), fmt(t.date) + if (t.time.isNotBlank()) ", jam " + fmtTime(t.time) else "")
                }
            }
            .sortedBy { it.at.minutes }
            .take(60) // iOS membatasi 64 notifikasi terjadwal
        scheduleReminders(list)
    }
}

/** Hal-hal yang beda per platform. */
expect fun scheduleReminders(list: List<Reminder>)
expect fun requestNotificationPermission(onResult: (Boolean) -> Unit)
expect fun showTestNotification()
expect fun shareText(title: String, text: String)