package com.abuyemen.plus;

import org.json.JSONObject;

public final class Models {
    private Models() {}

    private static String str(JSONObject o, String k) {
        return o.isNull(k) ? "" : o.optString(k, "");
    }

    public static final class Conv {
        public long id;
        public String name;
        public String email;
        public String last;
        public long lastSender;
        public long ts;

        public static Conv from(JSONObject o) {
            Conv c = new Conv();
            c.id = o.optLong("id");
            c.name = str(o, "otherName");
            c.email = str(o, "otherEmail");
            c.last = str(o, "lastBody");
            c.lastSender = o.optLong("lastSender");
            c.ts = o.optLong("ts");
            return c;
        }
    }

    public static final class Msg {
        public long id;
        public long senderId;
        public String body;
        public long ts;

        public static Msg from(JSONObject o) {
            Msg m = new Msg();
            m.id = o.optLong("id");
            m.senderId = o.optLong("senderId");
            m.body = str(o, "body");
            m.ts = o.optLong("ts");
            return m;
        }
    }
}
