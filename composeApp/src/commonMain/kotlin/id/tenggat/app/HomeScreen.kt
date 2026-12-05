package id.tenggat.app

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

val cmpTask = compareBy<Task>({ it.date }, { it.time.ifEmpty { "99" } })

private val LBL = mapOf("late" to "Terlambat", "soon" to "Segera (0–2 hari)", "week" to "3–7 hari lagi", "later" to "Nanti")

private fun greet(): String {
    val h = nowLocal().h
    return if (h < 11) "Selamat pagi." else if (h < 15) "Selamat siang." else if (h < 18) "Selamat sore." else "Selamat malam."
}

private fun weekLabel(s: D): String {
    val e = s + 6
    return if (s.m == e.m) "${s.d}–${e.d} ${MN3[e.m - 1]} ${e.y}"
    else "${s.d} ${MN3[s.m - 1]} – ${e.d} ${MN3[e.m - 1]} ${e.y}"
}

private fun weekRel(s: D): String {
    val n = ((s.epoch - mondayOf(today()).epoch) / 7).toInt()
    return when {
        n == 0 -> "Minggu ini"
        n == 1 -> "Minggu depan"
        n == -1 -> "Minggu lalu"
        n > 0 -> "$n minggu lagi"
        else -> "${-n} minggu lalu"
    }
}

private fun Task.matches(q: String): Boolean =
    course.contains(q, ignoreCase = true) || title.contains(q, ignoreCase = true) || note.contains(q, ignoreCase = true)

/** Hasil pengelompokan dihitung sekali per perubahan data, bukan di setiap penggambaran ulang. */
private class HomeData(val pend: List<Task>, val done: List<Task>, val groups: List<Pair<String, List<Task>>>)

private fun build(all: List<Task>, todayD: D): HomeData {
    val pend = all.filter { !it.done }
    val g = linkedMapOf("late" to mutableListOf<Task>(), "soon" to mutableListOf(), "week" to mutableListOf(), "later" to mutableListOf())
    pend.sortedWith(cmpTask).forEach { task ->
        val n = ((parseD(task.date)?.epoch ?: todayD.epoch) - todayD.epoch).toInt()
        g[when { n < 0 -> "late"; n <= 2 -> "soon"; n <= 7 -> "week"; else -> "later" }]!!.add(task)
    }
    return HomeData(pend, all.filter { it.done }.sortedWith(cmpTask), g.filter { it.value.isNotEmpty() }.map { it.key to it.value })
}

