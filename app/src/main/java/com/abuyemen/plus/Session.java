package com.abuyemen.plus;

import android.content.Context;
import android.content.SharedPreferences;

/** تخزين جلسة المستخدم محلياً (خاصة بالتطبيق). */
public final class Session {
    private Session() {}

    private static SharedPreferences prefs(Context c) {
        return c.getApplicationContext().getSharedPreferences("session", Context.MODE_PRIVATE);
    }

    public static void save(Context c, String token, long id, String name, String email) {
        prefs(c).edit().putString("token", token).putLong("id", id)
                .putString("name", name).putString("email", email).apply();
    }

    public static String token(Context c) { return prefs(c).getString("token", ""); }
    public static long userId(Context c) { return prefs(c).getLong("id", 0); }
    public static String name(Context c) { return prefs(c).getString("name", ""); }
    public static String email(Context c) { return prefs(c).getString("email", ""); }

    public static boolean loggedIn(Context c) {
        return !token(c).isEmpty() && userId(c) > 0;
    }

    public static void clear(Context c) { prefs(c).edit().clear().apply(); }
}
