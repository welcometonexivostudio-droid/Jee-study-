package com.nexivo.jeelock
import android.content.Context
import java.util.Calendar

data class Slot(val start: Int, val end: Int, val name: String) {
  fun active(now: Int) = if (start < end) now >= start && now < end else now >= start || now < end
  val minutes get() = (end - start + 1440) % 1440
}
fun prefs(c: Context) = c.getSharedPreferences("s", Context.MODE_PRIVATE)
fun parse(text: String): List<Slot>? {
  val r = Regex("""([01]?\d|2[0-3]):([0-5]\d)\s*-\s*([01]?\d|2[0-3]):([0-5]\d)\s+(.+)""")
  return text.lines().filter { it.isNotBlank() }.map {
    val g = r.matchEntire(it.trim())?.groupValues ?: return null
    Slot(g[1].toInt() * 60 + g[2].toInt(), g[3].toInt() * 60 + g[4].toInt(), g[5])
  }
}
fun slots(c: Context) = parse(prefs(c).getString("plan", "")!!) ?: emptyList()
fun locked(c: Context): Boolean {
  val t = Calendar.getInstance()
  val now = t.get(Calendar.HOUR_OF_DAY) * 60 + t.get(Calendar.MINUTE)
  return slots(c).any { it.active(now) }
}
