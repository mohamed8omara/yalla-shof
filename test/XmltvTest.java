import com.mohamed8omara.shuf.Channel;
import com.mohamed8omara.shuf.M3UParser;
import com.mohamed8omara.shuf.Xmltv;

import java.util.ArrayList;
import java.util.Calendar;
import java.util.List;
import java.util.TimeZone;

/** Checks the guide maths and the M3U guide header on a plain JVM. */
public class XmltvTest {
    private static int passed = 0;
    private static final List<String> failed = new ArrayList<>();

    public static void main(String[] args) {
        long withOffset = Xmltv.time("20261219120000 +0200");
        expect(withOffset == epoch(2026, 12, 19, 10, 0), "time with +0200 offset");
        expect(Xmltv.time("20261219120000") == epoch(2026, 12, 19, 12, 0), "time without offset is UTC");
        expect(Xmltv.time(null) == 0, "null time is 0");
        expect(Xmltv.time("not a time") == 0, "junk time is 0");

        List<Xmltv.Prog> guide = new ArrayList<>();
        guide.add(prog(1000, 2000, "A"));
        guide.add(prog(2000, 3000, "B"));
        guide.add(prog(3000, 4000, "C"));

        String[] nn = Xmltv.nowNext(guide, 1500);
        expect(nn != null && "A".equals(nn[0]) && "B".equals(nn[1]), "now and next in the middle");
        nn = Xmltv.nowNext(guide, 2000);
        expect(nn != null && "B".equals(nn[0]) && "C".equals(nn[1]), "a programme that starts exactly now is current");
        nn = Xmltv.nowNext(guide, 500);
        expect(nn != null && nn[0] == null && "A".equals(nn[1]), "before the first programme: next only");
        expect(Xmltv.nowNext(guide, 9999) == null, "after the last programme: nothing");
        expect(Xmltv.nowNext(new ArrayList<Xmltv.Prog>(), 1) == null, "empty guide: nothing");
        expect(Xmltv.nowNext(null, 1) == null, "missing guide: nothing");

        String m3u = "#EXTM3U url-tvg=\"http://example.com/guide.xml.gz\"\n"
                + "#EXTINF:-1 tvg-id=\"ch1\" tvg-logo=\"http://x/1.png\" group-title=\"News\",Channel One\n"
                + "http://host/1.ts\n";
        expect("http://example.com/guide.xml.gz".equals(M3UParser.tvgUrl(m3u)), "url-tvg quoted");
        String bare = "#EXTM3U x-tvg-url=http://example.com/g.xml\n#EXTINF:-1,Two\nhttp://host/2.ts\n";
        expect("http://example.com/g.xml".equals(M3UParser.tvgUrl(bare)), "x-tvg-url without quotes");
        expect(M3UParser.tvgUrl("#EXTM3U\n#EXTINF:-1,Three\nhttp://host/3.ts\n") == null,
                "a playlist without a guide address gives null");
        expect(M3UParser.tvgUrl(null) == null, "null playlist gives null");

        List<Channel> channels = M3UParser.parse(m3u);
        expect(channels.size() == 1, "one channel parsed");
        expect("ch1".equals(channels.get(0).tvgId), "tvg-id kept on the channel");
        expect(M3UParser.parse(bare).get(0).tvgId == null, "a channel without tvg-id has none");

        System.out.println();
        System.out.println("passed: " + passed + "   failed: " + failed.size());
        for (String f : failed) System.out.println("  FAIL " + f);
        if (!failed.isEmpty()) System.exit(1);
        System.out.println("ALL GREEN");
    }

    private static Xmltv.Prog prog(long start, long stop, String title) {
        Xmltv.Prog p = new Xmltv.Prog();
        p.start = start;
        p.stop = stop;
        p.title = title;
        return p;
    }

    private static long epoch(int year, int month, int day, int hour, int minute) {
        Calendar c = Calendar.getInstance(TimeZone.getTimeZone("UTC"));
        c.clear();
        c.set(year, month - 1, day, hour, minute, 0);
        return c.getTimeInMillis();
    }

    private static void expect(boolean ok, String what) {
        if (ok) passed++; else failed.add(what);
    }
}
