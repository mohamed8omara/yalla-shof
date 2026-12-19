package com.mohamed8omara.shuf;

import java.util.ArrayList;
import java.util.List;

/**
 * The in-app update check, on a plain JVM: the versionCode comes from the APK asset name, only a
 * newer release is offered, and the release notes travel with it so the dialog can show them.
 */
public class UpdateTest {
    private static int passed = 0;
    private static final List<String> failed = new ArrayList<>();

    public static void main(String[] args) {
        Update.Rel r = Update.parse(REL);
        expect(r != null, "a release with an APK is readable");
        expect(r != null && r.code == 30, "the versionCode comes from the asset name");
        expect(r != null && "v0.3.0".equals(r.tag), "the tag is kept");
        expect(r != null && r.name.contains("0.3.0"), "the release name is kept");
        expect(r != null && r.notes.contains("تحديث داخلي"), "the release notes are kept for the dialog");
        expect(r != null && r.url.endsWith("shuf-0.3.0-30-arm64.apk"), "the download URL is the APK asset");
        expect(r != null && "shuf-0.3.0-30-arm64.apk".equals(r.asset), "the asset name is kept for Downloads");

        String several = REL.replace("\"assets\":[",
                "\"assets\":[{\"name\":\"shuf-0.3.1-31-arm64.apk\",\"browser_download_url\":\"https://x/31.apk\"},");
        Update.Rel high = Update.parse(several);
        expect(high != null && high.code == 31, "the highest APK wins when several are attached");
        expect(high != null && "https://x/31.apk".equals(high.url), "and its URL is the one used");

        expect(Update.parse("{\"tag_name\":\"v0.4.0\",\"assets\":[{\"name\":\"notes.md\",\"browser_download_url\":\"https://x/n.md\"}]}") == null,
                "a release without an APK is ignored");
        expect(Update.parse("{\"tag_name\":\"v0.4.0\"}") == null, "a release with no assets is ignored");
        expect(Update.parse("not json") == null, "junk is ignored");
        expect(Update.parse("{}") == null, "an empty object is ignored");
        expect(Update.parse(null) == null, "null is ignored");

        Update.Rel plain = Update.parse(REL.replace("-30-arm64.apk", "-30.apk"));
        expect(plain != null && plain.code == 30, "an asset without an abi suffix also carries the code");
        Update.Rel v7a = Update.parse(REL.replace("-30-arm64.apk", "-30-v7a.apk"));
        expect(v7a != null && v7a.code == 30, "a v7a asset carries the code");
        Update.Rel versionOnly = Update.parse(REL.replace("-30-arm64.apk", "-arm64.apk"));
        expect(versionOnly == null, "a name with no versionCode is not trusted as an update");

        Update.Rel noName = Update.parse(REL.replace("\"name\":\"يلا نشوف 0.3.0\",", ""));
        expect(noName != null && "v0.3.0".equals(noName.name), "a release with no name falls back to the tag");
        Update.Rel noNotes = Update.parse(REL.replace("\"body\":\"تحديث داخلي تلقائي من جيتهوب\",", ""));
        expect(noNotes != null && noNotes.notes.isEmpty(), "a release with no notes still parses");

        System.out.println("passed: " + passed + "   failed: " + failed.size());
        for (String f : failed) System.out.println("  FAILED: " + f);
        if (!failed.isEmpty()) System.exit(1);
        System.out.println("ALL GREEN");
    }

    private static final String REL = "{\"tag_name\":\"v0.3.0\",\"name\":\"يلا نشوف 0.3.0\","
            + "\"body\":\"تحديث داخلي تلقائي من جيتهوب\","
            + "\"assets\":["
            + "{\"name\":\"shuf-0.3.0-30-arm64.apk\",\"browser_download_url\":\"https://github.com/mohamed8omara/yalla-shof/releases/download/v0.3.0/shuf-0.3.0-30-arm64.apk\"},"
            + "{\"name\":\"yalla-shof-0.3.0-source.zip\",\"browser_download_url\":\"https://github.com/mohamed8omara/yalla-shof/releases/download/v0.3.0/yalla-shof-0.3.0-source.zip\"}]}";

    private static void expect(boolean ok, String what) {
        if (ok) passed++; else failed.add(what);
    }
}