@Composable
fun HomeScreen(onAdd: (String) -> Unit) {
    val t = LocalT.current
    val toast = LocalToast.current
    val dialogs = LocalDialogs.current
    val all = Store.data.tasks
    val todayD = today()
    val hd = remember(all, todayD) { build(all, todayD) }
    val pend = hd.pend
    val done = hd.done

    var ws by remember { mutableStateOf(mondayOf(todayD)) }
    var selDay by remember { mutableStateOf<String?>(null) }
    var showDone by remember { mutableStateOf(false) }
    var query by remember { mutableStateOf("") }
    val q = query.trim()
    val results = remember(all, q) { if (q.isEmpty()) emptyList() else all.filter { it.matches(q) }.sortedWith(cmpTask) }

    val findEmpty = {
        val cur = mondayOf(todayD)
        var s = ws + 7
        if (s < cur) s = cur
        var found = false
        for (i in 0 until 52) {
            val ks = (0..6).map { (s + it).toString() }.toSet()
            if (pend.none { it.date in ks }) { ws = s; selDay = null; found = true; break }
            s = s + 7
        }
        if (!found) toast("Tidak ada minggu kosong dalam 1 tahun ke depan")
    }

    val sd = selDay
    LazyColumn(Modifier.fillMaxSize(), contentPadding = PaddingValues(16.dp)) {
        if (all.isNotEmpty()) {
            item(key = "search") {
                Column {
                    SearchBar(query) { query = it; if (it.isNotBlank()) selDay = null }
                    Spacer(Modifier.height(16.dp))
                }
            }
        }
        item(key = "week") {
            Column {
                WeekCard(
                    ws = ws, pend = pend, selDay = sd,
                    onSel = { k -> selDay = if (selDay == k) null else k; query = "" },
                    onPrev = { ws = ws + (-7); selDay = null },
                    onNext = { ws = ws + 7; selDay = null },
                    onNow = { ws = mondayOf(todayD); selDay = null },
                    onEmpty = findEmpty,
                )
                Spacer(Modifier.height(24.dp))
            }
        }
        if (q.isNotEmpty()) {
            item(key = "rhead") {
                Text(
                    if (results.isEmpty()) "Tidak ada hasil untuk “$q”." else "${results.size} hasil untuk “$q”",
                    style = MaterialTheme.typography.labelLarge, color = t.mute, modifier = Modifier.padding(bottom = 4.dp),
                )
            }
            items(results, key = { it.id }) { TaskRowS(it, Modifier.animateItem()) }
        } else if (sd != null) {
            val ts = all.filter { it.date == sd }.sortedWith(cmpTask)
            item(key = "dhead") {
                Column {
                    TextButton(onClick = { selDay = null }) {
                        Icon(Icons.AutoMirrored.Filled.KeyboardArrowLeft, null, modifier = Modifier.size(20.dp))
                        Text("Kembali")
                    }
                    Text(dayTitle(sd), style = MaterialTheme.typography.titleMedium, modifier = Modifier.padding(start = 4.dp))
                    if (ts.isEmpty()) Text("Tidak ada tenggat di hari ini.", color = t.mute, modifier = Modifier.padding(vertical = 12.dp, horizontal = 4.dp))
                }
            }
            items(ts, key = { it.id }) { TaskRowS(it, Modifier.animateItem()) }
            item(key = "dadd") {
                TextButton(onClick = { onAdd(sd) }) {
                    Icon(Icons.Filled.Add, null, modifier = Modifier.size(20.dp))
                    Text("Tambah tenggat")
                }
            }
        } else {
            hd.groups.forEach { (k, list) ->
                item(key = "h-$k") {
                    Text(
                        LBL[k]!!, style = MaterialTheme.typography.labelLarge,
                        color = if (k == "late") t.red else t.mute,
                        modifier = Modifier.padding(bottom = 4.dp),
                    )
                }
                items(list, key = { it.id }) { TaskRowS(it, Modifier.animateItem()) }
                item(key = "s-$k") { Spacer(Modifier.height(24.dp)) }
            }
            if (done.isNotEmpty()) {
                item(key = "donehead") {
                    Row(
                        Modifier.fillMaxWidth().clickable { showDone = !showDone }.padding(vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text("Selesai (${done.size})", color = t.mute, modifier = Modifier.weight(1f))
                        Icon(if (showDone) Icons.Filled.KeyboardArrowUp else Icons.Filled.KeyboardArrowDown, null, tint = t.mute)
                    }
                }
                if (showDone) {
                    items(done, key = { it.id }) { TaskRowS(it, Modifier.animateItem()) }
                    item(key = "donedel") {
                        TextButton(
                            onClick = {
                                dialogs.confirm = ConfirmReq("Hapus semua yang selesai?", "${done.size} tenggat yang sudah selesai akan dihapus permanen.") {
                                    val n = Store.clearDone()
                                    toast("$n tenggat dihapus")
                                }
                            },
                            colors = ButtonDefaults.textButtonColors(contentColor = t.red),
                        ) {
                            Icon(Icons.Filled.Delete, null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Hapus semua yang selesai")
                        }
                    }
                }
            }
            if (all.isEmpty()) {
                item(key = "empty") {
                    Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(24.dp)).background(t.sf).padding(24.dp)) {
                        Text(greet(), style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Medium)
                        Text(
                            "Belum ada tenggat. Tempel pengumuman atau tulis jadwal pertamamu.",
                            color = t.mute, modifier = Modifier.padding(top = 6.dp, bottom = 20.dp),
                        )
                        Button(onClick = { onAdd("") }) {
                            Icon(Icons.Filled.Add, null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(8.dp))
                            Text("Tambah tenggat pertama")
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SearchBar(value: String, onChange: (String) -> Unit) {
    OutlinedTextField(
        value = value, onValueChange = onChange, singleLine = true,
        placeholder = { Text("Cari tenggat…") },
        leadingIcon = { Icon(Icons.Filled.Search, null) },
        trailingIcon = {
            if (value.isNotEmpty()) IconButton(onClick = { onChange("") }) { Icon(Icons.Filled.Close, "Hapus pencarian") }
        },
        shape = RoundedCornerShape(28.dp),
        modifier = Modifier.fillMaxWidth(),
    )
}

@Composable
private fun WeekCard(
    ws: D, pend: List<Task>, selDay: String?,
    onSel: (String) -> Unit, onPrev: () -> Unit, onNext: () -> Unit, onNow: () -> Unit, onEmpty: () -> Unit,
) {
    val t = LocalT.current
    val todayK = today().toString()
    var total = 0
    val days = (0..6).map { ws + it }
    val counts = days.map { d -> pend.filter { it.date == d.toString() }.also { total += it.size } }
    val isNow = ws == mondayOf(today())

    Column(
        Modifier.fillMaxWidth().clip(RoundedCornerShape(24.dp)).border(1.dp, t.ln, RoundedCornerShape(24.dp))
            .animateContentSize().padding(16.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text(weekRel(ws), style = MaterialTheme.typography.bodySmall, color = t.mute)
                Text(weekLabel(ws), style = MaterialTheme.typography.titleMedium)
            }
            IconButton(onClick = onPrev) { Icon(Icons.AutoMirrored.Filled.KeyboardArrowLeft, "Minggu sebelumnya") }
            IconButton(onClick = onNext) { Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, "Minggu berikutnya") }
        }
        Spacer(Modifier.height(8.dp))
        Row(Modifier.fillMaxWidth()) {
            days.forEachIndexed { i, d -> DayCell(i, d, counts[i], d.toString() == todayK, d.toString() == selDay) { onSel(d.toString()) } }
        }
        Spacer(Modifier.height(12.dp))
        Row(verticalAlignment = Alignment.CenterVertically) {
            // semua status punya latar: kosong (hijau lembut), ringan (biru lembut), padat (kuning)
            val (label, bg, fg) = when {
                total == 0 -> Triple("Minggu kosong", t.ok.copy(alpha = 0.16f), t.ok)
                total < 3 -> Triple("Minggu ringan ($total)", t.soft, t.brand)
                else -> Triple("Minggu padat ($total)", t.amber, t.ink)
            }
            Text(
                label, color = fg, fontWeight = FontWeight.Medium, fontSize = 13.sp,
                modifier = Modifier.clip(RoundedCornerShape(50)).background(bg).padding(horizontal = 12.dp, vertical = 4.dp),
            )
            Spacer(Modifier.weight(1f))
            if (!isNow) TextButton(onClick = onNow) { Text("Minggu ini", fontSize = 13.sp) }
            TextButton(onClick = onEmpty) { Text("Cari kosong", fontSize = 13.sp) }
        }
    }
}

@Composable
private fun RowScope.DayCell(i: Int, d: D, ts: List<Task>, isToday: Boolean, selected: Boolean, onClick: () -> Unit) {
    val t = LocalT.current
    val bg by animateColorAsState(if (selected) t.soft else Color.Transparent, tween(180), label = "day")
    Column(
        Modifier.weight(1f).clip(RoundedCornerShape(16.dp))
            .background(bg)
            .clickable(onClick = onClick).padding(vertical = 8.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        Text(DN[i], style = MaterialTheme.typography.bodySmall, color = t.mute)
        Box(
            Modifier.size(32.dp).clip(CircleShape).background(if (isToday) t.brand else Color.Transparent),
            contentAlignment = Alignment.Center,
        ) {
            Text("${d.d}", color = if (isToday) t.bg else t.ink, fontWeight = if (isToday) FontWeight.Medium else FontWeight.Normal, textAlign = TextAlign.Center)
        }
        Row(Modifier.height(8.dp), horizontalArrangement = Arrangement.spacedBy(2.dp), verticalAlignment = Alignment.CenterVertically) {
            ts.take(3).forEach { Box(Modifier.size(6.dp).clip(CircleShape).background(courseColor(it.course))) }
            if (ts.size > 3) Text("+${ts.size - 3}", fontSize = 10.sp, color = t.mute)
        }
    }
}