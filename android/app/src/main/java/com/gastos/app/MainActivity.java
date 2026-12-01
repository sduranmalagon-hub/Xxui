package com.gastos.app;

import android.Manifest;
import android.app.Activity;
import android.content.BroadcastReceiver;
import android.content.ContentResolver;
import android.content.ContentValues;
import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.content.pm.PackageManager;
import android.database.Cursor;
import android.graphics.Insets;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.os.Environment;
import android.os.Handler;
import android.os.Looper;
import android.provider.MediaStore;
import android.provider.Telephony;
import android.view.View;
import android.view.WindowInsets;
import android.webkit.JavascriptInterface;
import android.webkit.ValueCallback;
import android.webkit.WebChromeClient;
import android.webkit.WebResourceRequest;
import android.webkit.WebResourceResponse;
import android.webkit.WebSettings;
import android.webkit.WebView;
import android.webkit.WebViewClient;

import androidx.webkit.WebViewAssetLoader;

import org.json.JSONArray;
import org.json.JSONObject;

import java.io.ByteArrayOutputStream;
import java.io.InputStream;
import java.io.OutputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.nio.charset.StandardCharsets;

public class MainActivity extends Activity {

    private static final String BASE = "https://appassets.androidplatform.net/assets/index.html";
    private static final int REQ_SMS = 1;
    private static final int REQ_FILE = 2;

    private WebView web;
    private android.widget.FrameLayout root;
    private ValueCallback<Uri[]> fileCallback;
    private final Handler handler = new Handler(Looper.getMainLooper());
    private static java.lang.ref.WeakReference<MainActivity> active = new java.lang.ref.WeakReference<>(null);

    /** La app abierta en pantalla, o null. */
    static MainActivity visible() { return active.get(); }

    /** SMS recién llegado mientras la app está abierta. */
    void deliverSms(String jsonList) {
        js("window.handleBankSms&&handleBankSms(" + jsonList + ")");
        handler.postDelayed(() -> js("window.syncSms&&syncSms()"), 3000);
    }

    @Override
    protected void onCreate(Bundle saved) {
        super.onCreate(saved);

        final WebViewAssetLoader loader = new WebViewAssetLoader.Builder()
                .addPathHandler("/assets/", new WebViewAssetLoader.AssetsPathHandler(this))
                .build();

        web = new WebView(this);
        web.setBackgroundColor(0xFFFFF9F0);
        getWindow().getDecorView().setBackgroundColor(0xFFFFF9F0);
        setBars(0xFFFFF9F0, true);
        WebSettings s = web.getSettings();
        s.setJavaScriptEnabled(true);
        s.setDomStorageEnabled(true);
        s.setDatabaseEnabled(true);
        s.setAllowFileAccess(false);
        s.setMediaPlaybackRequiresUserGesture(true);

        web.setWebViewClient(new WebViewClient() {
            @Override
            public WebResourceResponse shouldInterceptRequest(WebView v, WebResourceRequest r) {
                return loader.shouldInterceptRequest(r.getUrl());
            }
            @Override
            public boolean shouldOverrideUrlLoading(WebView v, WebResourceRequest r) {
                Uri u = r.getUrl();
                if ("appassets.androidplatform.net".equals(u.getHost())) return false;
                try { startActivity(new Intent(Intent.ACTION_VIEW, u)); } catch (Exception ignored) {}
                return true;
            }
        });
        web.setWebChromeClient(new WebChromeClient() {
            @Override
            public boolean onShowFileChooser(WebView v, ValueCallback<Uri[]> cb, FileChooserParams p) {
                if (fileCallback != null) fileCallback.onReceiveValue(null);
                fileCallback = cb;
                try {
                    Intent i = new Intent(Intent.ACTION_GET_CONTENT);
                    i.addCategory(Intent.CATEGORY_OPENABLE);
                    i.setType("*/*");
                    startActivityForResult(i, REQ_FILE);
                } catch (Exception e) {
                    fileCallback = null;
                    return false;
                }
                return true;
            }
        });
        web.addJavascriptInterface(new Bridge(), "Android");

        // Respeta barra de estado, barra de navegación y teclado (Android 15 dibuja de borde a borde)
        // Contenedor que deja libre la barra de estado, la cámara (recorte de pantalla),
        // la barra de navegación y el teclado. Android 15 dibuja de borde a borde.
        root = new android.widget.FrameLayout(this);
        root.setBackgroundColor(0xFFFFF9F0);
        root.addView(web, new android.widget.FrameLayout.LayoutParams(
                android.view.ViewGroup.LayoutParams.MATCH_PARENT, android.view.ViewGroup.LayoutParams.MATCH_PARENT));
        root.setOnApplyWindowInsetsListener((v, insets) -> {
            Insets bars = insets.getInsets(WindowInsets.Type.systemBars()
                    | WindowInsets.Type.displayCutout() | WindowInsets.Type.ime());
            v.setPadding(bars.left, bars.top, bars.right, bars.bottom);
            return WindowInsets.CONSUMED;
        });

        setContentView(root);
        root.requestApplyInsets();
        web.loadUrl(BASE + queryFrom(getIntent()));
        Notifier.channel(this);
        DailyReceiver.schedule(this);
    }

