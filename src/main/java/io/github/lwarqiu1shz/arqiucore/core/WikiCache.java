package io.github.lwarqiu1shz.arqiucore.core;

import com.google.gson.GsonBuilder;
import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.net.HttpURLConnection;
import java.net.URI;
import java.net.URLConnection;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import org.slf4j.Logger;

/**
 * 把阿秋网站上的 WIKI 缓存到 .minecraft/ArqiuWikis，没网时 /wiki 也能打开本地的。
 *
 * <p>清单 wiki-list.json 由网站的 生成WIKI缓存清单.py 生成：每个 WIKI 有版本号（北京时间日期-当天第几版，
 * 例如 20261205-4）和文件列表。每次启动游戏在后台下载一次清单，本地没有或版本落后的 WIKI 整个重新下载。
 * 下载完一个 WIKI 才把它的版本记进 ArqiuWikis/wiki-list.json，中途断网下次会重下。</p>
 */
public final class WikiCache {
    private static final String SITE = "https://lw-arqiu1shz.github.io/";
    private static final String[] BASES = {
            SITE,
            "https://cdn.jsdelivr.net/gh/LW-Arqiu1shz/LW-Arqiu1shz.github.io@main/",
            "https://fastly.jsdelivr.net/gh/LW-Arqiu1shz/LW-Arqiu1shz.github.io@main/",
    };
    private static final String LIST = "wiki-list.json";
    public static final String FOLDER = "ArqiuWikis";
    private static final int MAX_BYTES = 16 << 20;
    private static final Set<String> TEXT = Set.of("html", "js", "css");

    /** 一个 WIKI。page 是网站里的文件夹，例如 "Solapocalypsis/"。 */
    public record Wiki(String modId, String name, String nameEn, String page, String version) {
    }

    private static volatile Path root;
    /** 核心自带的清单（编译时网站上有的 WIKI），网站清单下载不到时 /wiki 也知道有哪些、能打开在线的。 */
    private static final Map<String, Wiki> builtin = readBuiltin();
    /** 网站上的清单（这次启动下载到的），没下载到时为空。 */
    private static final Map<String, Wiki> online = new LinkedHashMap<>();
    /** 本地已经缓存好的。 */
    private static final Map<String, Wiki> local = new LinkedHashMap<>();
    private static boolean started;

    private WikiCache() {
    }

    /**
     * .minecraft 文件夹。启动器开了版本隔离时游戏目录是 .minecraft/versions/某版本，这时往上找两层，
     * 让所有版本共用一份缓存。
     */
    public static Path folder(Path gameDir) {
        Path dir = gameDir.toAbsolutePath().normalize();
        Path parent = dir.getParent();
        if (parent != null && parent.getFileName() != null && "versions".equals(parent.getFileName().toString())
                && parent.getParent() != null) {
            dir = parent.getParent();
        }
        return dir.resolve(FOLDER);
    }

    /** 读本地缓存记录；联网时（allowNetwork）再在后台线程更新缓存。每次启动只做一次。 */
    public static synchronized void start(Path gameDir, boolean allowNetwork, Logger log) {
        if (started) {
            return;
        }
        started = true;
        root = folder(gameDir);
        readLocal(log);
        if (!allowNetwork) {
            return;
        }
        Thread thread = new Thread(() -> {
            try {
                update(log);
            } catch (Throwable t) {
                log.info("[Arqiu Core] Wiki cache update failed: {}", t.toString());
            }
        }, "Arqiu Core wiki cache");
        thread.setDaemon(true);
        thread.setPriority(Thread.MIN_PRIORITY);
        thread.start();
    }

    /** 已知的 WIKI（自带的、本地缓存的、网站上的，后面的优先），按 {@link #folderName} 从 A 到 Z 排。 */
    public static synchronized List<Wiki> all() {
        Map<String, Wiki> map = new LinkedHashMap<>(builtin);
        map.putAll(local);
        map.putAll(online);
        List<Wiki> list = new ArrayList<>(map.values());
        list.sort((a, b) -> folderName(a).compareToIgnoreCase(folderName(b)));
        return list;
    }

