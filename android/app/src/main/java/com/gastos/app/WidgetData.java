package com.gastos.app;

import android.app.PendingIntent;
import android.appwidget.AppWidgetManager;
import android.content.ComponentName;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.RectF;
import android.graphics.Typeface;
import android.net.Uri;
import android.os.Bundle;
import android.widget.RemoteViews;

import org.json.JSONObject;

import java.time.LocalDate;
import java.util.Locale;

/** Guarda el resumen que manda la app y dibuja los widgets. */
final class WidgetData {
    private static final String PREFS = "widget";
    private static final int INK = 0xFF141414, MELLOW = 0xFFD7263D, BERRY = 0xFF141414, EMPTY = 0xFFD9D9D9;
    private static final String[] MES = {"enero","febrero","marzo","abril","mayo","junio","julio","agosto","septiembre","octubre","noviembre","diciembre"};
    private static final String DIAS = "LMXJVSD";

    private WidgetData() {}

    static void save(Context ctx, String json) {
        ctx.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit().putString("data", json).apply();
        updateAll(ctx);
    }

    static void updateAll(Context ctx) {
        AppWidgetManager mgr = AppWidgetManager.getInstance(ctx);
        for (int id : mgr.getAppWidgetIds(new ComponentName(ctx, GastosWidget.class))) render(ctx, mgr, id, true);
        for (int id : mgr.getAppWidgetIds(new ComponentName(ctx, GastosWidgetSmall.class))) render(ctx, mgr, id, false);
    }

    private static JSONObject data(Context ctx) {
        SharedPreferences p = ctx.getSharedPreferences(PREFS, Context.MODE_PRIVATE);
        try { return new JSONObject(p.getString("data", "{}")); } catch (Exception e) { return new JSONObject(); }
    }

    private static String money(double cop, JSONObject d) {
        Locale co = new Locale("es", "CO");
        if ("USD".equals(d.optString("view"))) {
            double rate = d.optDouble("rate", 4000);
            return "US$ " + String.format(co, "%,.2f", cop / (rate > 0 ? rate : 4000));
        }
        return "$ " + String.format(co, "%,.0f", cop);
    }

    private static PendingIntent open(Context ctx, int req, String query) {
        Intent i = new Intent(Intent.ACTION_VIEW, Uri.parse("gastos://open?" + query), ctx, MainActivity.class);
        i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
        return PendingIntent.getActivity(ctx, req, i, PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);
    }

    static void render(Context ctx, AppWidgetManager mgr, int id, boolean large) {
        JSONObject d = data(ctx);
        JSONObject days = d.optJSONObject("days");
        LocalDate today = LocalDate.now();
        String month = String.format(Locale.US, "%04d-%02d", today.getYear(), today.getMonthValue());
        boolean fresh = month.equals(d.optString("month"));
        double monthTotal = fresh ? d.optDouble("monthTotal", 0) : 0;
        double todayTotal = days != null ? days.optDouble(today.toString(), 0) : 0;
        String theme = d.optString("theme", "marfil");
        boolean dark = theme.endsWith("-oscuro");
        int bg = dark ? R.drawable.wg_bg_oscuro : theme.startsWith("blanco") ? R.drawable.wg_bg_blanco : theme.startsWith("gris") ? R.drawable.wg_bg_gris : R.drawable.wg_bg_marfil;
        int fg = dark ? 0xFFFFFFFF : INK;

        RemoteViews v = new RemoteViews(ctx.getPackageName(), large ? R.layout.widget_large : R.layout.widget_small);
        v.setInt(R.id.wg_root, "setBackgroundResource", bg);
        v.setTextViewText(R.id.wg_today, money(todayTotal, d));
        v.setOnClickPendingIntent(R.id.wg_open, open(ctx, 10, "view=balance"));
        v.setOnClickPendingIntent(R.id.wg_add, open(ctx, 11, "add=cash"));

        if (large) {
            v.setTextViewText(R.id.wg_month, ("GASTADO EN " + MES[today.getMonthValue() - 1]).toUpperCase(new Locale("es")));
            v.setTextViewText(R.id.wg_total, money(monthTotal, d));
            v.setTextColor(R.id.wg_month, fg);
            v.setTextColor(R.id.wg_total, fg);
            v.setOnClickPendingIntent(R.id.wg_c1, open(ctx, 12, "add=cash&cat=comida"));
            v.setOnClickPendingIntent(R.id.wg_c2, open(ctx, 13, "add=cash&cat=transporte"));
            v.setOnClickPendingIntent(R.id.wg_c3, open(ctx, 14, "add=cash&cat=mercado"));
            v.setImageViewBitmap(R.id.wg_chart, chart(ctx, mgr.getAppWidgetOptions(id), days, today, fg));
        } else {
            v.setTextColor(R.id.wg_label, fg);
            v.setTextColor(R.id.wg_today, fg);
        }
        mgr.updateAppWidget(id, v);
    }

