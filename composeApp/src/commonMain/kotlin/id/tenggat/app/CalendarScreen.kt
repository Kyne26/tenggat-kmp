package id.tenggat.app

import androidx.compose.animation.animateContentSize
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.delay

@Composable
fun CalendarScreen(initial: String?, onPaste: (String) -> Unit) {
    val t = LocalT.current
    val toast = LocalToast.current
    val td = today()
    val start = remember(initial) { initial?.takeIf { parseD(it) != null } ?: today().toString() }
    var sel by remember(initial) { mutableStateOf(start) }
    var view by remember(initial) { mutableStateOf(parseD(start)!!.let { it.y to it.m }) }
    var formKey by remember { mutableStateOf(0) }
    var adding by remember { mutableStateOf(false) } // formulir tambah tenggat: tertutup sampai tombol + ditekan
    val scroll = rememberScrollState()

    // saat formulir dibuka, geser layar ke bawah supaya langsung terlihat
    LaunchedEffect(adding) {
        if (adding) { delay(300); scroll.animateScrollTo(scroll.maxValue) }
    }

    val tasks = Store.data.tasks
    val byDate = remember(tasks) { tasks.groupBy { it.date } } // sekali per perubahan, bukan 42 kali saring
    val pend = tasks.filter { !it.done }
    val (y, m) = view
    val first = D(y, m, 1)
    val lead = first.dow()
    val rows = (lead + daysInMonth(y, m) + 6) / 7
    val st = first + (-lead)

    Column(Modifier.fillMaxSize().verticalScroll(scroll).padding(16.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text("${MN[m - 1]} $y", style = MaterialTheme.typography.headlineSmall, modifier = Modifier.weight(1f))
            OutlinedButton(onClick = { view = td.y to td.m; sel = td.toString() }) { Text("Hari ini") }
            IconButton(onClick = { view = if (m == 1) (y - 1) to 12 else y to (m - 1) }) { Icon(Icons.AutoMirrored.Filled.KeyboardArrowLeft, "Bulan sebelumnya") }
            IconButton(onClick = { view = if (m == 12) (y + 1) to 1 else y to (m + 1) }) { Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, "Bulan berikutnya") }
        }
        Spacer(Modifier.height(8.dp))
        Row(Modifier.fillMaxWidth()) {
            Spacer(Modifier.width(28.dp))
            DN.forEach { Text(it, Modifier.weight(1f), textAlign = TextAlign.Center, style = MaterialTheme.typography.bodySmall, color = t.mute) }
        }
        Column(Modifier.padding(top = 4.dp)) {
            for (r in 0 until rows) {
                val ks = (0..6).map { (st + (r * 7 + it)).toString() }
                val cnt = pend.count { it.date in ks }
                Row(Modifier.fillMaxWidth()) {
                    Box(
                        Modifier.width(28.dp).height(60.dp).background(if (cnt >= 3) t.amber else Color.Transparent).border(0.5.dp, t.ln),
                        contentAlignment = Alignment.Center,
                    ) { if (cnt > 0) Text("$cnt", fontSize = 12.sp, fontWeight = FontWeight.Medium, color = if (cnt >= 3) t.ink else t.mute) }
                    for (c in 0..6) {
                        val d = st + (r * 7 + c)
                        val k = d.toString()
                        val ts = byDate[k].orEmpty().sortedWith(cmpTask)
                        val isT = d == td
                        Column(
                            Modifier.weight(1f).height(60.dp).border(0.5.dp, t.ln)
                                .background(if (k == sel) t.soft else Color.Transparent)
                                .alpha(if (d.m != m) 0.4f else 1f)
                                .clickable { sel = k; view = d.y to d.m; adding = false }
                                .padding(4.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(2.dp),
                        ) {
                            Box(Modifier.size(28.dp).clip(CircleShape).background(if (isT) t.brand else Color.Transparent), contentAlignment = Alignment.Center) {
                                Text("${d.d}", fontSize = 14.sp, color = if (isT) t.bg else t.ink, fontWeight = if (isT) FontWeight.Medium else FontWeight.Normal)
                            }
                            Row(horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                                ts.take(3).forEach {
                                    Box(Modifier.size(6.dp).clip(CircleShape).background(courseColor(it.course)).alpha(if (it.done) 0.4f else 1f))
                                }
                            }
                        }
                    }
                }
            }
        }
        Text(
            "Angka di kiri: tenggat yang belum selesai di minggu itu. Latar kuning = minggu padat (3 atau lebih).",
            style = MaterialTheme.typography.bodySmall, color = t.mute, modifier = Modifier.padding(top = 8.dp),
        )

        Spacer(Modifier.height(24.dp))
        Text(dayTitle(sel), style = MaterialTheme.typography.titleMedium)
        val dayTasks = byDate[sel].orEmpty().sortedWith(cmpTask)
        Column(Modifier.animateContentSize()) {
            if (dayTasks.isEmpty()) Text("Tidak ada tenggat di tanggal ini.", color = t.mute, modifier = Modifier.padding(vertical = 12.dp))
            else dayTasks.forEach { TaskRowS(it) }
        }

        Spacer(Modifier.height(12.dp))
        Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp)).border(1.dp, t.ln, RoundedCornerShape(16.dp))) {
            Row(
                Modifier.fillMaxWidth().clickable { adding = !adding }.padding(horizontal = 16.dp, vertical = 14.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text("Tambah tenggat di tanggal ini", fontWeight = FontWeight.Medium, modifier = Modifier.weight(1f))
                Icon(
                    if (adding) Icons.Filled.Close else Icons.Filled.Add,
                    if (adding) "Tutup formulir" else "Tambah tenggat",
                    tint = t.brand,
                )
            }
            AnimatedVisibility(visible = adding) {
                Column(Modifier.padding(start = 12.dp, end = 12.dp, bottom = 12.dp)) {
                    key(formKey, sel) {
                        val draft = remember { Draft(date = sel) }
                        TaskForm(draft)
                        Row(Modifier.padding(top = 12.dp), verticalAlignment = Alignment.CenterVertically) {
                            Button(onClick = {
                                if (draft.course.isBlank()) toast("Isi nama kegiatan dulu")
                                else if (draft.date.isBlank()) toast("Pilih tanggal dulu")
                                else {
                                    Store.add(draft.toNewTask())
                                    toast("Tenggat disimpan")
                                    formKey++
                                    adding = false
                                }
                            }) { Text("Simpan") }
                            TextButton(onClick = { onPaste(sel) }) { Text("Tempel pengumuman") }
                        }
                    }
                }
            }
        }
        Spacer(Modifier.height(24.dp))
    }
}