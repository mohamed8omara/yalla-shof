package com.mohamed8omara.shuf;

import java.util.LinkedHashMap;
import java.util.Map;

public class Channel {
    public String id;
    public String name;
    public String logo;
    public String group;
    public String groupId;
    public String url;
    public int num;
    public boolean vod;
    public boolean series;
    public boolean episode;
    public long addedAt;
    public String episodeDuration;
    /** File name to use when this item is downloaded (series and episode number, no junk). */
    public String downloadName;

    public String toJson() {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("id", id);
        m.put("name", name);
        m.put("logo", logo);
        m.put("group", group);
        m.put("groupId", groupId);
        m.put("url", url);
        m.put("num", num);
        m.put("vod", vod);
        m.put("series", series);
        m.put("episode", episode);
        m.put("added_at", addedAt);
        m.put("episode_duration", episodeDuration);
        StringBuilder b = new StringBuilder("{");
        boolean first = true;
        for (Map.Entry<String, Object> e : m.entrySet()) {
            if (!first) b.append(',');
            first = false;
            b.append(Json.quote(e.getKey())).append(':');
            Object v = e.getValue();
            if (v == null) b.append("null");
            else if (v instanceof Boolean || v instanceof Integer) b.append(v);
            else b.append(Json.quote(String.valueOf(v)));
        }
        return b.append('}').toString();
    }

    public static Channel fromJson(Map<String, Object> m) {
        Channel c = new Channel();
        c.id = Json.str(m, "id");
        c.name = Json.str(m, "name");
        c.logo = Json.str(m, "logo");
        c.group = Json.str(m, "group");
        c.groupId = Json.str(m, "groupId");
        c.url = Json.str(m, "url");
        c.num = (int) Json.num(m, "num", 0);
        c.vod = Boolean.TRUE.equals(m.get("vod"));
        c.series = Boolean.TRUE.equals(m.get("series"));
        c.episode = Boolean.TRUE.equals(m.get("episode"));
        c.addedAt = Json.num(m, "added_at", 0);
        c.episodeDuration = Json.str(m, "episode_duration");
        return c;
    }

    public String key() { return id != null ? id : String.valueOf(url); }
}
