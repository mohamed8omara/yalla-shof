import java.io.File;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;
import java.util.TreeSet;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import javax.xml.parsers.DocumentBuilder;
import javax.xml.parsers.DocumentBuilderFactory;
import org.w3c.dom.Document;
import org.w3c.dom.Element;
import org.w3c.dom.Node;
import org.w3c.dom.NodeList;

/**
 * Resource-contract tests for Yalla Nshof. Runs on a plain JDK (no Android SDK, no device).
 *
 * <p>These cover the class of bug that shipped in 0.2.7: a layout variant (the television one)
 * was missing views that the activity code assumes exist, so the screen crashed on a TV.
 */
public class ContractTest {

    private static int passed = 0;
    private static final List<String> failed = new ArrayList<>();

    public static void main(String[] args) throws Exception {
        File root = new File(args.length > 0 ? args[0] : ".");
        Map<String, Map<String, TreeSet<String>>> layouts = readLayouts(root);
        checkIdsUsedByCodeExist(root, layouts);
        checkVariantsCarryEveryViewTheCodeUses(root, layouts);
        checkActivityLayoutsExist(root, layouts);
        checkVersionIsConsistent(root);

        System.out.println();
        System.out.println("passed: " + passed + "   failed: " + failed.size());
        for (String f : failed) System.out.println("  FAIL " + f);
        if (!failed.isEmpty()) System.exit(1);
        System.out.println("ALL GREEN");
    }

    /** name -> qualifier ("layout" or "layout-television") -> ids */
    private static Map<String, Map<String, TreeSet<String>>> readLayouts(File root) throws Exception {
        Map<String, Map<String, TreeSet<String>>> out = new TreeMap<>();
        File res = new File(root, "res");
        File[] dirs = res.listFiles();
        if (dirs == null) throw new IOException("no res/ under " + root);
        DocumentBuilder db = DocumentBuilderFactory.newInstance().newDocumentBuilder();
        for (File dir : dirs) {
            String q = dir.getName();
            if (!dir.isDirectory() || !q.startsWith("layout")) continue;
            File[] files = dir.listFiles();
            if (files == null) continue;
            for (File f : files) {
                if (!f.getName().endsWith(".xml")) continue;
                String name = f.getName().substring(0, f.getName().length() - 4);
                Document doc = db.parse(f);
                TreeSet<String> ids = new TreeSet<>();
                collectIds(doc.getDocumentElement(), ids);
                out.computeIfAbsent(name, k -> new TreeMap<>()).put(q, ids);
            }
        }
        return out;
    }

    private static void collectIds(Element e, TreeSet<String> ids) {
        String id = e.getAttribute("android:id");
        if (id != null && id.startsWith("@+id/")) ids.add(id.substring(5));
        NodeList kids = e.getChildNodes();
        for (int i = 0; i < kids.getLength(); i++) {
            Node n = kids.item(i);
            if (n instanceof Element) collectIds((Element) n, ids);
        }
    }

    /**
     * A screen that sets layout X and looks up R.id.Y must find Y in every variant of X.
     * This is the 0.2.7 television crash: the TV variant of activity_channels.xml had no
     * btn_reload / sel_* / catalog_search_row while ChannelsActivity used all of them.
     */
    private static void checkVariantsCarryEveryViewTheCodeUses(File root,
            Map<String, Map<String, TreeSet<String>>> layouts) throws IOException {
        Pattern setLayout = Pattern.compile("setContentView\\(R\\.layout\\.([A-Za-z0-9_]+)\\)");
        Pattern useId = Pattern.compile("(?<![A-Za-z0-9_.])R\\.id\\.([A-Za-z0-9_]+)");
        List<File> java = new ArrayList<>();
        collectJava(new File(root, "src"), java);
        for (File f : java) {
            String text = new String(Files.readAllBytes(f.toPath()), StandardCharsets.UTF_8);
            Matcher set = setLayout.matcher(text);
            if (!set.find()) continue;
            String layout = set.group(1);
            Map<String, TreeSet<String>> variants = layouts.get(layout);
            if (variants == null || variants.size() < 2) continue;
            TreeSet<String> used = new TreeSet<>();
            Matcher u = useId.matcher(text);
            while (u.find()) used.add(u.group(1));
            for (Map.Entry<String, TreeSet<String>> v : variants.entrySet()) {
                TreeSet<String> ids = v.getValue();
                for (String id : used) {
                    if (!ids.contains(id)) {
                        // only ids that belong to this screen matter; row ids live in item_* layouts
                        boolean belongs = false;
                        for (TreeSet<String> baseIds : variants.values()) if (baseIds.contains(id)) belongs = true;
                        if (belongs) {
                            failed.add(f.getName() + " looks up " + id + " but " + v.getKey()
                                    + "/" + layout + ".xml does not define it");
                        }
                    }
                }
                passed++;
            }
        }
    }

