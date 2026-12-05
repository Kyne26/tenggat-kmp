package id.tenggat.app

// Port langsung dari parse-message.js. Semua diproses di perangkat.

class Parsed(
    val course: String,
    val title: String,
    val date: String,
    val from: String,
    val time: String,
    val note: String,
)

private val IC = RegexOption.IGNORE_CASE
private val MON = mapOf(
    "jan" to 0, "feb" to 1, "mar" to 2, "apr" to 3, "mei" to 4, "jun" to 5,
    "jul" to 6, "agu" to 7, "sep" to 8, "okt" to 9, "nov" to 10, "nop" to 10, "des" to 11,
)
private val WD = mapOf("senin" to 0, "selasa" to 1, "rabu" to 2, "kamis" to 3, "jumat" to 4, "sabtu" to 5, "minggu" to 6)

// kata penanda tanggal/jam: nama kegiatan selalu berhenti di sini
private val HARD = (
    "deadline dikumpul dikumpulkan dikumpulin kumpul paling lambat batas tenggat selambatnya sebelum " +
        "jam pukul pkl tanggal tgl hari besok lusa senin selasa rabu kamis jumat sabtu minggu depan"
    ).split(" ").toSet()
private val SOFT = (
    "ya yaa nih dong ada akan ini itu yg yang di ke lewat via untuk kelompok individu mohon harap " +
        "tolong jangan lupa dikerjakan dikirim dikirimkan"
    ).split(" ")
private val STOP = HARD + SOFT

private const val ACAD = "laporan praktikum|tugas|kuis|quiz|uts|uas|ujian|praktikum|presentasi|makalah|proyek|laporan"
private const val EVENT =
    "lomba|turnamen|kompetisi|olimpiade|pertandingan|rapat|meeting|acara|seminar|webinar|workshop|pelatihan|wawancara|interview|sidang|konser|reuni|latihan|kunjungan"
private val KW = Regex("\\b($ACAD|$EVENT)\\b", IC)
private val IS_EVENT = Regex("^($EVENT)$", IC)
private val KW_WORDS = ACAD.split("|").filter { !it.contains(" ") }.toSet()

private val LEAD = Regex("^(halo|hai|hi|hei|selamat|pagi|siang|sore|malam|reminder|pengingat|pengumuman|info|perhatian|jadwal|agenda|teman-teman|temen-temen|guys|semua|all)$", IC)
private val MONTH = Regex("^(jan|feb|mar|apr|mei|jun|jul|agu|sep|okt|nov|nop|des)", IC)
private val ROMAN = Regex("^(i|ii|iii|iv|v|vi)$", IC)
private val NEG = Regex("\\b(seperti|bukan|tanpa|jangan|tidak perlu|tak perlu|gak perlu|ga perlu)\\b", IC)
private val WS = Regex("\\s+")

private val R1 = Regex("""(\d{1,2})\s*(jan|feb|mar|apr|mei|jun|jul|agu|sep|okt|nov|nop|des)[a-z]*\.?(?:\s*(\d{4}))?""")
private val R2 = Regex("""\b(\d{1,2})[/-](\d{1,2})(?:[/-](\d{2,4}))?\b""")
private val R3 = Regex("""\b(hari ini|besok|lusa)\b""")
private val R4 = Regex("""\b(senin|selasa|rabu|kamis|jumat|sabtu|minggu)\b(\s+(?:minggu\s+)?(?:depan|ini))?""")
private val TIME = Regex("""(?:jam|pukul|pkl\.?)\s*(\d{1,2})(?:[.:](\d{2}))?|\b(\d{1,2})[.:](\d{2})\s*(?:wib|wita|wit)\b""", IC)

private class Cand(val i: Int, val d: D, val s: String)

private fun mk(d: Int, mi: Int, y: String, td: D): D? {
    if (mi !in 0..11) return null
    val yr = if (y.isNotEmpty()) y.toInt().let { if (it < 100) 2000 + it else it } else td.y
    var dt = validD(yr, mi + 1, d) ?: return null
    if (y.isEmpty() && dt < td + (-30)) dt = validD(yr + 1, mi + 1, d) ?: dt
    return dt
}

private fun clean(s: String): String = s.trim { !it.isLetterOrDigit() }

private fun pretty(w: String): String {
    if (ROMAN.containsMatchIn(w) || w.any { it.isDigit() }) return w.uppercase()
    if (w.length <= 5 && w == w.uppercase() && w.any { it in 'A'..'Z' }) return w
    return w.substring(0, 1).uppercase() + w.substring(1).lowercase()
}

private fun cap(w: String): String = w.substring(0, 1).uppercase() + w.substring(1).lowercase()

private fun stripLead(str: String): String {
    val toks = str.split(WS).filter { it.isNotEmpty() }
    var i = 0
    while (i < toks.size && (clean(toks[i]).isEmpty() || LEAD.containsMatchIn(clean(toks[i])))) i++
    return toks.drop(i).joinToString(" ")
}

// ambil beberapa kata dari awal teks, berhenti di kata penanda (deadline, jam, hari, tanggal, dst)
private fun takeCourse(str: String, kw: Boolean = false, loose: Boolean = false, max: Int = 4): String {
    val stop = if (loose) HARD else STOP
    val toks = str.split(WS).filter { it.isNotEmpty() }
    val out = mutableListOf<String>()
    var i = 0
    while (i < toks.size && clean(toks[i]).isEmpty()) i++
    while (i < toks.size && out.size < max) {
        val raw = toks[i]
        val w = clean(raw)
        val lw = w.lowercase()
        if (w.isEmpty() || lw in stop || (kw && lw in KW_WORDS)) break
        if (w.all { it.isDigit() }) {
            if (out.isEmpty() || w.length > 1 || MONTH.containsMatchIn(clean(toks.getOrElse(i + 1) { "" }))) break
        } else if (w.any { it.isDigit() } && w.any { it in ".:/-" }) break
        out += pretty(w)
        if (raw.last() in ",.:;!?") break
        i++
    }
    return out.joinToString(" ")
}

