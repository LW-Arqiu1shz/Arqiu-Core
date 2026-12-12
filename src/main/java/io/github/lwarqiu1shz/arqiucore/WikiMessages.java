package io.github.lwarqiu1shz.arqiucore;

import io.github.lwarqiu1shz.arqiucore.core.WikiCache;
import java.net.URI;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.resources.language.I18n;
import net.minecraft.network.chat.ClickEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.HoverEvent;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.network.chat.Style;

/**
 * /wiki 的回复（只显示在自己的聊天栏）：
 * <pre>
 * 焚于烈日之下 Wiki：[在线Wiki] [本地Wiki]
 * </pre>
 * 本地没缓存时第二个按钮是灰色的 [本地Wiki未缓存]。/wiki 不写模组时列出全部。
 */
final class WikiMessages {
    private static final String KEY = "message." + ArqiuCore.MOD_ID + ".wiki.";

    private WikiMessages() {
    }

    static void show(String query) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null) {
            return;
        }
        for (Component line : lines(query)) {
            mc.player.sendSystemMessage(line);
        }
    }

    private static List<Component> lines(String query) {
        List<Component> lines = new ArrayList<>();
        List<WikiCache.Wiki> all = WikiCache.all();
        if (!query.isBlank()) {
            WikiCache.Wiki wiki = WikiCache.find(query);
            if (wiki != null) {
                lines.add(line(wiki));
                return lines;
            }
            lines.add(Component.translatable(KEY + "unknown", query).withStyle(ChatFormatting.RED));
        }
        if (all.isEmpty()) {
            lines.add(Component.translatable(KEY + "none").withStyle(ChatFormatting.GRAY));
            return lines;
        }
        lines.add(Component.translatable(KEY + "list").withStyle(ChatFormatting.GOLD));
        for (WikiCache.Wiki w : all) {
            lines.add(line(w));
        }
        return lines;
    }

    private static Component line(WikiCache.Wiki w) {
        boolean chinese = "zh".equals(I18n.get("message." + ArqiuCore.MOD_ID + ".name_language"));
        MutableComponent line = Component.translatable(KEY + "title", chinese ? w.name() : w.nameEn())
                .withStyle(Style.EMPTY.withColor(ChatFormatting.YELLOW)
                        .withHoverEvent(new HoverEvent.ShowText(Component.literal("/wiki " + WikiCache.folderName(w)))));
        line.append(" ");
        Style online = Style.EMPTY.withColor(ChatFormatting.AQUA).withUnderlined(true)
                .withHoverEvent(new HoverEvent.ShowText(Component.translatable(KEY + "online.hover")));
        try {
            online = online.withClickEvent(new ClickEvent.OpenUrl(URI.create(WikiCache.onlineUrl(w))));
        } catch (IllegalArgumentException ignored) {
            // 地址写错了就只显示文字
        }
        line.append(Component.translatable(KEY + "online").withStyle(online));
        line.append(" ");
        Path index = WikiCache.localIndex(w);
        if (index != null) {
            line.append(Component.translatable(KEY + "local").withStyle(Style.EMPTY
                    .withColor(ChatFormatting.GREEN).withUnderlined(true)
                    .withHoverEvent(new HoverEvent.ShowText(Component.translatable(KEY + "local.hover", WikiCache.cachedVersion(w))))
                    .withClickEvent(new ClickEvent.OpenFile(index))));
        } else {
            line.append(Component.translatable(KEY + "not_cached").withStyle(Style.EMPTY
                    .withColor(ChatFormatting.GRAY)
                    .withHoverEvent(new HoverEvent.ShowText(Component.translatable(KEY + "not_cached.hover")))));
        }
        return line;
    }
}