    /** 指令里用的名字 = 网站上的文件夹名 = 英文全名，空格和符号换成 -，例如 OriGolds-Ancient-Reforge。 */
    public static String folderName(Wiki w) {
        String p = w.page();
        return p.endsWith("/") ? p.substring(0, p.length() - 1) : p;
    }

    /** 按 mod ID、文件夹名、中文名或英文名找（不分大小写）。 */
    public static Wiki find(String query) {
        String q = query.trim().toLowerCase(Locale.ROOT);
        for (Wiki w : all()) {
            if (q.equals(w.modId().toLowerCase(Locale.ROOT))
                    || q.equals(w.page().replace("/", "").toLowerCase(Locale.ROOT))
                    || q.equals(w.name().toLowerCase(Locale.ROOT))
                    || q.equals(w.nameEn().toLowerCase(Locale.ROOT))) {
                return w;
            }
        }
        return null;
    }

    /** 在线 WIKI 的地址。 */
    public static String onlineUrl(Wiki w) {
        return SITE + w.page();
    }

    /** 本地缓存的首页；没缓存时为 null。 */
    public static synchronized Path localIndex(Wiki w) {
        Wiki cached = local.get(w.modId());
        if (cached == null || root == null) {
            return null;
        }
        Path index = root.resolve(cached.page()).resolve("index.html");
        return Files.isRegularFile(index) ? index : null;
    }

    /** 本地缓存的版本；没缓存时为空字符串。 */
    public static synchronized String cachedVersion(Wiki w) {
        Wiki cached = local.get(w.modId());
        return cached == null ? "" : cached.version();
    }

    /** 比较两个 WIKI 版本号（20261205-4）：先比日期，再比第几版。 */
    public static int compare(String a, String b) {
        long[] x = parse(a);
        long[] y = parse(b);
        return x[0] != y[0] ? Long.compare(x[0], y[0]) : Long.compare(x[1], y[1]);
    }

    private static long[] parse(String v) {
        long[] out = {0, 0};
        if (v == null) {
            return out;
        }
        String[] parts = v.trim().split("-", 2);
        try {
            out[0] = Long.parseLong(parts[0].trim());
            if (parts.length > 1) {
                out[1] = Long.parseLong(parts[1].trim().replaceFirst("^[vV]", ""));
            }
        } catch (NumberFormatException ignored) {
            // 写错的版本号当作最旧
        }
        return out;
    }

    // ---------- 自带清单 wikis.json（和这个类在同一个包里） ----------

    private static Map<String, Wiki> readBuiltin() {
        try (InputStream in = WikiCache.class.getResourceAsStream("wikis.json")) {
            if (in != null) {
                return wikis(JsonParser.parseString(new String(in.readAllBytes(), StandardCharsets.UTF_8)));
            }
        } catch (Exception ignored) {
            // 没有自带清单也能用，只是要等网站清单
        }
        return new LinkedHashMap<>();
    }

    // ---------- 本地记录 ArqiuWikis/wiki-list.json ----------

    private static void readLocal(Logger log) {
        Path file = root.resolve(LIST);
        if (!Files.isRegularFile(file)) {
            return;
        }
        try {
            JsonElement json = JsonParser.parseString(Files.readString(file, StandardCharsets.UTF_8));
            synchronized (WikiCache.class) {
                local.clear();
                local.putAll(wikis(json));
            }
        } catch (Exception e) {
            log.info("[Arqiu Core] Could not read {}: {}", file, e.toString());
        }
    }

    private static void writeLocal() throws IOException {
        JsonObject wikis = new JsonObject();
        synchronized (WikiCache.class) {
            for (Wiki w : local.values()) {
                JsonObject o = new JsonObject();
                o.addProperty("name", w.name());
                o.addProperty("name_en", w.nameEn());
                o.addProperty("page", w.page());
                o.addProperty("version", w.version());
                wikis.add(w.modId(), o);
            }
        }
        JsonObject out = new JsonObject();
        out.addProperty("about", "Arqiu Core 缓存的 WIKI（游戏里 /wiki <模组ID> 打开）。删掉这个文件夹会在下次联网启动时重新下载。");
        out.add("wikis", wikis);
        writeAtomic(root.resolve(LIST), new GsonBuilder().setPrettyPrinting().disableHtmlEscaping().create()
                .toJson(out).getBytes(StandardCharsets.UTF_8));
    }

