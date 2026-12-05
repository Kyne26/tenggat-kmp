package id.tenggat.app

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp

@Composable
private fun Section(title: String, desc: String? = null, danger: Boolean = false, last: Boolean = false, content: @Composable ColumnScope.() -> Unit) {
    val t = LocalT.current
    Column(Modifier.fillMaxWidth().padding(bottom = 24.dp)) {
        Text(title, fontWeight = FontWeight.Medium, color = if (danger) t.red else t.ink)
        if (desc != null) Text(desc, style = MaterialTheme.typography.bodySmall, color = t.mute, modifier = Modifier.padding(top = 4.dp))
        Spacer(Modifier.height(12.dp))
        content()
        if (!last) { Spacer(Modifier.height(24.dp)); HorizontalDivider(color = t.ln) }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SettingsScreen() {
    val t = LocalT.current
    val toast = LocalToast.current
    val dialogs = LocalDialogs.current
    var importing by remember { mutableStateOf(false) }
    var importText by remember { mutableStateOf("") }
    val theme = Store.data.theme
    val all = Store.data.tasks.size
    val doneN = Store.data.tasks.count { it.done }

    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp)) {
        Text("Pengaturan", style = MaterialTheme.typography.headlineSmall, modifier = Modifier.padding(bottom = 24.dp))

        Section("Tema") {
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf("auto" to "Ikuti sistem", "light" to "Terang", "dark" to "Gelap").forEach { (v, l) ->
                    FilterChip(selected = theme == v, onClick = { Store.setTheme(v) }, label = { Text(l) })
                }
            }
        }

        Section(
            "Notifikasi pengingat",
            "Atur waktu pengingat di formulir tenggat. Pengingat dijadwalkan langsung di perangkat, jadi tetap muncul walau aplikasi ditutup. Tidak ada data yang dikirim ke server.",
        ) {
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Button(onClick = {
                    requestNotificationPermission { ok ->
                        toast(if (ok) "Notifikasi aktif" else "Notifikasi ditolak. Aktifkan lewat pengaturan perangkat.")
                        if (ok) Store.resync()
                    }
                }) { Text("Aktifkan notifikasi") }
                OutlinedButton(onClick = {
                    requestNotificationPermission { ok ->
                        if (ok) { showTestNotification(); toast("Notifikasi tes dikirim") }
                        else toast("Izin notifikasi belum diberikan. Aktifkan di Pengaturan HP > Aplikasi > Tenggat > Notifikasi.")
                    }
                }) { Text("Kirim notifikasi tes") }
            }
        }

        Section("Cadangan data", "Data tersimpan di perangkat ini saja. Ekspor berkala supaya aman kalau aplikasi terhapus.") {
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedButton(onClick = { shareText("tenggat-backup.json", Store.exportJson()) }) { Text("Ekspor (.json)") }
                OutlinedButton(onClick = { importText = ""; importing = true }) { Text("Impor") }
            }
        }

        Section("Data contoh", "Tambahkan beberapa tenggat contoh untuk mencoba tampilan.") {
            OutlinedButton(onClick = { Store.seedDemo(); toast("Data contoh ditambahkan") }) { Text("Isi data contoh") }
        }

        Section(
            "Hapus data",
            "Penghapusan bersifat permanen: tidak ada tempat sampah atau riwayat. File cadangan (.json) yang pernah kamu simpan tidak ikut terhapus.",
            danger = true, last = true,
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                DangerRow("Tenggat yang sudah selesai", "Hapus") {
                    if (doneN == 0) toast("Belum ada tenggat yang selesai")
                    else dialogs.confirm = ConfirmReq("Hapus yang sudah selesai?", "$doneN tenggat yang sudah selesai akan dihapus permanen.") {
                        val n = Store.clearDone(); toast("$n tenggat dihapus")
                    }
                }
                DangerRow("Semua tenggat (tema tetap)", "Hapus") {
                    if (all == 0) toast("Belum ada tenggat")
                    else dialogs.confirm = ConfirmReq(
                        "Hapus semua tenggat?", "$all tenggat akan dihapus permanen dan tidak bisa dikembalikan. Pengaturan tema tetap.",
                        ok = "Ya, hapus semua",
                    ) { Store.clearAll(); toast("Semua tenggat dihapus") }
                }
                DangerRow("Semua data aplikasi dan reset total", "Hapus semua", filled = true) {
                    dialogs.confirm = ConfirmReq(
                        "Hapus semua data aplikasi?", "Yang akan dihapus permanen dari perangkat ini, dan tidak bisa dibatalkan:",
                        items = listOf("Semua tenggat, selesai maupun belum", "Pengaturan tema", "Semua pengingat terjadwal"),
                        ok = "Ya, hapus semuanya",
                    ) { Store.wipeAll(); toast("Semua data sudah dihapus") }
                }
            }
        }
    }

    if (importing) {
        AlertDialog(
            onDismissRequest = { importing = false },
            containerColor = t.bg,
            title = { Text("Impor cadangan") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Tempel isi file tenggat-backup.json. Data yang ada akan diganti.", color = t.mute, style = MaterialTheme.typography.bodySmall)
                    OutlinedTextField(value = importText, onValueChange = { importText = it }, minLines = 6, maxLines = 10, modifier = Modifier.fillMaxWidth())
                }
            },
            dismissButton = { TextButton(onClick = { importing = false }) { Text("Batal") } },
            confirmButton = {
                Button(onClick = {
                    try { Store.importJson(importText.trim()); toast("Data berhasil diimpor") }
                    catch (e: Exception) { toast("Teks tidak valid") }
                    importing = false
                }) { Text("Impor") }
            },
        )
    }
}

@Composable
private fun DangerRow(text: String, button: String, filled: Boolean = false, onClick: () -> Unit) {
    val t = LocalT.current
    Row(verticalAlignment = Alignment.CenterVertically) {
        Text(text, modifier = Modifier.weight(1f), style = MaterialTheme.typography.bodyMedium)
        if (filled) Button(onClick = onClick, colors = ButtonDefaults.buttonColors(containerColor = t.red, contentColor = t.bg)) { Text(button) }
        else OutlinedButton(onClick = onClick, colors = ButtonDefaults.outlinedButtonColors(contentColor = t.red)) { Text(button) }
    }
}