    /** Barras de los últimos 7 días; hoy en amarillo. */
    private static Bitmap chart(Context ctx, Bundle opts, JSONObject days, LocalDate today, int fg) {
        float dp = ctx.getResources().getDisplayMetrics().density;
        int wDp = opts != null ? opts.getInt(AppWidgetManager.OPTION_APPWIDGET_MIN_WIDTH, 250) : 250;
        int hDp = opts != null ? opts.getInt(AppWidgetManager.OPTION_APPWIDGET_MAX_HEIGHT, 160) : 160;
        int w = Math.max(160, Math.min(wDp, 600) - 24), h = Math.max(36, Math.min(hDp, 400) - 128);
        Bitmap bmp = Bitmap.createBitmap((int) (w * dp), (int) (h * dp), Bitmap.Config.ARGB_8888);
        Canvas c = new Canvas(bmp);

        double[] vals = new double[7];
        double max = 1;
        for (int i = 0; i < 7; i++) {
            LocalDate day = today.minusDays(6 - i);
            vals[i] = days != null ? days.optDouble(day.toString(), 0) : 0;
            max = Math.max(max, vals[i]);
        }
        Paint fill = new Paint(Paint.ANTI_ALIAS_FLAG);
        Paint stroke = new Paint(Paint.ANTI_ALIAS_FLAG);
        stroke.setStyle(Paint.Style.STROKE);
        stroke.setStrokeWidth(2.2f * dp);
        stroke.setColor(INK);
        Paint txt = new Paint(Paint.ANTI_ALIAS_FLAG);
        txt.setColor(fg);
        txt.setTextSize(10 * dp);
        txt.setTypeface(Typeface.DEFAULT_BOLD);
        txt.setTextAlign(Paint.Align.CENTER);

        float labelH = 13 * dp, gap = 6 * dp, pad = 2 * dp;
        float bw = (bmp.getWidth() - gap * 6 - pad * 2) / 7f;
        float top = 3 * dp, bottom = bmp.getHeight() - labelH - 2 * dp;
        for (int i = 0; i < 7; i++) {
            float x = pad + i * (bw + gap);
            boolean isToday = i == 6;
            if (vals[i] <= 0) {
                fill.setColor(EMPTY);
                c.drawRoundRect(new RectF(x, bottom - 3 * dp, x + bw, bottom), 2 * dp, 2 * dp, fill);
            } else {
                float bh = (float) Math.max(6 * dp, (bottom - top) * vals[i] / max);
                RectF r = new RectF(x + dp, bottom - bh, x + bw - dp, bottom);
                fill.setColor(isToday ? MELLOW : (fg == INK ? BERRY : 0xFFFFFFFF));
                c.drawRoundRect(r, 5 * dp, 5 * dp, fill);
                c.drawRoundRect(r, 5 * dp, 5 * dp, stroke);
            }
            int dow = today.minusDays(6 - i).getDayOfWeek().getValue() - 1;
            c.drawText(String.valueOf(DIAS.charAt(dow)), x + bw / 2, bmp.getHeight() - 2 * dp, txt);
        }
        return bmp;
    }
}
