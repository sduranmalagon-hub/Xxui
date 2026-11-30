package com.gastos.app;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.net.Uri;
import android.provider.Telephony;
import android.telephony.SmsMessage;

import org.json.JSONArray;
import org.json.JSONObject;

import java.util.LinkedHashMap;
import java.util.Map;

/** Llega un SMS: si la app está abierta se lo pasa; si no, lo procesa en segundo plano. */
public class SmsReceiver extends BroadcastReceiver {
    @Override
    public void onReceive(Context ctx, Intent intent) {
        if (!Telephony.Sms.Intents.SMS_RECEIVED_ACTION.equals(intent.getAction()) || !SmsTools.has(ctx)) return;
        SmsMessage[] parts = Telephony.Sms.Intents.getMessagesFromIntent(intent);
        if (parts == null || parts.length == 0) return;
        // Un SMS largo llega en varias partes: se unen por remitente
        Map<String, StringBuilder> bodies = new LinkedHashMap<>();
        Map<String, Long> dates = new LinkedHashMap<>();
        for (SmsMessage m : parts) {
            if (m == null) continue;
            String from = m.getDisplayOriginatingAddress() == null ? "" : m.getDisplayOriginatingAddress();
            bodies.computeIfAbsent(from, k -> new StringBuilder()).append(m.getMessageBody() == null ? "" : m.getMessageBody());
            dates.putIfAbsent(from, m.getTimestampMillis());
        }
        JSONArray list = new JSONArray();
        try {
            for (Map.Entry<String, StringBuilder> e : bodies.entrySet()) {
                JSONObject o = new JSONObject();
                o.put("from", e.getKey());
                o.put("body", e.getValue().toString());
                o.put("date", dates.get(e.getKey()));
                list.put(o);
            }
        } catch (Exception ignored) { return; }

        MainActivity open = MainActivity.visible();
        if (open != null) {
            open.deliverSms(list.toString());
        } else {
            BgRunner.run(ctx, "?bg=sms&msgs=" + Uri.encode(list.toString()), goAsync());
        }
    }
}