    private static Map<String, Wiki> wikis(JsonElement json) {
        Map<String, Wiki> map = new LinkedHashMap<>();
        if (!json.isJsonObject() || !json.getAsJsonObject().has("wikis")) {
            return map;
        }
        JsonElement el = json.getAsJsonObject().get("wikis");
        if (!el.isJsonObject()) {
            return map;
        }
        for (Map.Entry<String, JsonElement> e : el.getAsJsonObject().entrySet()) {
            if (!e.getValue().isJsonObject()) {
                continue;
            }
            JsonObject o = e.getValue().getAsJsonObject();
            String page = string(o, "page", "");
            if (!safePath(page)) {
                continue;
            }
            if (!page.endsWith("/")) {
                page += "/";
            }
            String name = string(o, "name", e.getKey());
            map.put(e.getKey(), new Wiki(e.getKey(), name, string(o, "name_en", name), page, string(o, "version", "")));
        }
        return map;
    }

    // ---------- 联网更新 ----------

    private static void update(Logger log) throws IOException {
        String base = null;
        JsonObject list = null;
        String testBase = System.getProperty("arqiucore.wikiurl");
        String[] bases = testBase != null && !testBase.isBlank() ? new String[]{testBase.trim()} : BASES;
        for (String b : bases) {
            String url = b.endsWith("/") ? b : b + "/";
            try {
                JsonElement json = JsonParser.parseString(new String(fetch(url + LIST), StandardCharsets.UTF_8));
                if (json.isJsonObject()) {
                    base = url;
                    list = json.getAsJsonObject();
                    break;
                }
            } catch (Exception e) {
                log.debug("[Arqiu Core] {} failed: {}", url + LIST, e.toString());
            }
        }
        if (list == null) {
            log.info("[Arqiu Core] Could not reach the wiki list; using the cached wikis.");
            return;
        }
        Map<String, Wiki> latest = wikis(list);
        synchronized (WikiCache.class) {
            online.clear();
            online.putAll(latest);
        }
        JsonObject files = list.getAsJsonObject("wikis");
        Set<String> dirs = new HashSet<>();
        for (Map.Entry<String, JsonElement> e : files.entrySet()) {
            for (String f : fileList(e.getValue())) {
                dirs.add(f.substring(0, f.indexOf('/')));
            }
        }
        Set<String> done = new HashSet<>();
        for (Wiki w : latest.values()) {
            Wiki cached;
            synchronized (WikiCache.class) {
                cached = local.get(w.modId());
            }
            if (cached != null && compare(cached.version(), w.version()) >= 0 && localIndex(cached) != null) {
                continue;
            }
            try {
                for (String f : fileList(files.get(w.modId()))) {
                    if (done.add(f)) {
                        download(base, f, dirs);
                    }
                }
                synchronized (WikiCache.class) {
                    local.put(w.modId(), w);
                }
                writeLocal();
                log.info("[Arqiu Core] Cached wiki {} {}", w.modId(), w.version());
            } catch (Exception e) {
                log.info("[Arqiu Core] Could not cache wiki {}: {}", w.modId(), e.toString());
            }
        }
    }

    private static List<String> fileList(JsonElement wiki) {
        List<String> out = new ArrayList<>();
        if (wiki == null || !wiki.isJsonObject() || !wiki.getAsJsonObject().has("files")) {
            return out;
        }
        JsonElement el = wiki.getAsJsonObject().get("files");
        if (el.isJsonArray()) {
            for (JsonElement f : (JsonArray) el) {
                if (f.isJsonPrimitive() && safePath(f.getAsString()) && f.getAsString().indexOf('/') > 0) {
                    out.add(f.getAsString());
                }
            }
        }
        return out;
    }

