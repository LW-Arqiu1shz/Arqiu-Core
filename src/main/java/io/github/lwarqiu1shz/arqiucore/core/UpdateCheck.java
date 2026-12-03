package io.github.lwarqiu1shz.arqiucore.core;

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
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.concurrent.CompletableFuture;
import org.slf4j.Logger;

/**
 * 联网检查一次更新（与加载器、MC 版本无关的部分）。
 *
 * <p>版本文件 mod-updates.json 放在阿秋的个人网站仓库里，由网站的 works.js / updates.js 自动生成。
 * 按顺序试下面几个地址，拿到第一个能用的就停；全都连不上就当没有更新，不打扰玩家。</p>
 */
public final class UpdateCheck {
    private static final String[] URLS = {
            "https://lw-arqiu1shz.github.io/mod-updates.json",
            "https://cdn.jsdelivr.net/gh/LW-Arqiu1shz/LW-Arqiu1shz.github.io@main/mod-updates.json",
            "https://fastly.jsdelivr.net/gh/LW-Arqiu1shz/LW-Arqiu1shz.github.io@main/mod-updates.json",
    };
    private static final int CONNECT_TIMEOUT_MS = 5000;
    private static final int READ_TIMEOUT_MS = 8000;
    private static final int MAX_BYTES = 1 << 20;
    /** 悬停提示里最多列出几个版本的更新内容。 */
    private static final int MAX_VERSIONS_SHOWN = 3;

    /** 一个版本的更新内容。 */
    public record Release(String version, String date, List<String> changes) {
    }

    /** 一个有新版本的模组。nameZh / nameEn 是显示名，page 是下载页。 */
    public record Update(String modId, String nameZh, String nameEn, String current, String latest,
                         String page, List<Release> releases) {
    }

    private static volatile CompletableFuture<List<Update>> result;

    private UpdateCheck() {
    }

    /** 本次启动的检查结果；还没开始检查时为 null。结果为 null 表示连不上网站（不是「没有更新」）。 */
    public static CompletableFuture<List<Update>> result() {
        return result;
    }


    /** 只检查作者里写了 Arqiu-owo 的模组：别人的模组碰巧和阿秋的模组同一个 ID 时不会误报。 */
    public static boolean isArqiuMod(String authors) {
        return authors != null && authors.toLowerCase(java.util.Locale.ROOT).contains("arqiu-owo");
    }
    /**
     * 在后台线程开始检查（每次启动只检查一次）。
     *
     * @param installed 本机装着的、不是内嵌在别的模组里的模组：modId → 版本
     * @param mcVersion 例如 "26.1.2"
     * @param loader    "neoforge" / "fabric" / "forge"
     */
    public static synchronized void start(Map<String, String> installed, String mcVersion, String loader, Logger log) {
        if (result != null) {
            return;
        }
        CompletableFuture<List<Update>> future = new CompletableFuture<>();
        result = future;
        Thread thread = new Thread(() -> {
            List<Update> updates;
            try {
                updates = check(installed, mcVersion, loader, log);
            } catch (Throwable t) {
                log.info("[Arqiu Core] Update check failed: {}", t.toString());
                updates = null;
            }
            future.complete(updates);
        }, "Arqiu Core update check");
        thread.setDaemon(true);
        thread.start();
    }

    private static List<Update> check(Map<String, String> installed, String mcVersion, String loader, Logger log) {
        JsonObject root = download(log);
        if (root == null) {
            return null;
        }
        JsonObject mods = root.has("mods") && root.get("mods").isJsonObject() ? root.getAsJsonObject("mods") : new JsonObject();
        List<Update> updates = new ArrayList<>();
        for (Map.Entry<String, String> mod : installed.entrySet()) {
            JsonElement el = mods.get(mod.getKey());
            if (el == null || !el.isJsonObject()) {
                continue;
            }
            JsonObject info = el.getAsJsonObject();
            String latest = latestFor(info, mcVersion, loader);
            String current = mod.getValue();
            if (latest == null || Versions.compare(latest, current) <= 0) {
                continue;
            }
            String nameZh = string(info, "name", mod.getKey());
            String nameEn = string(info, "name_en", nameZh);
            String page = string(info, "page", "https://lw-arqiu1shz.github.io");
            updates.add(new Update(mod.getKey(), nameZh, nameEn, Versions.clean(current), latest, page,
                    releasesBetween(info, current, latest)));
            log.info("[Arqiu Core] {} {} -> {} ({})", mod.getKey(), Versions.clean(current), latest, page);
        }
        updates.sort((a, b) -> a.nameZh().compareTo(b.nameZh()));
        return Collections.unmodifiableList(updates);
    }