// cari kata kunci jenis/kegiatan, tapi lewati yang sedang dinegasikan ("tidak perlu seperti makalah")
private fun findKw(text: String): MatchResult? =
    KW.findAll(text).firstOrNull { m ->
        !NEG.containsMatchIn(text.substring(maxOf(0, m.range.first - 30), m.range.first))
    }

// judul di baris pertama sebelum titik dua: "Pengantar sains data M7: dari file ..." -> "Pengantar Sains Data M7"
private fun findHeading(text: String): String {
    val line = text.split("\n").map { it.trim() }.firstOrNull { it.isNotEmpty() } ?: ""
    val i = line.indexOf(":")
    if (i < 3) return ""
    val head = stripLead(line.substring(0, i))
    val first = clean(head.split(WS).firstOrNull() ?: "").lowercase()
    if (first.isEmpty() || first in HARD || KW.containsMatchIn(head) ||
        Regex("""\d{1,2}\s*[/-]\s*\d{1,2}|\b(jam|pukul)\b""", IC).containsMatchIn(head)
    ) return ""
    if (head.split(WS).size > 7) return ""
    return takeCourse(head, loose = true, max = 7)
}

fun parseMessage(text: String): Parsed {
    val td = today()
    val t = text.lowercase().replace(Regex("jum['’]at"), "jumat")
    val c = mutableListOf<Cand>()

    R1.findAll(t).forEach { m ->
        val mi = MON[m.groupValues[2]] ?: return@forEach
        mk(m.groupValues[1].toInt(), mi, m.groupValues[3], td)?.let { c += Cand(m.range.first, it, m.value.trim()) }
    }
    R2.findAll(t).forEach { m ->
        mk(m.groupValues[1].toInt(), m.groupValues[2].toInt() - 1, m.groupValues[3], td)
            ?.let { c += Cand(m.range.first, it, m.value) }
    }
    R3.findAll(t).forEach { m ->
        val n = when (m.groupValues[1]) { "besok" -> 1; "lusa" -> 2; else -> 0 }
        c += Cand(m.range.first, td + n, m.value)
    }
    R4.findAll(t).forEach { m ->
        val wd = m.groupValues[1]
        val suf = m.groupValues[2]
        val rest = t.substring(m.range.last + 1)
        if (wd == "minggu" && (suf.isNotEmpty() || Regex("^\\s*(depan|ini|lalu|ke)").containsMatchIn(rest))) return@forEach
        val k = WD[wd] ?: return@forEach
        val mon = td + (-td.dow())
        val d = when {
            suf.isNotEmpty() && "depan" in suf -> mon + (7 + k)
            suf.isNotEmpty() -> mon + k
            else -> (mon + k).let { if (it < td) it + 7 else it }
        }
        c += Cand(m.range.first, d, m.value.trim())
    }
    c.sortBy { it.i }
    val k = Regex("dikumpul|deadline|paling lambat|batas|sebelum|selambatnya|tenggat").find(t)?.range?.first ?: -1
    val pick = (if (k >= 0) c.firstOrNull { it.i >= k } else null) ?: c.firstOrNull()

    // jam: "jam 11", "pukul 10.30", "16.00 WIB"; "jam 3 sore" -> 15:00
    var time = ""
    TIME.find(text)?.let { tm ->
        var h = tm.groupValues[1].ifEmpty { tm.groupValues[3] }.toInt()
        val mi = tm.groupValues[2].ifEmpty { tm.groupValues[4] }.ifEmpty { "00" }
        val after = text.substring(tm.range.last + 1)
        if (h < 12 && Regex("^\\s*(sore|malam)", IC).containsMatchIn(after)) h += 12
        else if (h in 1..10 && Regex("^\\s*siang", IC).containsMatchIn(after)) h += 12
        if (h < 24) time = pad(h) + ":" + mi
    }

    // nama kegiatan (course) dan jenis (title)
    var course = findHeading(text)
    var title = ""
    val kw = findKw(text)
    if (kw != null) {
        val w = kw.value
        if (IS_EVENT.containsMatchIn(w)) {
            if (course.isNotEmpty()) title = cap(w)
            else course = takeCourse(text.substring(kw.range.first), max = 6) // "lomba marathon" -> "Lomba Marathon"
        } else {
            title = if (Regex("^(uts|uas)$", IC).containsMatchIn(w)) w.uppercase() else cap(w)
            if (course.isEmpty()) course = takeCourse(text.substring(kw.range.first + w.length)) // "tugas Basis Data" -> "Basis Data"
        }
    }
    if (course.isEmpty()) course = takeCourse(stripLead(text), kw = true)
    if (course.isEmpty()) course = takeCourse(stripLead(text), kw = true, loose = true, max = 6)
    if (title.isEmpty() && kw == null &&
        Regex("deadline|dikumpul|tenggat|paling lambat|kerjakan|buat dalam|buatlah|jelaskan|penjelasan|analisis", IC).containsMatchIn(text)
    ) title = "Tugas"

    return Parsed(
        course = course,
        title = title,
        date = pick?.d?.toString() ?: "",
        from = pick?.s ?: "",
        time = time,
        note = text.trim().take(600),
    )
}
