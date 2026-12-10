package com.mohamed8omara.shuf;

import java.util.LinkedHashMap;
import java.util.Map;

public class Source {
    public static final String TYPE_XTREAM = "xtream";
    public static final String TYPE_M3U = "m3u";

    public String id;
    public String name;
    public String type = TYPE_XTREAM;
    public String server;
    public String username;
    public String password;
    public String url;
    public boolean broken;

    public boolean isXtream() { return TYPE_XTREAM.equals(type); }

    public String hostLabel() {
        String raw = isXtream() ? server : url;
        if (raw == null) return "";
        String s = raw.trim();
        int p = s.indexOf("://");
        if (p > 0) s = s.substring(p + 3);
        int slash = s.indexOf('/');
        if (slash > 0) s = s.substring(0, slash);
        return s;
    }

    public String toJson() {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("id", id);
        m.put("name", name);
        m.put("type", type);
        m.put("server", server);
        m.put("user", username);
        m.put("pass", password);
        m.put("url", url);
        StringBuilder b = new StringBuilder("{");
        boolean first = true;
        for (Map.Entry<String, Object> e : m.entrySet()) {
            if (!first) b.append(',');
            first = false;
            b.append(Json.quote(e.getKey())).append(':');
            b.append(e.getValue() == null ? "null" : Json.quote(String.valueOf(e.getValue())));
        }
        return b.append('}').toString();
    }

    public static Source fromJson(Map<String, Object> m) {
        Source s = new Source();
        s.id = Json.str(m, "id");
        s.name = Json.str(m, "name");
        s.type = Json.str(m, "type", TYPE_XTREAM);
        s.server = Json.str(m, "server");
        s.username = Json.str(m, "user");
        s.password = Json.str(m, "pass");
        s.url = Json.str(m, "url");
        return s;
    }
}