    /** Convierte accesos directos (gastos://open?add=cash) o textos compartidos en parámetros de la app web. */
    private String queryFrom(Intent intent) {
        if (intent == null) return "";
        if (Intent.ACTION_SEND.equals(intent.getAction())) {
            String t = intent.getStringExtra(Intent.EXTRA_TEXT);
            if (t != null) return "?sms=" + Uri.encode(t);
        }
        Uri d = intent.getData();
        if (d != null && "gastos".equals(d.getScheme()) && d.getEncodedQuery() != null) {
            return "?" + d.getEncodedQuery();
        }
        return "";
    }

    @Override
    protected void onNewIntent(Intent intent) {
        super.onNewIntent(intent);
        String q = queryFrom(intent);
        if (!q.isEmpty()) web.loadUrl(BASE + q);
    }

    @Override
    protected void onResume() {
        super.onResume();
        active = new java.lang.ref.WeakReference<>(this);
        js("window.syncSms&&syncSms()");
        // Pide una vez el permiso de notificaciones si ya se leen los SMS
        if (Build.VERSION.SDK_INT >= 33 && hasSms() && !Notifier.allowed(this)
                && !getSharedPreferences("widget", MODE_PRIVATE).getBoolean("askedNotif", false)) {
            getSharedPreferences("widget", MODE_PRIVATE).edit().putBoolean("askedNotif", true).apply();
            requestPermissions(new String[]{Manifest.permission.POST_NOTIFICATIONS}, 3);
        }
    }

    @Override
    protected void onPause() {
        super.onPause();
        if (active.get() == this) active = new java.lang.ref.WeakReference<>(null);
    }

    @SuppressWarnings("deprecation")
    @Override
    public void onBackPressed() {
        web.evaluateJavascript("window.onAndroidBack?onAndroidBack():''", r -> {
            if (r == null || !r.contains("handled")) MainActivity.super.onBackPressed();
        });
    }

    @Override
    public void onRequestPermissionsResult(int code, String[] perms, int[] res) {
        super.onRequestPermissionsResult(code, perms, res);
        if (code == REQ_SMS) {
            boolean ok = hasSms();
            js("window.onSmsPermission&&onSmsPermission(" + ok + ")");
        }
    }

    @Override
    protected void onActivityResult(int code, int result, Intent data) {
        super.onActivityResult(code, result, data);
        if (code == REQ_FILE && fileCallback != null) {
            Uri u = (result == RESULT_OK && data != null) ? data.getData() : null;
            fileCallback.onReceiveValue(u != null ? new Uri[]{u} : null);
            fileCallback = null;
        }
    }

    /** Colorea el área de barras del sistema igual que el fondo de la app. */
    @SuppressWarnings("deprecation")
    private void setBars(int color, boolean lightIcons) {
        getWindow().getDecorView().setBackgroundColor(color);
        if (root != null) root.setBackgroundColor(color);
        getWindow().setStatusBarColor(color);
        getWindow().setNavigationBarColor(color);
        if (Build.VERSION.SDK_INT >= 30 && getWindow().getInsetsController() != null) {
            int f = android.view.WindowInsetsController.APPEARANCE_LIGHT_STATUS_BARS
                    | android.view.WindowInsetsController.APPEARANCE_LIGHT_NAVIGATION_BARS;
            getWindow().getInsetsController().setSystemBarsAppearance(lightIcons ? f : 0, f);
        }
    }

