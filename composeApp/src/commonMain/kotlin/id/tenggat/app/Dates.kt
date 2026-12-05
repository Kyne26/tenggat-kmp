package id.tenggat.app

// Tanggal tanpa library eksternal: aman dari perubahan versi kotlinx-datetime.

fun pad(n: Int): String = n.toString().padStart(2, '0')

private fun daysFromCivil(y0: Int, m: Int, d: Int): Long {
    val y = (if (m <= 2) y0 - 1 else y0).toLong()
    val era = (if (y >= 0) y else y - 399) / 400
    val yoe = y - era * 400
    val doy = (153 * (m + (if (m > 2) -3 else 9)) + 2) / 5 + d - 1
    val doe = yoe * 365 + yoe / 4 - yoe / 100 + doy
    return era * 146097 + doe - 719468
}

fun civilFromDays(z0: Long): D {
    val z = z0 + 719468
    val era = (if (z >= 0) z else z - 146096) / 146097
    val doe = z - era * 146097
    val yoe = (doe - doe / 1460 + doe / 36524 - doe / 146096) / 365
    val y = yoe + era * 400
    val doy = doe - (365 * yoe + yoe / 4 - yoe / 100)
    val mp = (5 * doy + 2) / 153
    val d = doy - (153 * mp + 2) / 5 + 1
    val m = mp + (if (mp < 10) 3 else -9)
    return D((y + (if (m <= 2) 1 else 0)).toInt(), m.toInt(), d.toInt())
}

/** Satu hari kalender (tahun, bulan 1..12, tanggal). toString() = "YYYY-MM-DD", sama dengan format di versi web. */
data class D(val y: Int, val m: Int, val d: Int) : Comparable<D> {
    val epoch: Long get() = daysFromCivil(y, m, d)
    operator fun plus(n: Int): D = civilFromDays(epoch + n)
    /** 0 = Senin ... 6 = Minggu */
    fun dow(): Int = (((epoch + 3) % 7 + 7) % 7).toInt()
    override fun compareTo(other: D): Int = epoch.compareTo(other.epoch)
    override fun toString(): String = "$y-${pad(m)}-${pad(d)}"
}

/** Waktu dinding (jam lokal perangkat) sampai menit. */
class Stamp(val y: Int, val m: Int, val d: Int, val h: Int, val min: Int) {
    val minutes: Long get() = D(y, m, d).epoch * 1440 + h * 60 + min
}

/** Waktu lokal sekarang. Diisi per platform. */
expect fun nowLocal(): Stamp

fun today(): D = nowLocal().let { D(it.y, it.m, it.d) }

fun daysInMonth(y: Int, m: Int): Int = when (m) {
    2 -> if ((y % 4 == 0 && y % 100 != 0) || y % 400 == 0) 29 else 28
    4, 6, 9, 11 -> 30
    else -> 31
}

fun validD(y: Int, m: Int, d: Int): D? =
    if (m in 1..12 && d in 1..daysInMonth(y, m)) D(y, m, d) else null

fun parseD(s: String): D? {
    val p = s.split("-")
    if (p.size != 3) return null
    val y = p[0].toIntOrNull() ?: return null
    val m = p[1].toIntOrNull() ?: return null
    val d = p[2].toIntOrNull() ?: return null
    return validD(y, m, d)
}

fun mondayOf(d: D): D = d + (-d.dow())

val MN = listOf("Januari", "Februari", "Maret", "April", "Mei", "Juni", "Juli", "Agustus", "September", "Oktober", "November", "Desember")
val MN3 = MN.map { it.take(3) }
val DN = listOf("Sen", "Sel", "Rab", "Kam", "Jum", "Sab", "Min")
val DNL = listOf("Senin", "Selasa", "Rabu", "Kamis", "Jumat", "Sabtu", "Minggu")

fun fmt(k: String): String =
    parseD(k)?.let { "${DN[it.dow()]}, ${it.d} ${MN3[it.m - 1]}" } ?: k

fun longDate(k: String): String =
    parseD(k)?.let { "${DNL[it.dow()]}, ${it.d} ${MN[it.m - 1]} ${it.y}" } ?: k

fun dayTitle(k: String): String =
    parseD(k)?.let { "${DNL[it.dow()]}, ${it.d} ${MN[it.m - 1]}" } ?: k

fun diffDays(k: String): Int = ((parseD(k)?.epoch ?: today().epoch) - today().epoch).toInt()

fun rel(k: String): String {
    val n = diffDays(k)
    return when {
        n == 0 -> "Hari ini"
        n == 1 -> "Besok"
        n == 2 -> "Lusa"
        n > 0 -> "$n hari lagi"
        else -> "${-n} hari lalu"
    }
}

fun fmtTime(t: String): String = t.replace(":", ".")

fun parseHM(s: String): Pair<Int, Int>? {
    val p = s.split(":")
    if (p.size < 2) return null
    val h = p[0].toIntOrNull() ?: return null
    val m = p[1].toIntOrNull() ?: return null
    return if (h in 0..23 && m in 0..59) h to m else null
}

/** Pengingat disimpan sebagai "YYYY-MM-DDTHH:mm" (sama dengan input datetime-local di versi web). */
fun remindStamp(s: String): Stamp? {
    val p = s.split("T")
    if (p.size != 2) return null
    val d = parseD(p[0]) ?: return null
    val hm = parseHM(p[1]) ?: return null
    return Stamp(d.y, d.m, d.d, hm.first, hm.second)
}

fun shiftRemind(date: D, h: Int, m: Int, minus: Int): String {
    val total = date.epoch * 1440 + h * 60 + m - minus
    val day = total.floorDiv(1440L)
    val rem = (total - day * 1440).toInt()
    return "${civilFromDays(day)}T${pad(rem / 60)}:${pad(rem % 60)}"
}

fun fmtRemind(s: String): String {
    val st = remindStamp(s) ?: return s
    val d = D(st.y, st.m, st.d)
    return "${DN[d.dow()]}, ${st.d} ${MN3[st.m - 1]} ${pad(st.h)}.${pad(st.min)}"
}
