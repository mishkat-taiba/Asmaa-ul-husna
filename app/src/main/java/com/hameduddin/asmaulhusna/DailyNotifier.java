package com.hameduddin.asmaulhusna;

import android.app.AlarmManager;
import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.os.Build;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.ZoneId;

/**
 * "Name of the day" notification. Uses an inexact alarm (no special permission needed), so it may
 * arrive a few minutes after the chosen time. Rescheduled after a restart or an app update.
 */
public class DailyNotifier extends BroadcastReceiver {
    static final String ACTION_SHOW = "com.hameduddin.asmaulhusna.DAILY";
    // Channel settings cannot change once created, so the no-badge version has a new id.
    private static final String CHANNEL = "daily_name_v2";
    private static final String OLD_CHANNEL = "daily_name";
    static final int NOTIFICATION_ID = 99;

    /** Private receiver (not exported): shows today's notification, then sets tomorrow's. */
    @Override
    public void onReceive(Context ctx, Intent intent) {
        if (ACTION_SHOW.equals(intent.getAction())) show(ctx);
        schedule(ctx);
    }

    /**
     * Receives only system broadcasts (restart, app update, time or time zone change) and
     * re-sets the alarm. It never shows a notification itself, so other apps cannot trigger one.
     */
    public static class Reschedule extends BroadcastReceiver {
        @Override
        public void onReceive(Context ctx, Intent intent) {
            String a = intent == null ? null : intent.getAction();
            if (!Intent.ACTION_BOOT_COMPLETED.equals(a) && !Intent.ACTION_MY_PACKAGE_REPLACED.equals(a)
                    && !Intent.ACTION_TIME_CHANGED.equals(a) && !Intent.ACTION_TIMEZONE_CHANGED.equals(a)) return;
            schedule(ctx);
        }
    }

    /** Sets (or cancels) the next notification according to Settings. */
    public static void schedule(Context ctx) {
        Prefs p = new Prefs(ctx);
        AlarmManager am = ctx.getSystemService(AlarmManager.class);
        if (am == null) return;
        PendingIntent pi = PendingIntent.getBroadcast(ctx, 1,
                new Intent(ctx, DailyNotifier.class).setAction(ACTION_SHOW),
                PendingIntent.FLAG_IMMUTABLE | PendingIntent.FLAG_UPDATE_CURRENT);
        am.cancel(pi);
        if (!p.dailyOn()) return;
        int minutes = p.dailyTime();
        LocalDateTime next = LocalDate.now().atStartOfDay().plusMinutes(minutes);
        if (!next.isAfter(LocalDateTime.now().plusSeconds(30))) next = next.plusDays(1);
        long when = next.atZone(ZoneId.systemDefault()).toInstant().toEpochMilli();
        am.setWindow(AlarmManager.RTC_WAKEUP, when, 10 * 60 * 1000L, pi);
    }

    static boolean canNotify(Context ctx) {
        if (Build.VERSION.SDK_INT < 33) return true;
        return ctx.checkSelfPermission(android.Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED;
    }

    static void show(Context ctx) {
        Prefs p = new Prefs(ctx);
        if (!p.dailyOn() || !canNotify(ctx)) return;
        NotificationManager nm = ctx.getSystemService(NotificationManager.class);
        if (nm == null) return;
        nm.deleteNotificationChannel(OLD_CHANNEL);
        NotificationChannel ch = new NotificationChannel(CHANNEL, L.t("Name of the day"),
                NotificationManager.IMPORTANCE_DEFAULT);
        ch.setShowBadge(false); // no dot or number on the app icon
        nm.createNotificationChannel(ch);

        int idx = SetMath.dailyName(LocalDate.now().toEpochDay(), p.rangeFrom(), p.rangeLen());
        String explanation = Content.get(ctx, idx, Content.EXPLANATION);
        String head = L.ar ? Names.arabic(idx) : Names.arabic(idx) + "  ·  " + Names.meaning(idx);
        String body = head + (explanation.isEmpty() ? "" : "\n\n" + explanation);

        Intent main = new Intent(ctx, MainActivity.class)
                .setFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
        PendingIntent open = PendingIntent.getActivities(ctx, 2,
                new Intent[]{main, DetailActivity.intent(ctx, idx)},
                PendingIntent.FLAG_IMMUTABLE | PendingIntent.FLAG_UPDATE_CURRENT);

        Notification n = new Notification.Builder(ctx, CHANNEL)
                .setSmallIcon(R.drawable.ic_notification)
                .setContentTitle(L.t("Name of the day: ") + Names.title(idx))
                .setContentText(head)
                .setStyle(new Notification.BigTextStyle().bigText(body))
                .setContentIntent(open)
                .setAutoCancel(true)
                .setBadgeIconType(Notification.BADGE_ICON_NONE)
                .setNumber(0)
                .build();
        nm.notify(NOTIFICATION_ID, n);
    }
}
