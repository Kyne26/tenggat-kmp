package id.tenggat.app

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.MenuAnchorType
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TimePicker
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.material3.rememberTimePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog

val TYPES = listOf("Tugas", "Kuis", "UTS", "UAS", "Praktikum", "Presentasi", "Lomba", "Rapat", "Acara")

val LocalToast = staticCompositionLocalOf<(String) -> Unit> { {} }
val LocalDialogs = staticCompositionLocalOf { Dialogs() }

// ---------------- dialog bersama ----------------

class ConfirmReq(
    val title: String,
    val text: String = "",
    val items: List<String> = emptyList(),
    val ok: String = "Ya, hapus",
    val onOk: () -> Unit,
)

class Dialogs {
    var editing by mutableStateOf<String?>(null) // id tugas yang sedang diubah
    var confirm by mutableStateOf<ConfirmReq?>(null)
    /** Diisi App: tampilkan pesan dengan tombol aksi (mis. "Urungkan"). */
    var snackAction: ((msg: String, label: String, action: () -> Unit) -> Unit)? = null
}

fun Dialogs.askDelete(t: Task, toast: (String) -> Unit, after: () -> Unit = {}) {
    confirm = ConfirmReq("Hapus tenggat ini?", "“${t.label()}” akan dihapus permanen.") {
        Store.delete(t.id)
        after()
        val sa = snackAction
        if (sa != null) sa("Tenggat dihapus", "Urungkan") { Store.restore(t) } else toast("Tenggat dihapus")
    }
}

@Composable
fun DialogHost(d: Dialogs) {
    d.editing?.let { id -> Store.task(id)?.let { EditSheet(it, d) } }
    d.confirm?.let { req ->
        val t = LocalT.current
        AlertDialog(
            onDismissRequest = { d.confirm = null },
            containerColor = t.bg,
            title = { Text(req.title) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    if (req.text.isNotEmpty()) Text(req.text, color = t.mute)
                    req.items.forEach { Text("•  $it", color = t.mute) }
                }
            },
            dismissButton = { TextButton(onClick = { d.confirm = null }) { Text("Tidak") } },
            confirmButton = {
                Button(
                    onClick = { d.confirm = null; req.onOk() },
                    colors = ButtonDefaults.buttonColors(containerColor = t.red, contentColor = t.bg),
                ) { Text(req.ok) }
            },
        )
    }
}

// ---------------- baris tugas ----------------

@Composable
fun TaskRowS(t: Task, modifier: Modifier = Modifier) {
    val dialogs = LocalDialogs.current
    val toast = LocalToast.current
    TaskRow(
        t,
        onToggle = { Store.toggle(t.id) },
        onEdit = { dialogs.editing = t.id },
        onDelete = { dialogs.askDelete(t, toast) },
        modifier = modifier,
    )
}

@Composable
fun TaskRow(t: Task, onToggle: () -> Unit, onEdit: () -> Unit, onDelete: () -> Unit, modifier: Modifier = Modifier) {
    val col = LocalT.current
    val c = courseColor(t.course)
    // centang & pudar saat selesai dianimasikan
    val fill by animateColorAsState(if (t.done) c else Color.Transparent, tween(220), label = "chk")
    val fade by animateFloatAsState(if (t.done) 0.55f else 1f, tween(220), label = "fade")
    val tick by animateFloatAsState(if (t.done) 1f else 0f, tween(180), label = "tick")
    Column(modifier) {
        Row(
            Modifier.fillMaxWidth().alpha(fade).padding(vertical = 8.dp),
            verticalAlignment = Alignment.Top,
        ) {
            Box(
                Modifier.padding(top = 4.dp).size(24.dp).clip(CircleShape)
                    .background(fill)
                    .border(2.dp, c, CircleShape)
                    .clickable(onClick = onToggle),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    Icons.Filled.Check, "Tandai belum selesai", tint = col.bg,
                    modifier = Modifier.size(16.dp).scale(tick).alpha(tick),
                )
            }
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f).clickable(onClick = onEdit).padding(vertical = 4.dp)) {
                Text(
                    buildAnnotatedString {
                        append(t.course)
                        if (t.title.isNotBlank()) withStyle(SpanStyle(color = col.mute, fontWeight = FontWeight.Normal)) { append(" · ${t.title}") }
                    },
                    fontWeight = FontWeight.Medium,
                    textDecoration = if (t.done) TextDecoration.LineThrough else null,
                )
                Text(
                    fmt(t.date) + (if (t.time.isNotBlank()) ", jam " + fmtTime(t.time) else "") + " · " + rel(t.date),
                    style = MaterialTheme.typography.bodySmall,
                    color = col.mute,
                )
            }
            IconButton(onClick = onDelete) { Icon(Icons.Filled.Delete, "Hapus tenggat", tint = col.mute) }
        }
        HorizontalDivider(color = col.ln)
    }
}

