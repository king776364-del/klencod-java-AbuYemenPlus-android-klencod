package com.abuyemen.plus;

/** إعدادات التطبيق: عدّل القيمتين التاليتين قبل البناء. */
public final class Config {
    private Config() {}

    /** رابط السيرفر بصيغة HTTPS وبدون شرطة في النهاية، مثال: https://api.example.com */
    public static final String BASE_URL = "https://YOUR-SERVER-DOMAIN";

    /** معرّف عميل Web من Google Cloud Console (نوع Web application). */
    public static final String GOOGLE_WEB_CLIENT_ID = "YOUR_WEB_CLIENT_ID.apps.googleusercontent.com";

    public static final long CHAT_POLL_MS = 2500;
    public static final long LIST_POLL_MS = 6000;

    public static boolean isConfigured() {
        return !BASE_URL.contains("YOUR-SERVER-DOMAIN")
                && !GOOGLE_WEB_CLIENT_ID.startsWith("YOUR_WEB_CLIENT_ID");
    }
}
