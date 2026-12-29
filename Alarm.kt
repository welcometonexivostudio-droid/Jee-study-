package com.nexivo.jeelock
import android.app.*
import android.content.*
import android.media.RingtoneManager
import android.media.AudioAttributes
import java.util.Calendar

class Alarm : BroadcastReceiver() {
  override fun onReceive(c: Context, i: Intent) {
    val nm = c.getSystemService(NotificationManager::class.java)
    val ch = NotificationChannel("a", "Study alarm", NotificationManager.IMPORTANCE_HIGH)
    ch.setSound(RingtoneManager.getDefaultUri(RingtoneManager.TYPE_ALARM),
      AudioAttributes.Builder().setUsage(AudioAttributes.USAGE_ALARM).build())
    nm.createNotificationChannel(ch)
    val n = Notification.Builder(c, "a").setSmallIcon(android.R.drawable.ic_lock_idle_alarm)
      .setContentTitle("Study now: " + i.getStringExtra("name")).setContentText("Swipe to stop the alarm").build()
    n.flags = n.flags or Notification.FLAG_INSISTENT
    nm.notify(1, n)
    schedule(c)
  }
  companion object {
    fun schedule(c: Context) {
      val am = c.getSystemService(AlarmManager::class.java)
      slots(c).forEach { s ->
        val t = Calendar.getInstance().apply {
          set(Calendar.HOUR_OF_DAY, s.start / 60); set(Calendar.MINUTE, s.start % 60)
          set(Calendar.SECOND, 0); set(Calendar.MILLISECOND, 0)
          if (timeInMillis <= System.currentTimeMillis()) add(Calendar.DATE, 1)
        }.timeInMillis
        val pi = PendingIntent.getBroadcast(c, s.start, Intent(c, Alarm::class.java).putExtra("name", s.name),
          PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)
        try { am.setAlarmClock(AlarmManager.AlarmClockInfo(t, pi), pi) } catch (e: SecurityException) {}
      }
    }
  }
}
