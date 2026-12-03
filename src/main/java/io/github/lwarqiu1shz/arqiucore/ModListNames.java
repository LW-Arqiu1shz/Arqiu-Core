package io.github.lwarqiu1shz.arqiucore;

import java.util.LinkedHashSet;
import java.util.Set;
import net.minecraft.locale.Language;

/**
 * 模组列表的双语名称，对所有模组生效：阿秋的模组都靠它，不用各自再写一遍。
 *
 * <p>某个模组的语言文件里有 {@code fml.menu.mods.info.displayname.<modid>}
 * （或 26.x 的 {@code neoforge.screen.mods.info.displayname.<modid>}）时，模组列表显示这个翻译名，
 * 排序也按它；搜索同时匹配翻译名和原名（中文界面下搜英文名也能找到）。没有译文的模组原样不动。</p>
 *
 * <p>此类必须位于 Mixin 配置包之外，供 Mixin 安全引用。</p>
 */
public final class ModListNames {
    private static final String[] NAME_KEYS = {
            "neoforge.screen.mods.info.displayname.", "fml.menu.mods.info.displayname."};

    private ModListNames() {
    }

    /** 当前语言下的翻译名；没有译文时为 null。 */
    public static String translated(String modId) {
        for (String prefix : NAME_KEYS) {
            if (Language.getInstance().has(prefix + modId)) {
                return Language.getInstance().getOrDefault(prefix + modId);
            }
        }
        return null;
    }

    /** 显示用：有译文就用翻译名，否则原样。 */
    public static String displayName(String modId, String shown) {
        String name = translated(modId);
        return name == null ? shown : name;
    }

    /** 搜索用：显示的名字 + 翻译名 + 原名（去重）。只用来做包含匹配，不显示在界面上。 */
    public static String searchText(String modId, String shown, String original) {
        Set<String> parts = new LinkedHashSet<>();
        parts.add(shown);
        String name = translated(modId);
        if (name != null) {
            parts.add(name);
        }
        if (original != null && !original.isEmpty()) {
            parts.add(original);
        }
        return String.join(" ", parts);
    }

    /** 简介：当前语言有 {@code fml.menu.mods.info.description.<modid>} 时用它（Forge 1.20.1 自己不翻译简介）。 */
    public static String description(String modId, String original) {
        String key = "fml.menu.mods.info.description." + modId;
        return Language.getInstance().has(key) ? Language.getInstance().getOrDefault(key) : original;
    }
}
