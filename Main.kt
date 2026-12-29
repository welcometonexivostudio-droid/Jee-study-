package com.nexivo.jeelock
import android.app.Activity
import android.app.AlertDialog
import android.content.Intent
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import android.widget.*
import java.time.LocalDate

class Main : Activity() {
  override fun onCreate(b: Bundle?) {
    super.onCreate(b)
    if (Build.VERSION.SDK_INT >= 33) requestPermissions(arrayOf("android.permission.POST_NOTIFICATIONS"), 1)
  }
  override fun onResume() { super.onResume(); draw() }

  private fun draw() {
    val p = prefs(this)
    val box = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; setPadding(40, 80, 40, 80) }
    fun label(s: String, size: Float = 16f) = box.addView(TextView(this).apply { text = s; textSize = size })
    fun button(s: String, f: () -> Unit) = box.addView(Button(this).apply { text = s; setOnClickListener { f() } })
    val lock = locked(this)
    label(if (lock) "LOCKED: study time" else "Free time", 26f)

    label("Today's checklist", 20f)
    val key = "done" + LocalDate.now()
    val done = p.getStringSet(key, emptySet())!!.toMutableSet()
    slots(this).forEach { s ->
      val id = "%02d:%02d-%02d:%02d %s".format(s.start / 60, s.start % 60, s.end / 60, s.end % 60, s.name)
      box.addView(CheckBox(this).apply {
        text = id; isChecked = id in done
        setOnCheckedChangeListener { _, on ->
          if (on) done.add(id) else done.remove(id)
          p.edit().putStringSet(key, HashSet(done)).apply()
        }
      })
    }

    if (!lock) {
      label("Timetable, one task per line", 20f)
      val plan = EditText(this).apply { setText(p.getString("plan", "")); hint = "06:00-08:00 Physics"; minLines = 4 }
      box.addView(plan)
      label("YouTube study words (channel names too), comma separated")
      val words = EditText(this).apply { setText(p.getString("words", "jee,physics,chemistry,math,lecture")) }
      box.addView(words)
      button("Save (locks during these times)") {
        val list = parse(plan.text.toString())
        if (list == null || list.sumOf { it.minutes } > 14 * 60) toast("Use HH:MM-HH:MM Name, max 14 hours a day")
        else AlertDialog.Builder(this).setMessage("You cannot edit or unlock during these times. Save?")
          .setPositiveButton("Save") { _, _ ->
            p.edit().putString("plan", plan.text.toString()).putString("words", words.text.toString()).apply()
            Alarm.schedule(this); draw()
          }.setNegativeButton("Cancel", null).show()
      }
      button("Choose apps allowed while locked") { pickApps() }
    }
    button("Turn on blocker (Accessibility)") { startActivity(Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS)) }
    setContentView(ScrollView(this).apply { addView(box) })
  }

  private fun pickApps() {
    val apps = packageManager.queryIntentActivities(Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER), 0)
      .map { it.loadLabel(packageManager).toString() to it.activityInfo.packageName }
      .filter { it.second != packageName && it.second != "com.google.android.youtube" }.sortedBy { it.first }
    val chosen = prefs(this).getStringSet("allow", emptySet())!!.toMutableSet()
    AlertDialog.Builder(this)
      .setMultiChoiceItems(apps.map { it.first }.toTypedArray(), apps.map { it.second in chosen }.toBooleanArray()) { _, i, on ->
        if (on) chosen.add(apps[i].second) else chosen.remove(apps[i].second)
      }
      .setPositiveButton("Done") { _, _ -> if (!locked(this)) prefs(this).edit().putStringSet("allow", chosen).apply() }
      .show()
  }
  private fun toast(s: String) = Toast.makeText(this, s, Toast.LENGTH_LONG).show()
}