    /** Ids an activity looks up must exist in some layout of this project. */
    private static void checkIdsUsedByCodeExist(File root,
            Map<String, Map<String, TreeSet<String>>> layouts) throws IOException {
        TreeSet<String> known = new TreeSet<>();
        for (Map<String, TreeSet<String>> variants : layouts.values()) {
            for (TreeSet<String> ids : variants.values()) known.addAll(ids);
        }
        Pattern p = Pattern.compile("(?<![A-Za-z0-9_.])R\\.id\\.([A-Za-z0-9_]+)");
        List<File> java = new ArrayList<>();
        collectJava(new File(root, "src"), java);
        File[] engines = new File(root, "engine").listFiles();
        if (engines != null) for (File d : engines) collectJava(d, java);
        for (File f : java) {
            String text = new String(Files.readAllBytes(f.toPath()), StandardCharsets.UTF_8);
            Matcher m = p.matcher(text);
            TreeSet<String> used = new TreeSet<>();
            while (m.find()) used.add(m.group(1));
            for (String id : used) {
                if (known.contains(id)) {
                    passed++;
                } else {
                    failed.add(f.getName() + " uses R.id." + id + " which no layout defines");
                }
            }
        }
    }

    private static void collectJava(File dir, List<File> out) {
        File[] files = dir.listFiles();
        if (files == null) return;
        for (File f : files) {
            if (f.isDirectory()) collectJava(f, out);
            else if (f.getName().endsWith(".java")) out.add(f);
        }
    }

    /** A screen that sets a layout must have that layout. */
    private static void checkActivityLayoutsExist(File root,
            Map<String, Map<String, TreeSet<String>>> layouts) throws IOException {
        Pattern p = Pattern.compile("setContentView\\(R\\.layout\\.([A-Za-z0-9_]+)\\)");
        List<File> java = new ArrayList<>();
        collectJava(new File(root, "src"), java);
        for (File f : java) {
            String text = new String(Files.readAllBytes(f.toPath()), StandardCharsets.UTF_8);
            Matcher m = p.matcher(text);
            while (m.find()) {
                if (layouts.containsKey(m.group(1))) passed++;
                else failed.add(f.getName() + " sets R.layout." + m.group(1) + " which does not exist");
            }
        }
    }

    /** Manifest, About text and changelog must agree on the version. */
    private static void checkVersionIsConsistent(File root) throws IOException {
        String manifest = new String(Files.readAllBytes(new File(root, "AndroidManifest.xml").toPath()),
                StandardCharsets.UTF_8);
        Matcher m = Pattern.compile("android:versionName=\"([^\"]+)\"").matcher(manifest);
        if (!m.find()) { failed.add("manifest has no versionName"); return; }
        String version = m.group(1);

        String strings = new String(Files.readAllBytes(new File(root, "res/values/strings.xml").toPath()),
                StandardCharsets.UTF_8);
        Matcher about = Pattern.compile("name=\"about_body\"[^>]*>(.*?)</string>", Pattern.DOTALL).matcher(strings);
        if (!about.find()) {
            failed.add("about_body string missing");
        } else if (!about.group(1).contains(version)) {
            failed.add("about_body does not mention " + version);
        } else {
            passed++;
        }

        String changelog = new String(Files.readAllBytes(new File(root, "CHANGELOG.md").toPath()),
                StandardCharsets.UTF_8);
        Matcher head = Pattern.compile("^## \\[([^\\]]+)\\]", Pattern.MULTILINE).matcher(changelog);
        if (!head.find()) failed.add("changelog has no version heading");
        else if (!head.group(1).equals(version)) failed.add("changelog newest entry is " + head.group(1)
                + " but the app is " + version);
        else passed++;

        Matcher code = Pattern.compile("android:versionCode=\"([0-9]+)\"").matcher(manifest);
        if (code.find()) {
            int expected = Integer.parseInt(version.replace(".", ""));
            if (Integer.parseInt(code.group(1)) == expected) passed++;
            else failed.add("versionCode " + code.group(1) + " does not match " + version + " (" + expected + ")");
        } else {
            failed.add("manifest has no versionCode");
        }
    }
}