    private boolean hasSms() {
        return checkSelfPermission(Manifest.permission.READ_SMS) == PackageManager.PERMISSION_GRANTED;
    }

    private void js(String code) {
        if (web != null) web.post(() -> web.evaluateJavascript(code, null));
    }

    /** Funciones que la app web puede llamar como Android.xxx() */
    private class Bridge {
        @JavascriptInterface
        public boolean hasSmsPermission() { return hasSms(); }

        @JavascriptInterface
        public void requestSmsPermission() {
            runOnUiThread(() -> requestPermissions(Build.VERSION.SDK_INT >= 33
                    ? new String[]{Manifest.permission.READ_SMS, Manifest.permission.RECEIVE_SMS, Manifest.permission.POST_NOTIFICATIONS}
                    : new String[]{Manifest.permission.READ_SMS, Manifest.permission.RECEIVE_SMS}, REQ_SMS));
        }

        /** Devuelve los SMS recibidos después de `since` (milisegundos) como JSON. */
        @JavascriptInterface
        public String readSms(String since) {
            JSONArray out = new JSONArray();
            if (!hasSms()) return out.toString();
            long from;
            try { from = Long.parseLong(since); } catch (Exception e) { from = 0; }
            ContentResolver cr = getContentResolver();
            try (Cursor c = cr.query(Telephony.Sms.Inbox.CONTENT_URI,
                    new String[]{Telephony.Sms.ADDRESS, Telephony.Sms.BODY, Telephony.Sms.DATE},
                    Telephony.Sms.DATE + " > ?", new String[]{String.valueOf(from)},
                    Telephony.Sms.DATE + " ASC")) {
                if (c != null) {
                    int n = 0;
                    while (c.moveToNext() && n++ < 2000) {
                        JSONObject o = new JSONObject();
                        o.put("from", c.getString(0) == null ? "" : c.getString(0));
                        o.put("body", c.getString(1) == null ? "" : c.getString(1));
                        o.put("date", c.getLong(2));
                        out.put(o);
                    }
                }
            } catch (Exception ignored) {}
            return out.toString();
        }

        /** Consulta la API de Splitwise (solo ese dominio) y responde a window.__httpCb(id, json). */
        @JavascriptInterface
        public void http(final String id, final String url, final String key) {
            new Thread(() -> {
                JSONObject o = new JSONObject();
                try {
                    if (!url.startsWith("https://secure.splitwise.com/api/")) throw new Exception("host");
                    HttpURLConnection c = (HttpURLConnection) new URL(url).openConnection();
                    c.setRequestProperty("Authorization", "Bearer " + key);
                    c.setConnectTimeout(15000);
                    c.setReadTimeout(25000);
                    int code = c.getResponseCode();
                    InputStream is = code >= 400 ? c.getErrorStream() : c.getInputStream();
                    ByteArrayOutputStream bo = new ByteArrayOutputStream();
                    if (is != null) {
                        byte[] buf = new byte[8192];
                        int n;
                        while ((n = is.read(buf)) > 0) bo.write(buf, 0, n);
                        is.close();
                    }
                    o.put("status", code);
                    o.put("body", bo.toString("UTF-8"));
                } catch (Exception e) {
                    try { o.put("status", 0); o.put("body", ""); } catch (Exception ignored) {}
                }
                js("window.__httpCb&&__httpCb(" + JSONObject.quote(id) + "," + JSONObject.quote(o.toString()) + ")");
            }).start();
        }

        /** Cambia el color de fondo detrás de la barra de estado (tema rosa / blanco / rojo). */
        @JavascriptInterface
        public void setTheme(final String hex, final boolean light) {
            runOnUiThread(() -> {
                try {
                    int c = android.graphics.Color.parseColor(hex);
                    web.setBackgroundColor(c);
                    setBars(c, light);
                } catch (Exception ignored) {}
            });
        }