// ---------------- draft & formulir ----------------

class Draft(course: String = "", title: String = "", date: String = "", time: String = "", remind: String = "", note: String = "") {
    var course by mutableStateOf(course)
    var title by mutableStateOf(title)
    var date by mutableStateOf(date)
    var time by mutableStateOf(time)
    var remind by mutableStateOf(remind)
    var note by mutableStateOf(note)
    /** Menit sebelum tenggat. Kalau terisi, pengingat ikut bergeser saat tanggal/jam tenggat diubah. */
    var offset by mutableStateOf<Int?>(null)
}

fun Task.toDraft(): Draft = Draft(course, title, date, time, remind, note).also { it.offset = inferOffset(date, time, remind) }

fun Draft.toNewTask() = Task(
    course = course.trim().ifEmpty { "Tanpa judul" }, title = title.trim(), date = date,
    time = time, note = note.trim(), remind = remind, reminded = false,
)

fun Draft.applyTo(t: Task) = t.copy(
    course = course.trim().ifEmpty { "Tanpa judul" }, title = title.trim(), date = date,
    time = time, note = note.trim(), remind = remind, reminded = false,
)

// ---------------- pengingat ----------------

private class Preset(val label: String, val minutes: Int)

private val PRESETS = listOf(
    Preset("Saat tenggat", 0),
    Preset("5 menit sebelum", 5),
    Preset("15 menit sebelum", 15),
    Preset("30 menit sebelum", 30),
    Preset("1 jam sebelum", 60),
    Preset("2 jam sebelum", 120),
    Preset("1 hari sebelum", 1440),
    Preset("2 hari sebelum", 2880),
    Preset("1 minggu sebelum", 10080),
)

private fun offsetLabel(min: Int): String = PRESETS.firstOrNull { it.minutes == min }?.label ?: when {
    min % 10080 == 0 -> "${min / 10080} minggu sebelum"
    min % 1440 == 0 -> "${min / 1440} hari sebelum"
    min % 60 == 0 -> "${min / 60} jam sebelum"
    else -> "$min menit sebelum"
}

/** Waktu tenggat dalam menit; tenggat tanpa jam dianggap pukul 09.00. */
private fun dueMinutes(date: String, time: String): Long? {
    val dd = parseD(date) ?: return null
    val (h, m) = parseHM(time.ifBlank { "09:00" }) ?: (9 to 0)
    return dd.epoch * 1440 + h * 60 + m
}

/** Pengingat lama (tersimpan sebagai tanggal+jam) dibaca balik jadi "berapa menit sebelum tenggat". */
private fun inferOffset(date: String, time: String, remind: String): Int? {
    if (remind.isBlank()) return null
    val due = dueMinutes(date, time) ?: return null
    val rs = remindStamp(remind) ?: return null
    val diff = due - rs.minutes
    return if (diff >= 0 && diff <= 525_600L) diff.toInt() else null
}

private fun computeRemind(d: Draft, minutes: Int) {
    val date = parseD(d.date) ?: return
    val (h, m) = parseHM(d.time.ifBlank { "09:00" }) ?: (9 to 0)
    d.remind = shiftRemind(date, h, m, minutes)
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun OffsetDialog(onSet: (Int) -> Unit, onDismiss: () -> Unit) {
    var n by remember { mutableStateOf("") }
    var unit by remember { mutableStateOf(60) }
    val units = listOf("Menit" to 1, "Jam" to 60, "Hari" to 1440, "Minggu" to 10080)
    val amount = n.toIntOrNull()
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = LocalT.current.bg,
        title = { Text("Ingatkan sebelum tenggat") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                OutlinedTextField(
                    value = n, onValueChange = { v -> n = v.filter { it.isDigit() }.take(4) },
                    label = { Text("Berapa lama sebelum?") }, singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    modifier = Modifier.fillMaxWidth(),
                )
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    units.forEach { (l, mult) ->
                        FilterChip(selected = unit == mult, onClick = { unit = mult }, label = { Text(l) })
                    }
                }
            }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Batal") } },
        confirmButton = {
            TextButton(enabled = amount != null && amount > 0, onClick = { onSet(amount!! * unit) }) { Text("Atur") }
        },
    )
}

