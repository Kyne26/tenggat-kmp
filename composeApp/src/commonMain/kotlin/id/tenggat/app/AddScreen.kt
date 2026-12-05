package id.tenggat.app

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Button
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp

private val SAMPLES = listOf(
    "Halo teman-teman, tugas Basis Data kelompok dikumpulkan Jumat depan jam 23.59 ya, lewat Google Classroom.",
    "Reminder: Kuis Kalkulus 2 besok pukul 10.00 di kelas B.",
    "Laporan praktikum Jaringan Komputer paling lambat 20 November 2026 jam 16.00.",
    "Jadwal lomba marathon 12 November 2026 jam 6 pagi.",
    "Rapat BEM besok jam 3 sore.",
)

@Composable
fun AddScreen(preDate: String, onSaved: (String) -> Unit) {
    val t = LocalT.current
    val toast = LocalToast.current
    var msg by remember { mutableStateOf("") }
    var draft by remember { mutableStateOf<Draft?>(null) }
    var kind by remember { mutableStateOf("") }
    var from by remember { mutableStateOf("") }
    var si by remember { mutableStateOf(0) }

    // datang dari kalender dengan tanggal terpilih: langsung buka formulir
    LaunchedEffect(preDate) {
        if (preDate.isNotBlank()) { draft = Draft(date = preDate); kind = "manual" }
    }

    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp)) {
        Text("Tambah tenggat", style = MaterialTheme.typography.headlineSmall)
        Text(
            "Tempel pengumuman atau tulis jadwalmu, lalu cek hasil bacaannya. Teks hanya diproses di perangkat ini.",
            style = MaterialTheme.typography.bodySmall, color = t.mute, modifier = Modifier.padding(top = 4.dp, bottom = 16.dp),
        )
        OutlinedTextField(
            value = msg, onValueChange = { msg = it }, minLines = 5, modifier = Modifier.fillMaxWidth(),
            placeholder = { Text("Contoh: Jadwal lomba marathon 12 November 2026 jam 6 pagi") },
        )
        Row(Modifier.padding(top = 12.dp), verticalAlignment = Alignment.CenterVertically) {
            Button(onClick = {
                val v = msg.trim()
                if (v.isNotEmpty()) {
                    val p = parseMessage(v)
                    from = p.from
                    val usePre = p.date.isBlank() && preDate.isNotBlank()
                    draft = Draft(p.course, p.title, if (usePre) preDate else p.date, p.time, "", p.note)
                    kind = if (usePre) "pre" else if (p.date.isNotBlank()) "ok" else "miss"
                }
            }) { Text("Baca pesan") }
            TextButton(onClick = { draft = Draft(date = preDate); kind = "manual" }) { Text("Isi manual") }
            Spacer(Modifier.weight(1f))
            TextButton(onClick = { msg = SAMPLES[si++ % SAMPLES.size] }) { Text("Pakai contoh") }
        }

        val d = draft
        if (d != null) {
            Spacer(Modifier.height(24.dp))
            HorizontalDivider(color = t.ln)
            Column(Modifier.padding(top = 24.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
                Text("Cek hasil bacaan", style = MaterialTheme.typography.titleMedium)
                Row(verticalAlignment = Alignment.Top) {
                    when (kind) {
                        "ok" -> {
                            Icon(Icons.Filled.Check, null, tint = t.ok, modifier = Modifier.size(20.dp))
                            Text("  Tanggal dibaca dari “$from”. Periksa dulu sebelum disimpan.", style = MaterialTheme.typography.bodySmall)
                        }
                        "pre" -> {
                            Icon(Icons.Filled.Check, null, tint = t.mute, modifier = Modifier.size(20.dp))
                            Text("  Teks tidak menyebut tanggal, jadi dipakai tanggal yang kamu pilih di kalender.", style = MaterialTheme.typography.bodySmall)
                        }
                        "miss" -> {
                            Icon(Icons.Filled.Warning, null, tint = t.red, modifier = Modifier.size(20.dp))
                            Text("  Teks ini tidak menyebut tanggal. Pilih tanggalnya di bawah.", style = MaterialTheme.typography.bodySmall, color = t.red)
                        }
                        else -> Text("Isi detail tenggatnya.", style = MaterialTheme.typography.bodySmall, color = t.mute)
                    }
                }
                TaskForm(d)
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Button(onClick = {
                        if (d.date.isBlank()) toast("Pilih tanggal dulu")
                        else { Store.add(d.toNewTask()); onSaved(d.date) }
                    }) { Text("Simpan tenggat", fontWeight = FontWeight.Medium) }
                    TextButton(onClick = { draft = null }) { Text("Batal") }
                }
            }
        }
        Spacer(Modifier.height(24.dp))
    }
}
