package io.github.lwarqiu1shz.arqiucore.core;

import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import com.mojang.brigadier.builder.RequiredArgumentBuilder;
import java.util.Locale;
import java.util.function.Consumer;

/**
 * 客户端指令 /wiki [模组英文全名]：只在玩家自己的电脑上运行，服务器不用装。
 * 指令的样子（模组 ID 自动补全）放在这里，各个加载器只负责把它注册上、把结果显示到聊天栏。
 */
public final class WikiCommand {
    public static final String NAME = "wiki";

    private WikiCommand() {
    }

    /** @param run 收到的参数（不写模组时是空字符串） */
    public static <S> LiteralArgumentBuilder<S> node(Consumer<String> run) {
        return LiteralArgumentBuilder.<S>literal(NAME)
                .executes(c -> {
                    run.accept("");
                    return 1;
                })
                .then(RequiredArgumentBuilder.<S, String>argument("mod", StringArgumentType.greedyString())
                        // 提示英文全名（和 WIKI 网址一样，例如 OriGolds-Ancient-Reforge），Brigadier 会按 A 到 Z 排好
                        .suggests((c, b) -> {
                            String typed = b.getRemaining().toLowerCase(Locale.ROOT);
                            for (WikiCache.Wiki w : WikiCache.all()) {
                                String name = WikiCache.folderName(w);
                                if (name.toLowerCase(Locale.ROOT).startsWith(typed)) {
                                    b.suggest(name);
                                }
                            }
                            return b.buildFuture();
                        })
                        .executes(c -> {
                            run.accept(StringArgumentType.getString(c, "mod"));
                            return 1;
                        }));
    }

    /** Fabric 用：聊天栏发出的指令是不是 /wiki，是的话返回参数，否则 null。 */
    public static String argumentOf(String command) {
        String c = command.trim();
        if (c.equalsIgnoreCase(NAME)) {
            return "";
        }
        if (c.length() > NAME.length() && c.regionMatches(true, 0, NAME + " ", 0, NAME.length() + 1)) {
            return c.substring(NAME.length() + 1).trim();
        }
        return null;
    }
}
