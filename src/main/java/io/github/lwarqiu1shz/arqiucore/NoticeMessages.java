package io.github.lwarqiu1shz.arqiucore;

import io.github.lwarqiu1shz.arqiucore.core.UpdateCheck;
import java.net.URI;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.client.resources.language.I18n;
import net.minecraft.network.chat.ClickEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.HoverEvent;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.network.chat.Style;

/**
 * 聊天栏里的提醒：
 * <pre>
 * 你的模组有新版本啦！
 * 金源工艺 · [前往更新]
 * 金源工艺：古金极锻 · [前往更新]
 * </pre>
 * 鼠标放在模组名上显示版本和更新内容，点「前往更新」打开下载页（MC百科）。
 */
final class NoticeMessages {
    private static final String KEY = "message." + ArqiuCore.MOD_ID + ".";

    private NoticeMessages() {
    }

    static List<Component> lines(List<UpdateCheck.Update> updates) {
        // 语言文件里写着该用哪个名字：中文界面用中文名，其它语言用英文名
        boolean chinese = "zh".equals(I18n.get(KEY + "name_language"));
        List<Component> lines = new ArrayList<>();
        lines.add(Component.translatable(KEY + "header").withStyle(Style.EMPTY
                .withColor(ChatFormatting.GOLD)
                .withHoverEvent(new HoverEvent.ShowText(Component.translatable(KEY + "how_to_turn_off")))));
        for (UpdateCheck.Update u : updates) {
            String name = chinese ? u.nameZh() : u.nameEn();
            MutableComponent line = Component.empty();
            line.append(Component.literal(name).withStyle(Style.EMPTY
                    .withColor(ChatFormatting.YELLOW)
                    .withHoverEvent(new HoverEvent.ShowText(changes(name, u)))));
            line.append(Component.literal(" · ").withStyle(ChatFormatting.GRAY));
            Style link = Style.EMPTY.withColor(ChatFormatting.AQUA).withUnderlined(true)
                    .withHoverEvent(new HoverEvent.ShowText(Component.translatable(KEY + "open_page")));
            try {
                link = link.withClickEvent(new ClickEvent.OpenUrl(URI.create(u.page())));
            } catch (IllegalArgumentException ignored) {
                // 地址写错了就只显示文字
            }
            line.append(Component.translatable(KEY + "update").withStyle(link));
            lines.add(line);
        }
        return lines;
    }

    /** 连不上网站、或者 10 秒内没查完时的提示。 */
    static Component offline() {
        return Component.translatable(KEY + "offline").withStyle(Style.EMPTY
                .withColor(ChatFormatting.GRAY)
                .withHoverEvent(new HoverEvent.ShowText(Component.translatable(KEY + "how_to_turn_off"))));
    }

    private static Component changes(String name, UpdateCheck.Update u) {
        MutableComponent text = Component.literal(name).withStyle(ChatFormatting.YELLOW);
        text.append(Component.literal("\n" + u.current() + " → " + u.latest()).withStyle(ChatFormatting.WHITE));
        for (UpdateCheck.Release r : u.releases()) {
            String head = r.date().isEmpty() ? r.version() : r.version() + "  (" + r.date() + ")";
            text.append(Component.literal("\n\n" + head).withStyle(ChatFormatting.WHITE));
            for (String change : r.changes()) {
                text.append(Component.literal("\n· " + change).withStyle(ChatFormatting.GRAY));
            }
        }
        return text;
    }
}
