package com.rahuldahale.daybook

import android.Manifest
import android.app.AlarmManager
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.media.AudioAttributes
import android.media.MediaPlayer
import android.net.Uri
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneId

object Notifier {
    val tones = listOf("none", "chime", "bell", "pulse", "soft", "ripple")

    fun label(t: String): String = if (t == "none") "Silent" else t.replaceFirstChar { it.uppercase() }

    private fun res(t: String): Int = when (t) {
        "chime" -> R.raw.tone_chime
        "bell" -> R.raw.tone_bell
        "pulse" -> R.raw.tone_pulse
        "soft" -> R.raw.tone_soft
        "ripple" -> R.raw.tone_ripple
        else -> 0
    }

    fun ensureChannel(ctx: Context, kind: String, tone: String): String {
        val id = "${kind}_$tone"
        val nm = ctx.getSystemService(NotificationManager::class.java)
        if (nm.getNotificationChannel(id) == null) {
            val title = if (kind == "event") "Event reminders" else "To-do reminders"
            val ch = NotificationChannel(id, "$title (${label(tone)})", NotificationManager.IMPORTANCE_HIGH)
            ch.lockscreenVisibility = android.app.Notification.VISIBILITY_PRIVATE
            if (tone == "none") {
                ch.setSound(null, null)
            } else {
                val attrs = AudioAttributes.Builder()
                    .setUsage(AudioAttributes.USAGE_NOTIFICATION)
                    .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION).build()
                ch.setSound(Uri.parse("android.resource://${ctx.packageName}/${res(tone)}"), attrs)
            }
            nm.createNotificationChannel(ch)
        }
        return id
    }

    fun preview(ctx: Context, tone: String) {
        val r = res(tone)
        if (r == 0) return
        MediaPlayer.create(ctx, r)?.apply {
            setOnCompletionListener { it.release() }
            start()
        }
    }

    private fun pending(ctx: Context, id: String, kind: String, title: String, body: String, tone: String): PendingIntent {
        val i = Intent(ctx, AlarmReceiver::class.java)
            .putExtra("id", id).putExtra("kind", kind).putExtra("title", title)
            .putExtra("body", body).putExtra("tone", tone)
        return PendingIntent.getBroadcast(ctx, id.hashCode(), i, PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)
    }

    fun canExact(ctx: Context): Boolean {
        val am = ctx.getSystemService(AlarmManager::class.java)
        return Build.VERSION.SDK_INT < 31 || am.canScheduleExactAlarms()
    }

    fun schedule(ctx: Context, id: String, kind: String, title: String, body: String, whenMs: Long, tone: String) {
        if (whenMs <= System.currentTimeMillis()) return
        val am = ctx.getSystemService(AlarmManager::class.java)
        val pi = pending(ctx, id, kind, title, body, tone)
        try {
            if (canExact(ctx)) am.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, whenMs, pi)
            else am.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, whenMs, pi)
        } catch (e: SecurityException) {
            am.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, whenMs, pi)
        }
    }

    fun cancel(ctx: Context, id: String, kind: String) {
        ctx.getSystemService(AlarmManager::class.java).cancel(pending(ctx, id, kind, "", "", ""))
    }

    fun eventTime(e: Event): Long =
        LocalDate.parse(e.date).atTime(e.time?.let { LocalTime.parse(it) } ?: LocalTime.of(9, 0))
            .atZone(ZoneId.systemDefault()).toInstant().toEpochMilli()

    fun syncEvent(ctx: Context, e: Event) {
        val u = Store.data.users.firstOrNull { it.id == e.uid } ?: return
        val body = e.title + (e.time?.let { " at $it" } ?: "")
        schedule(ctx, "event_${e.id}", "event", "Event reminder", body, eventTime(e), u.toneEvent)
    }

    fun syncTask(ctx: Context, t: Task) {
        val u = Store.data.users.firstOrNull { it.id == t.uid } ?: return
        val due = t.due
        if (t.done || due == null) cancel(ctx, "task_${t.id}", "task")
        else schedule(ctx, "task_${t.id}", "task", "To-do reminder", t.text, due, u.toneTask)
    }

    fun rescheduleAll(ctx: Context) {
        Store.data.events.forEach { syncEvent(ctx, it) }
        Store.data.tasks.forEach { syncTask(ctx, it) }
    }

    fun show(ctx: Context, id: String, kind: String, title: String, body: String, tone: String) {
        if (Build.VERSION.SDK_INT >= 33 &&
            ContextCompat.checkSelfPermission(ctx, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
        ) return
        val ch = ensureChannel(ctx, kind, tone)
        val open = PendingIntent.getActivity(
            ctx, 0,
            Intent(ctx, MainActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP),
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )
        val pub = NotificationCompat.Builder(ctx, ch).setSmallIcon(R.drawable.ic_notif)
            .setContentTitle(title).setContentText("Tap to open Daybook").build()
        val n = NotificationCompat.Builder(ctx, ch)
            .setSmallIcon(R.drawable.ic_notif)
            .setContentTitle(title)
            .setContentText(body)
            .setStyle(NotificationCompat.BigTextStyle().bigText(body))
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setCategory(if (kind == "event") NotificationCompat.CATEGORY_EVENT else NotificationCompat.CATEGORY_REMINDER)
            .setVisibility(NotificationCompat.VISIBILITY_PRIVATE)
            .setPublicVersion(pub)
            .setContentIntent(open)
            .setAutoCancel(true)
            .build()
        try {
            NotificationManagerCompat.from(ctx).notify(id.hashCode(), n)
        } catch (e: SecurityException) {
        }
    }
}

class AlarmReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val id = intent.getStringExtra("id") ?: return
        Notifier.show(
            context, id,
            intent.getStringExtra("kind") ?: "event",
            intent.getStringExtra("title") ?: "Reminder",
            intent.getStringExtra("body") ?: "",
            intent.getStringExtra("tone") ?: "chime"
        )
    }
}

class BootReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        Notifier.rescheduleAll(context)
    }
}

object LauncherIcons {
    /** The launcher icon has one style per color. Light and dark mode only affect the app. */
    fun apply(ctx: Context, key: String) {
        val pm = ctx.packageManager
        Palettes.sortedByDescending { it.key == key }.forEach { p ->
            val name = "Icon" + p.key.replaceFirstChar { it.uppercase() }
            val cn = ComponentName(ctx.packageName, "${ctx.packageName}.$name")
            val state = if (p.key == key) PackageManager.COMPONENT_ENABLED_STATE_ENABLED else PackageManager.COMPONENT_ENABLED_STATE_DISABLED
            if (pm.getComponentEnabledSetting(cn) != state) pm.setComponentEnabledSetting(cn, state, PackageManager.DONT_KILL_APP)
        }
    }
}
