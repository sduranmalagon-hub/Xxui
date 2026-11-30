package com.gastos.app;

import android.Manifest;
import android.content.Context;
import android.content.pm.PackageManager;
import android.database.Cursor;
import android.provider.Telephony;

import org.json.JSONArray;
import org.json.JSONObject;

/** Lectura de la bandeja de SMS (compartida por la app y el modo segundo plano). */
final class SmsTools {
    private SmsTools() {}

    static boolean has(Context ctx) {
        return ctx.checkSelfPermission(Manifest.permission.READ_SMS) == PackageManager.PERMISSION_GRANTED;
    }

    static String read(Context ctx, String since) {
        JSONArray out = new JSONArray();
        if (!has(ctx)) return out.toString();
        long from;
        try { from = Long.parseLong(since); } catch (Exception e) { from = 0; }
        try (Cursor c = ctx.getContentResolver().query(Telephony.Sms.Inbox.CONTENT_URI,
                new String[]{Telephony.Sms.ADDRESS, Telephony.Sms.BODY, Telephony.Sms.DATE},
                Telephony.Sms.DATE + " > ?", new String[]{String.valueOf(from)}, Telephony.Sms.DATE + " ASC")) {
            int n = 0;
            while (c != null && c.moveToNext() && n++ < 2000) {
                JSONObject o = new JSONObject();
                o.put("from", c.getString(0) == null ? "" : c.getString(0));
                o.put("body", c.getString(1) == null ? "" : c.getString(1));
                o.put("date", c.getLong(2));
                out.put(o);
            }
        } catch (Exception ignored) {}
        return out.toString();
    }
}