    /** 只收网站里的相对路径：不许 ..、开头的 /、反斜杠、冒号，免得写到 ArqiuWikis 外面。 */
    private static boolean safePath(String p) {
        if (p == null || p.isEmpty() || p.startsWith("/") || p.contains("\\") || p.contains(":")) {
            return false;
        }
        for (String part : p.split("/")) {
            if (part.equals("..") || part.equals(".")) {
                return false;
            }
        }
        return true;
    }

    private static void download(String base, String rel, Set<String> dirs) throws IOException {
        byte[] data = fetch(base + rel);
        String ext = rel.substring(rel.lastIndexOf('.') + 1).toLowerCase(Locale.ROOT);
        if (TEXT.contains(ext)) {
            data = localize(new String(data, StandardCharsets.UTF_8), dirs).getBytes(StandardCharsets.UTF_8);
        }
        Path target = root.resolve(rel).normalize();
        if (!target.startsWith(root)) {
            throw new IOException("bad path " + rel);
        }
        writeAtomic(target, data);
    }

    /**
     * 网页里的网址改成本地能用的（WIKI 页面都在第一层文件夹里）：
     * "/mc/x" → "../mc/x"；"../OriGolds/" → "../OriGolds/index.html"（本地打开文件夹不会自动进首页）；
     * 回网站首页的 "../" 改成在线网站。
     */
    static String localize(String text, Set<String> dirs) {
        if (dirs.isEmpty()) {
            return text;
        }
        StringBuilder alt = new StringBuilder();
        for (String d : dirs) {
            alt.append(alt.length() == 0 ? "" : "|").append(Pattern.quote(d));
        }
        String group = "(" + alt + ")";
        text = text.replaceAll("([\"'`(])/" + group + "/", "$1../$2/");
        text = text.replaceAll("([\"'`(])\\.\\./" + group + "/([\"'`#?])", "$1../$2/index.html$3");
        text = text.replaceAll("([\"'`])\\.\\./([\"'`#])", "$1" + Matcher.quoteReplacement(SITE) + "$2");
        return text;
    }

    private static void writeAtomic(Path target, byte[] data) throws IOException {
        Files.createDirectories(target.getParent());
        Path tmp = Files.createTempFile(target.getParent(), ".dl-", ".tmp");
        try {
            Files.write(tmp, data);
            try {
                Files.move(tmp, target, StandardCopyOption.REPLACE_EXISTING, StandardCopyOption.ATOMIC_MOVE);
            } catch (IOException e) {
                Files.move(tmp, target, StandardCopyOption.REPLACE_EXISTING);
            }
        } finally {
            Files.deleteIfExists(tmp);
        }
    }

    private static byte[] fetch(String url) throws IOException {
        URLConnection conn = URI.create(url).toURL().openConnection();
        conn.setConnectTimeout(5000);
        conn.setReadTimeout(15000);
        conn.setRequestProperty("User-Agent", "ArqiuCore/1.1 (Minecraft mod)");
        conn.setUseCaches(false);
        try {
            if (conn instanceof HttpURLConnection http && http.getResponseCode() != 200) {
                throw new IOException("HTTP " + http.getResponseCode());
            }
            try (InputStream in = conn.getInputStream()) {
                ByteArrayOutputStream out = new ByteArrayOutputStream();
                byte[] buf = new byte[8192];
                int n;
                while ((n = in.read(buf)) > 0) {
                    out.write(buf, 0, n);
                    if (out.size() > MAX_BYTES) {
                        throw new IOException("file too large");
                    }
                }
                return out.toByteArray();
            }
        } finally {
            if (conn instanceof HttpURLConnection http) {
                http.disconnect();
            }
        }
    }

    private static String string(JsonObject o, String key, String fallback) {
        JsonElement el = o.get(key);
        return el != null && el.isJsonPrimitive() && !el.getAsString().isEmpty() ? el.getAsString() : fallback;
    }
}
