package com.example.sololeveling

import android.Manifest
import android.app.AlarmManager
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.SharedPreferences
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import java.time.LocalDate
import java.util.Calendar
import kotlin.math.max

object Reminders {
    const val CHANNEL = "alanec_reminders"

    private fun alarmIntent(ctx: Context, kind: Int): PendingIntent =
        PendingIntent.getBroadcast(
            ctx,
            100 + kind,
            Intent(ctx, ReminderReceiver::class.java).putExtra("kind", kind),
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )

    private fun nextTrigger(minutes: Int): Long {
        val c = Calendar.getInstance()
        c.set(Calendar.HOUR_OF_DAY, minutes / 60)
        c.set(Calendar.MINUTE, minutes % 60)
        c.set(Calendar.SECOND, 0)
        c.set(Calendar.MILLISECOND, 0)
        if (c.timeInMillis <= System.currentTimeMillis() + 1000) c.add(Calendar.DAY_OF_YEAR, 1)
        return c.timeInMillis
    }

    // Plans the next morning (kind 0) and evening (kind 1) alarms from the saved settings.
    fun schedule(ctx: Context) {
        val sp = ctx.getSharedPreferences("sl", Context.MODE_PRIVATE)
        val am = ctx.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        val morning = sp.getBoolean("remMOn", true) || sp.getBoolean("remBossOn", true)
        val evening = sp.getBoolean("remEOn", true) || sp.getBoolean("remWOn", true)
        if (morning) {
            am.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, nextTrigger(sp.getInt("remMMin", 540)), alarmIntent(ctx, 0))
        } else {
            am.cancel(alarmIntent(ctx, 0))
        }
        if (evening) {
            am.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, nextTrigger(sp.getInt("remEMin", 1200)), alarmIntent(ctx, 1))
        } else {
            am.cancel(alarmIntent(ctx, 1))
        }
    }

    private fun questsLeft(sp: SharedPreferences, today: LocalDate): Int {
        val day = sp.getString("day", "") ?: ""
        if (day != today.toString()) return 5 // today's quests have not been opened yet
        val recovery=runCatching { today.toEpochDay() in LifeCodec.read(sp.getString("lifeV1",null)).restDays }.getOrDefault(false)
        if(recovery)return 0
        val total = (sp.getString("todayKeys", "") ?: "").split(",").count { it.isNotEmpty() }
        val pen = if (sp.getBoolean("penalty", false)) 1 else 0
        val done = (sp.getString("done", "") ?: "").split(",").count { it.isNotEmpty() && !it.startsWith("c") }
        return max(0, total + pen - done)
    }

    fun show(ctx: Context, kind: Int) {
        val sp = ctx.getSharedPreferences("sl", Context.MODE_PRIVATE)
        val today = LocalDate.now()
        val dow = today.dayOfWeek.value // 1 = Monday .. 7 = Sunday
        val left = questsLeft(sp, today)
        val streak = sp.getInt("streak", 0)
        val lines = mutableListOf<String>()
        if (kind == 0) {
            if (sp.getBoolean("remMOn", true) && left > 0) {
                lines.add("Квести дня чекають: $left. Серія: $streak дн.")
            }
            if (dow == 1 && sp.getBoolean("remBossOn", true)) {
                lines.add("Новий бос тижня! Відкрийте «Квести» → «Тижневі».")
            }
        } else {
            if (sp.getBoolean("remEOn", true) && left > 0) {
                lines.add("Лишилось квестів: $left. Не втрачайте серію ($streak дн.)!")
            }
            if (dow == 7 && sp.getBoolean("remWOn", true)) {
                lines.add("Тиждень добігає кінця: перегляньте тижневий звіт.")
            }
        }
        if (lines.isEmpty()) return

        val nm = ctx.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        nm.createNotificationChannel(NotificationChannel(CHANNEL, "Нагадування", NotificationManager.IMPORTANCE_DEFAULT))
        val open = PendingIntent.getActivity(
            ctx,
            200,
            Intent(ctx, MainActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP),
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )
        val n = NotificationCompat.Builder(ctx, CHANNEL)
            .setSmallIcon(R.drawable.ic_stat_star)
            .setContentTitle("Alanec Life UP")
            .setContentText(lines.joinToString(" "))
            .setStyle(NotificationCompat.BigTextStyle().bigText(lines.joinToString("\n")))
            .setContentIntent(open)
            .setAutoCancel(true)
            .build()
        val allowed = Build.VERSION.SDK_INT < 33 ||
            ctx.checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED
        if (allowed) {
            try {
                NotificationManagerCompat.from(ctx).notify(1000 + kind, n)
            } catch (e: SecurityException) {
            }
        }
    }
}

class ReminderReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val kind = intent.getIntExtra("kind", 0)
        try {
            Reminders.show(context, kind)
        } catch (e: Exception) {
        }
        Reminders.schedule(context) // plan the next day
    }
}

class BootReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        Reminders.schedule(context)
    }
}
