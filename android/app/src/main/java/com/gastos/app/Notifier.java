package com.gastos.app;

import android.Manifest;
import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.content.Context;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.net.Uri;
import android.os.Build;

import org.json.JSONObject;

/** Notificaciones: movimientos del banco, alertas de presupuesto y cierres de semana/mes. */
final class Notifier {
    static final String CHANNEL = "movimientos";
    private Notifier() {}

    static void channel(Context ctx) {
        NotificationManager nm = ctx.getSystemService(NotificationManager.class);
        if (nm.getNotificationChannel(CHANNEL) == null) {
            NotificationChannel ch = new NotificationChannel(CHANNEL, "Movimientos y resúmenes", NotificationManager.IMPORTANCE_DEFAULT);
            ch.setDescription("Gastos leídos de los SMS del banco, presupuestos y cierres de semana y mes");
            nm.createNotificationChannel(ch);
        }
    }

    static boolean allowed(Context ctx) {
        return Build.VERSION.SDK_INT < 33
                || ctx.checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED;
    }

    static void show(Context ctx, String json) {
        if (!allowed(ctx)) return;
        try {
            JSONObject n = new JSONObject(json);
            channel(ctx);
            int id = (int) (System.currentTimeMillis() % 1000000) + n.optString("title").hashCode() % 1000;
            Intent i = new Intent(Intent.ACTION_VIEW, Uri.parse("gastos://open?" + n.optString("q", "view=home")), ctx, MainActivity.class);
            i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
            PendingIntent pi = PendingIntent.getActivity(ctx, id, i, PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);
            Notification nt = new Notification.Builder(ctx, CHANNEL)
                    .setSmallIcon(R.drawable.ic_stat)
                    .setColor(0xFFD7263D)
                    .setContentTitle(n.optString("title"))
                    .setContentText(n.optString("text"))
                    .setStyle(new Notification.BigTextStyle().bigText(n.optString("text")))
                    .setContentIntent(pi)
                    .setAutoCancel(true)
                    .build();
            ctx.getSystemService(NotificationManager.class).notify(id, nt);
        } catch (Exception ignored) {}
    }
}