        /** Recibe el resumen para los widgets de la pantalla de inicio. */
        @JavascriptInterface
        public void updateWidget(String json) {
            WidgetData.save(MainActivity.this, json);
        }

        /** Guarda una imagen (base64 PNG) en Imágenes/Gastos; si share=true, abre el menú de compartir. */
        @JavascriptInterface
        public String saveImage(String name, String b64, boolean share) {
            try {
                byte[] bytes = android.util.Base64.decode(b64, android.util.Base64.DEFAULT);
                ContentValues v = new ContentValues();
                v.put(MediaStore.Images.Media.DISPLAY_NAME, name);
                v.put(MediaStore.Images.Media.MIME_TYPE, "image/png");
                v.put(MediaStore.Images.Media.RELATIVE_PATH, Environment.DIRECTORY_PICTURES + "/Gastos");
                Uri u = getContentResolver().insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, v);
                if (u == null) return "No se pudo guardar";
                try (OutputStream os = getContentResolver().openOutputStream(u)) { os.write(bytes); }
                if (share) {
                    final Uri fu = u;
                    runOnUiThread(() -> {
                        Intent i = new Intent(Intent.ACTION_SEND);
                        i.setType("image/png");
                        i.putExtra(Intent.EXTRA_STREAM, fu);
                        i.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);
                        startActivity(Intent.createChooser(i, "Compartir afiche"));
                    });
                }
                return "Guardado en Imágenes/Gastos";
            } catch (Exception e) {
                return "No se pudo guardar";
            }
        }

        /** Copia de seguridad: crea o reemplaza Descargas/Gastos/gastos-respaldo.json. */
        @JavascriptInterface
        public String saveBackup(String json) {
            try {
                ContentResolver cr = getContentResolver();
                Uri coll = MediaStore.Downloads.EXTERNAL_CONTENT_URI, target = null;
                try (Cursor c = cr.query(coll, new String[]{MediaStore.Downloads._ID},
                        MediaStore.Downloads.DISPLAY_NAME + "=? AND " + MediaStore.Downloads.RELATIVE_PATH + " LIKE ?",
                        new String[]{"gastos-respaldo.json", Environment.DIRECTORY_DOWNLOADS + "/Gastos%"}, null)) {
                    if (c != null && c.moveToFirst()) target = android.content.ContentUris.withAppendedId(coll, c.getLong(0));
                }
                if (target == null) {
                    ContentValues v = new ContentValues();
                    v.put(MediaStore.Downloads.DISPLAY_NAME, "gastos-respaldo.json");
                    v.put(MediaStore.Downloads.MIME_TYPE, "application/json");
                    v.put(MediaStore.Downloads.RELATIVE_PATH, Environment.DIRECTORY_DOWNLOADS + "/Gastos");
                    target = cr.insert(coll, v);
                }
                if (target == null) return "No se pudo crear la copia";
                try (OutputStream os = cr.openOutputStream(target, "wt")) {
                    os.write(json.getBytes(StandardCharsets.UTF_8));
                }
                return "ok";
            } catch (Exception e) {
                return "No se pudo guardar la copia";
            }
        }

        /** Guarda un archivo en Descargas. */
        @JavascriptInterface
        public String saveFile(String name, String content, String mime) {
            try {
                ContentValues v = new ContentValues();
                v.put(MediaStore.Downloads.DISPLAY_NAME, name);
                v.put(MediaStore.Downloads.MIME_TYPE, mime);
                v.put(MediaStore.Downloads.RELATIVE_PATH, Environment.DIRECTORY_DOWNLOADS);
                Uri u = getContentResolver().insert(MediaStore.Downloads.EXTERNAL_CONTENT_URI, v);
                if (u == null) return "No se pudo guardar";
                try (OutputStream os = getContentResolver().openOutputStream(u)) {
                    os.write(content.getBytes(StandardCharsets.UTF_8));
                }
                return "Guardado en Descargas: " + name;
            } catch (Exception e) {
                return "No se pudo guardar";
            }
        }
    }
}