    /** latest 里按 "26.1.2-neoforge" → "26.1.2" → "*" 的顺序找这个 MC 版本 + 加载器的最新版本。 */
    private static String latestFor(JsonObject info, String mcVersion, String loader) {
        JsonElement el = info.get("latest");
        if (el == null) {
            return null;
        }
        if (el.isJsonPrimitive()) {
            return el.getAsString();
        }
        if (!el.isJsonObject()) {
            return null;
        }
        JsonObject latest = el.getAsJsonObject();
        for (String key : new String[]{mcVersion + "-" + loader, mcVersion, "*"}) {
            JsonElement v = latest.get(key);
            if (v != null && v.isJsonPrimitive()) {
                return v.getAsString();
            }
        }
        return null;
    }

    /** current（不含）到 latest（含）之间的版本，新的在前，最多 MAX_VERSIONS_SHOWN 个。 */
    private static List<Release> releasesBetween(JsonObject info, String current, String latest) {
        List<Release> list = new ArrayList<>();
        JsonElement el = info.get("releases");
        if (el == null || !el.isJsonArray()) {
            return list;
        }
        for (JsonElement r : el.getAsJsonArray()) {
            if (!r.isJsonObject()) {
                continue;
            }
            JsonObject o = r.getAsJsonObject();
            String version = string(o, "version", "");
            if (version.isEmpty() || Versions.compare(version, current) <= 0 || Versions.compare(version, latest) > 0) {
                continue;
            }
            List<String> changes = new ArrayList<>();
            JsonElement items = o.get("changes");
            if (items != null && items.isJsonArray()) {
                for (JsonElement item : (JsonArray) items) {
                    if (item.isJsonPrimitive()) {
                        changes.add(item.getAsString());
                    }
                }
            }
            list.add(new Release(version, string(o, "date", ""), changes));
        }
        list.sort((a, b) -> Versions.compare(b.version(), a.version()));
        return list.size() > MAX_VERSIONS_SHOWN ? new ArrayList<>(list.subList(0, MAX_VERSIONS_SHOWN)) : list;
    }

    private static String string(JsonObject o, String key, String fallback) {
        JsonElement el = o.get(key);
        return el != null && el.isJsonPrimitive() && !el.getAsString().isEmpty() ? el.getAsString() : fallback;
    }

    private static JsonObject download(Logger log) {
        // 测试用：启动参数 -Darqiucore.url=file:///D:/.../mod-updates.json 可以换成别的版本列表
        String testUrl = System.getProperty("arqiucore.url");
        String[] urls = testUrl != null && !testUrl.isBlank() ? new String[]{testUrl.trim()} : URLS;
        for (String url : urls) {
            try {
                URLConnection conn = URI.create(url).toURL().openConnection();
                conn.setConnectTimeout(CONNECT_TIMEOUT_MS);
                conn.setReadTimeout(READ_TIMEOUT_MS);
                conn.setRequestProperty("User-Agent", "ArqiuCore/1.0 (Minecraft mod)");
                conn.setRequestProperty("Accept", "application/json");
                conn.setUseCaches(false);
                try {
                    if (conn instanceof HttpURLConnection http && http.getResponseCode() != 200) {
                        log.debug("[Arqiu Core] {} returned HTTP {}", url, http.getResponseCode());
                        continue;
                    }
                    try (InputStream in = conn.getInputStream()) {
                        JsonElement json = JsonParser.parseString(readLimited(in));
                        if (json.isJsonObject()) {
                            return json.getAsJsonObject();
                        }
                    }
                } finally {
                    if (conn instanceof HttpURLConnection http) {
                        http.disconnect();
                    }
                }
            } catch (Exception e) {
                log.debug("[Arqiu Core] {} failed: {}", url, e.toString());
            }
        }
        log.info("[Arqiu Core] Could not reach the update list; skipping the check this time.");
        return null;
    }

    private static String readLimited(InputStream in) throws IOException {
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        byte[] buf = new byte[8192];
        int n;
        while ((n = in.read(buf)) > 0) {
            out.write(buf, 0, n);
            if (out.size() > MAX_BYTES) {
                throw new IOException("update list too large");
            }
        }
        return out.toString(StandardCharsets.UTF_8);
    }
}
