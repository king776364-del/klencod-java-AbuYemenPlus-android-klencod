package com.abuyemen.plus;

import android.content.Context;
import android.os.Handler;
import android.os.Looper;

import org.json.JSONException;
import org.json.JSONObject;

import java.io.ByteArrayOutputStream;
import java.io.InputStream;
import java.io.OutputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.nio.charset.StandardCharsets;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/** عميل HTTP بسيط يتصل بالسيرفر ويعيد النتيجة على الخيط الرئيسي. */
public final class Api {
    private Api() {}

    public interface Callback {
        /** error == null عند النجاح. status = رمز HTTP (0 إذا تعذر الاتصال). */
        void onResult(JSONObject json, String error, int status);
    }

    private static final ExecutorService IO = Executors.newFixedThreadPool(3);
    private static final Handler MAIN = new Handler(Looper.getMainLooper());

    public static void call(Context ctx, final String method, final String path,
                            final JSONObject body, final Callback cb) {
        final String token = Session.token(ctx);
        final String networkError = ctx.getString(R.string.network_error);
        IO.execute(new Runnable() {
            @Override public void run() {
                HttpURLConnection c = null;
                JSONObject out = null;
                String err = null;
                int status = 0;
                try {
                    URL url = new URL(Config.BASE_URL + path);
                    c = (HttpURLConnection) url.openConnection();
                    c.setConnectTimeout(15000);
                    c.setReadTimeout(20000);
                    c.setRequestMethod(method);
                    c.setRequestProperty("Accept", "application/json");
                    if (token != null && !token.isEmpty()) {
                        c.setRequestProperty("Authorization", "Bearer " + token);
                    }
                    if (body != null) {
                        byte[] bytes = body.toString().getBytes(StandardCharsets.UTF_8);
                        c.setDoOutput(true);
                        c.setRequestProperty("Content-Type", "application/json; charset=utf-8");
                        c.setFixedLengthStreamingMode(bytes.length);
                        OutputStream os = c.getOutputStream();
                        try { os.write(bytes); } finally { os.close(); }
                    }
                    status = c.getResponseCode();
                    InputStream is = status >= 400 ? c.getErrorStream() : c.getInputStream();
                    String text = is == null ? "" : readAll(is);
                    if (!text.isEmpty()) {
                        try { out = new JSONObject(text); } catch (JSONException ignored) { out = null; }
                    }
                    if (status >= 400) {
                        String msg = out != null && !out.isNull("error") ? out.optString("error") : "";
                        err = msg.isEmpty() ? "HTTP " + status : msg;
                    } else if (out == null) {
                        out = new JSONObject();
                    }
                } catch (Exception e) {
                    err = networkError;
                    status = 0;
                } finally {
                    if (c != null) c.disconnect();
                }
                final JSONObject fOut = out;
                final String fErr = err;
                final int fStatus = status;
                MAIN.post(new Runnable() {
                    @Override public void run() { cb.onResult(fOut, fErr, fStatus); }
                });
            }
        });
    }

    private static String readAll(InputStream is) throws Exception {
        ByteArrayOutputStream bos = new ByteArrayOutputStream();
        byte[] buf = new byte[4096];
        int n;
        try {
            while ((n = is.read(buf)) > 0) bos.write(buf, 0, n);
        } finally {
            is.close();
        }
        return new String(bos.toByteArray(), StandardCharsets.UTF_8);
    }
}
