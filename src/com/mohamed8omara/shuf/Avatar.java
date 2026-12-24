package com.mohamed8omara.shuf;

/** بديل اللوجو: أول حرف من اسم القناة على لون ثابت مشتق من الاسم نفسه. */
public final class Avatar {

    private static final int[] PALETTE = {
            0xFF2E8B84, 0xFF3C6E9E, 0xFFB9793A, 0xFF6C5B9E, 0xFF4E7C5B, 0xFF9E5B6C
    };

    private Avatar() { }

    public static String letter(String name) {
        if (name == null) return "?";
        String t = name.trim();
        if (t.isEmpty()) return "?";
        int i = 0;
        while (i < t.length() && (t.charAt(i) == '|' || Character.isWhitespace(t.charAt(i)))) i++;
        return i < t.length() ? t.substring(i, i + 1) : "?";
    }

    public static int color(String name) {
        if (name == null) return PALETTE[0];
        int h = 0;
        for (int i = 0; i < name.length(); i++) h = (h * 31 + name.charAt(i)) & 0x7fffffff;
        return PALETTE[h % PALETTE.length];
    }

    public static boolean missing(String logo) {
        return logo == null || logo.trim().isEmpty();
    }
}
