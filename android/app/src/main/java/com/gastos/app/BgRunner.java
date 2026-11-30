package com.gastos.app;

import android.annotation.SuppressLint;
import android.content.BroadcastReceiver;
import android.content.Context;
import android.os.Handler;
import android.os.Looper;
import android.webkit.JavascriptInterface;
import android.webkit.WebResourceRequest;
import android.webkit.WebResourceResponse;
import android.webkit.WebView;
import android.webkit.WebViewClient;

import androidx.webkit.WebViewAssetLoader;

/**
 * Abre la app de forma invisible (sin pantalla) para procesar un SMS o el resumen diario
 * con la misma lógica y los mismos datos de la app. Nada sale del teléfono.
 */
final class BgRunner {
    private static final String BASE = "https://appassets.androidplatform.net/assets/index.html";
    private BgRunner() {}

    @SuppressLint("SetJavaScriptEnabled")
    static void run(Context appCtx, String query, BroadcastReceiver.PendingResult pr) {
        final Context ctx = appCtx.getApplicationContext();
        final Handler h = new Handler(Looper.getMainLooper());
        h.post(() -> {
            final WebView[] holder = new WebView[1];
            final boolean[] finished = {false};
            final Runnable finish = () -> {
                if (finished[0]) return;
                finished[0] = true;
                try { if (holder[0] != null) holder[0].destroy(); } catch (Exception ignored) {}
                if (pr != null) pr.finish();
            };
            try {
                WebViewAssetLoader loader = new WebViewAssetLoader.Builder()
                        .addPathHandler("/assets/", new WebViewAssetLoader.AssetsPathHandler(ctx)).build();
                WebView w = new WebView(ctx);
                holder[0] = w;
                w.getSettings().setJavaScriptEnabled(true);
                w.getSettings().setDomStorageEnabled(true);
                w.setWebViewClient(new WebViewClient() {
                    @Override
                    public WebResourceResponse shouldInterceptRequest(WebView v, WebResourceRequest r) {
                        return loader.shouldInterceptRequest(r.getUrl());
                    }
                });
                w.addJavascriptInterface(new Object() {
                    @JavascriptInterface public boolean hasSmsPermission() { return SmsTools.has(ctx); }
                    @JavascriptInterface public String readSms(String since) { return SmsTools.read(ctx, since); }
                    @JavascriptInterface public void updateWidget(String json) { WidgetData.save(ctx, json); }
                    @JavascriptInterface public void notify(String json) { Notifier.show(ctx, json); }
                    @JavascriptInterface public String saveFile(String a, String b, String c) { return ""; }
                    @JavascriptInterface public void done() { h.post(finish); }
                }, "Android");
                w.loadUrl(BASE + query);
                h.postDelayed(finish, 9000);   // límite de seguridad
            } catch (Exception e) {
                finish.run();
            }
        });
    }
}
