package com.nexivo.jeelock
import android.accessibilityservice.AccessibilityService
import android.content.Intent
import android.net.Uri
import android.view.accessibility.AccessibilityEvent
import android.view.accessibility.AccessibilityNodeInfo
import android.view.inputmethod.InputMethodManager
import android.widget.Toast

class Guard : AccessibilityService() {
  private var last = 0L
  private val yt = "com.google.android.youtube"
  override fun onServiceConnected() = Alarm.schedule(this)
  override fun onInterrupt() {}

  override fun onAccessibilityEvent(e: AccessibilityEvent) {
    if (!locked(this) || System.currentTimeMillis() - last < 1500) return
    val root = rootInActiveWindow ?: return
    val pkg = root.packageName?.toString() ?: return
    if (pkg == yt) { checkVideo(root); return }
    if (pkg !in allowed()) block(GLOBAL_ACTION_HOME)
  }

  private fun allowed(): Set<String> {
    val set = mutableSetOf(packageName, "android", "com.android.systemui", "com.android.phone",
      "com.android.server.telecom", "com.android.incallui", "com.samsung.android.incallui")
    listOf(Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_HOME), Intent(Intent.ACTION_DIAL, Uri.parse("tel:")))
      .forEach { i -> packageManager.resolveActivity(i, 0)?.let { set.add(it.activityInfo.packageName) } }
    getSystemService(InputMethodManager::class.java).enabledInputMethodList.forEach { set.add(it.packageName) }
    set.addAll(prefs(this).getStringSet("allow", emptySet())!!)
    return set
  }

  private fun checkVideo(root: AccessibilityNodeInfo) {
    fun find(id: String) = root.findAccessibilityNodeInfosByViewId("$yt:id/$id").firstOrNull()
    if (find("reel_recycler") != null) { block(GLOBAL_ACTION_BACK); return }
    if (find("watch_player") == null) return
    val texts = mutableListOf<String>()
    fun walk(n: AccessibilityNodeInfo?) {
      if (n == null || texts.size >= 6) return
      val t = (n.text ?: n.contentDescription)?.toString()
      if (t != null && t.length > 3) texts.add(t.lowercase())
      for (i in 0 until n.childCount) walk(n.getChild(i))
    }
    walk(find("watch_list") ?: return)
    if (texts.isEmpty()) return
    val top = texts.joinToString(" ")
    val bad = listOf("official music", "song", "lofi", "gaming", "gameplay", "trailer", "vlog", "comedy", "live stream match")
    val good = prefs(this).getString("words", "jee,physics,chemistry,math,lecture")!!
      .lowercase().split(",").map { it.trim() }.filter { it.isNotEmpty() }
    if (bad.any { it in top } || good.none { it in top }) block(GLOBAL_ACTION_BACK)
  }

  private fun block(action: Int) {
    last = System.currentTimeMillis()
    performGlobalAction(action)
    Toast.makeText(this, "BLOCKED. Go study.", Toast.LENGTH_SHORT).show()
  }
}