/** Dropdown pengingat: pilihan cepat, "sebelum tenggat" dengan angka sendiri, atau tanggal & jam tertentu. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ReminderField(d: Draft) {
    val t = LocalT.current
    var expanded by remember { mutableStateOf(false) }
    var dlg by remember { mutableStateOf(0) } // 0 tutup, 1 angka sebelum tenggat, 2 pilih tanggal, 3 pilih jam
    var rDate by remember { mutableStateOf<D?>(null) }
    val off = d.offset
    val label = when {
        off != null -> offsetLabel(off)
        d.remind.isNotBlank() -> "Tanggal & jam tertentu"
        else -> "Tidak ada"
    }

    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        ExposedDropdownMenuBox(expanded = expanded, onExpandedChange = { expanded = it }) {
            OutlinedTextField(
                value = label, onValueChange = {}, readOnly = true, singleLine = true,
                label = { Text("Ingatkan saya (boleh kosong)") },
                leadingIcon = { Icon(Icons.Filled.Notifications, null) },
                trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = expanded) },
                modifier = Modifier.menuAnchor(MenuAnchorType.PrimaryNotEditable).fillMaxWidth(),
            )
            ExposedDropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
                DropdownMenuItem(
                    text = { Text("Tidak ada") },
                    onClick = { d.offset = null; d.remind = ""; expanded = false },
                )
                PRESETS.forEach { p ->
                    DropdownMenuItem(
                        text = { Text(p.label) },
                        onClick = {
                            d.offset = p.minutes
                            computeRemind(d, p.minutes)
                            requestNotificationPermission { }
                            expanded = false
                        },
                    )
                }
                HorizontalDivider(color = t.ln)
                DropdownMenuItem(text = { Text("Sebelum tenggat (atur sendiri)…") }, onClick = { expanded = false; dlg = 1 })
                DropdownMenuItem(text = { Text("Tanggal & jam tertentu…") }, onClick = { expanded = false; dlg = 2 })
            }
        }
        if (d.remind.isNotBlank()) {
            val st = remindStamp(d.remind)
            val past = st != null && st.minutes <= nowLocal().minutes
            Text(
                if (past) "Waktu ini sudah lewat, pengingat tidak akan berbunyi: ${fmtRemind(d.remind)}"
                else "Berbunyi: ${fmtRemind(d.remind)}",
                style = MaterialTheme.typography.bodySmall, color = if (past) t.red else t.mute,
            )
        } else if (off != null) {
            Text("Pilih tanggal tenggat dulu, pengingat dihitung dari sana.", style = MaterialTheme.typography.bodySmall, color = t.mute)
        }
    }

    if (dlg == 1) OffsetDialog(
        onSet = { min -> d.offset = min; computeRemind(d, min); requestNotificationPermission { }; dlg = 0 },
        onDismiss = { dlg = 0 },
    )
    if (dlg == 2) DatePickDialog(parseD(d.date) ?: today(), onPick = { rDate = it; dlg = 3 }, onDismiss = { dlg = 0 })
    if (dlg == 3) TimePickDialog(
        d.time.ifBlank { "09:00" },
        onPick = { d.offset = null; d.remind = "${rDate}T$it"; dlg = 0; requestNotificationPermission { } },
        onClear = null,
        onDismiss = { dlg = 0 },
    )
}

@Composable
private fun PickerButton(label: String, text: String, modifier: Modifier, onClick: () -> Unit) {
    Column(modifier) {
        Text(label, style = MaterialTheme.typography.bodySmall, color = LocalT.current.mute)
        OutlinedButton(onClick = onClick, modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(12.dp)) {
            Text(text, maxLines = 1)
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DatePickDialog(initial: D?, onPick: (D) -> Unit, onDismiss: () -> Unit) {
    val st = rememberDatePickerState(initialSelectedDateMillis = (initial ?: today()).epoch * 86_400_000L)
    DatePickerDialog(
        onDismissRequest = onDismiss,
        confirmButton = {
            TextButton(onClick = { st.selectedDateMillis?.let { onPick(civilFromDays(it / 86_400_000L)) } ?: onDismiss() }) { Text("OK") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Batal") } },
    ) { DatePicker(state = st) }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TimePickDialog(initial: String, onPick: (String) -> Unit, onClear: (() -> Unit)?, onDismiss: () -> Unit) {
    val (h, m) = parseHM(initial) ?: (9 to 0)
    val st = rememberTimePickerState(initialHour = h, initialMinute = m, is24Hour = true)
    Dialog(onDismissRequest = onDismiss) {
        Surface(shape = RoundedCornerShape(28.dp), color = LocalT.current.bg, tonalElevation = 6.dp) {
            Column(Modifier.padding(24.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                TimePicker(state = st)
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                    if (onClear != null) TextButton(onClick = onClear) { Text("Kosongkan") }
                    TextButton(onClick = onDismiss) { Text("Batal") }
                    TextButton(onClick = { onPick("${pad(st.hour)}:${pad(st.minute)}") }) { Text("OK") }
                }
            }
        }
    }
}

/** Dropdown yang juga bisa diketik: pilih dari daftar, atau tulis jenis sendiri. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun TypeField(d: Draft) {
    var expanded by remember { mutableStateOf(false) }
    val q = d.title.trim()
    // teks kosong / sudah cocok persis dengan satu pilihan: tampilkan semua; selain itu saring sesuai ketikan
    val options = if (q.isEmpty() || TYPES.any { it.equals(q, ignoreCase = true) }) TYPES
    else TYPES.filter { it.contains(q, ignoreCase = true) }
    val open = expanded && options.isNotEmpty()
    ExposedDropdownMenuBox(expanded = open, onExpandedChange = { expanded = it }) {
        OutlinedTextField(
            value = d.title,
            onValueChange = { d.title = it; expanded = true },
            label = { Text("Jenis (boleh kosong)") },
            placeholder = { Text("Pilih atau tulis sendiri") },
            singleLine = true,
            trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = open) },
            modifier = Modifier.menuAnchor(MenuAnchorType.PrimaryEditable).fillMaxWidth(),
        )
        ExposedDropdownMenu(expanded = open, onDismissRequest = { expanded = false }) {
            options.forEach { ty ->
                DropdownMenuItem(
                    text = { Text(ty) },
                    onClick = { d.title = ty; expanded = false },
                    contentPadding = ExposedDropdownMenuDefaults.ItemContentPadding,
                )
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun TaskForm(d: Draft) {
    val t = LocalT.current
    var pickDate by remember { mutableStateOf(false) }
    var pickTime by remember { mutableStateOf(false) }
    val parsed = parseD(d.date)

    // tanggal/jam tenggat berubah: pengingat "X sebelum tenggat" ikut bergeser
    LaunchedEffect(d.date, d.time) { d.offset?.let { computeRemind(d, it) } }

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        OutlinedTextField(
            value = d.course, onValueChange = { d.course = it },
            label = { Text("Kegiatan") }, placeholder = { Text("Mata kuliah, lomba, rapat, dll") },
            singleLine = true, modifier = Modifier.fillMaxWidth(),
        )
        TypeField(d)
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            PickerButton("Tanggal", parsed?.let { fmt(it.toString()) + " " + it.y } ?: "Pilih tanggal", Modifier.weight(1f)) { pickDate = true }
            PickerButton("Jam (boleh kosong)", if (d.time.isBlank()) "Pilih jam" else fmtTime(d.time), Modifier.weight(1f)) { pickTime = true }
        }
        if (parsed != null) Text("${longDate(d.date)} · ${rel(d.date)}", style = MaterialTheme.typography.bodySmall, color = t.mute)

        ReminderField(d)

        OutlinedTextField(
            value = d.note, onValueChange = { d.note = it },
            label = { Text("Catatan (boleh kosong)") }, minLines = 3, modifier = Modifier.fillMaxWidth(),
        )
    }

    if (pickDate) DatePickDialog(parsed, onPick = { d.date = it.toString(); pickDate = false }, onDismiss = { pickDate = false })
    if (pickTime) TimePickDialog(
        d.time.ifBlank { "09:00" },
        onPick = { d.time = it; pickTime = false },
        onClear = { d.time = ""; pickTime = false },
        onDismiss = { pickTime = false },
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun EditSheet(task: Task, dialogs: Dialogs) {
    val t = LocalT.current
    val toast = LocalToast.current
    val draft = remember(task.id) { task.toDraft() }
    ModalBottomSheet(
        onDismissRequest = { dialogs.editing = null },
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        containerColor = t.bg,
    ) {
        Column(
            Modifier.fillMaxWidth().verticalScroll(rememberScrollState()).padding(horizontal = 20.dp).padding(bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            Text("Ubah tenggat", style = MaterialTheme.typography.titleLarge)
            TaskForm(draft)
            Row(verticalAlignment = Alignment.CenterVertically) {
                TextButton(
                    onClick = { dialogs.askDelete(task, toast) { dialogs.editing = null } },
                    colors = ButtonDefaults.textButtonColors(contentColor = t.red),
                ) {
                    Icon(Icons.Filled.Delete, null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Hapus")
                }
                Spacer(Modifier.weight(1f))
                TextButton(onClick = { dialogs.editing = null }) { Text("Batal") }
                Button(onClick = {
                    if (draft.date.isNotBlank()) {
                        Store.update(task.id) { draft.applyTo(it) }
                        dialogs.editing = null
                        toast("Perubahan disimpan")
                    }
                }) { Text("Simpan") }
            }
        }
    }
}