package io.github.lwarqiu1shz.arqiucore.core;

import java.io.IOException;
import java.io.Reader;
import java.io.Writer;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Properties;

/**
 * 设置文件 config/arqiucore.properties。只有一项：enabled=false 时完全不联网（不检查更新、不缓存 WIKI）。
 * 整合包作者不想让玩家看到提醒时，把它改成 false 就行。
 */
public final class Settings {
    public static final String FILE_NAME = "arqiucore.properties";

    private Settings() {
    }

    public static boolean enabled(Path configDir, org.slf4j.Logger log) {
        Path file = configDir.resolve(FILE_NAME);
        Properties props = new Properties();
        if (Files.isRegularFile(file)) {
            try (Reader in = Files.newBufferedReader(file, StandardCharsets.UTF_8)) {
                props.load(in);
            } catch (IOException | IllegalArgumentException e) {
                log.warn("[Arqiu Core] Could not read {}: {}", file, e.toString());
            }
            return !"false".equalsIgnoreCase(props.getProperty("enabled", "true").trim());
        }
        try {
            Files.createDirectories(configDir);
            try (Writer out = Files.newBufferedWriter(file, StandardCharsets.UTF_8)) {
                out.write("# 阿秋模组核心 / Arqiu Core\n");
                out.write("# 进入世界时检查阿秋的模组有没有新版本，启动时缓存 WIKI。改成 false 就不再联网。\n");
                out.write("# Checks Arqiu's mods for new versions and caches their wikis. Set to false to stay offline.\n");
                out.write("enabled=true\n");
            }
        } catch (IOException e) {
            log.warn("[Arqiu Core] Could not write {}: {}", file, e.toString());
        }
        return true;
    }
}
