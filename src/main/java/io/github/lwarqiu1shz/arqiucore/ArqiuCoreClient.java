package io.github.lwarqiu1shz.arqiucore;

import com.mojang.brigadier.CommandDispatcher;
import io.github.lwarqiu1shz.arqiucore.core.UpdateCheck;
import io.github.lwarqiu1shz.arqiucore.core.WikiCommand;
import java.util.List;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.TimeUnit;
import net.minecraft.client.Minecraft;

/**
 * 客户端：进入世界时（{@code ClientPacketListenerMixin}）把检查结果发到聊天栏，每次启动游戏只发一次；处理客户端指令 /wiki。
 */
public final class ArqiuCoreClient {
    private static boolean shown;

    private ArqiuCoreClient() {
    }

    public static void onJoin() {
        CompletableFuture<List<UpdateCheck.Update>> result = UpdateCheck.result();
        if (shown || result == null) {
            return;
        }
        // 最多等 10 秒；连不上或者 10 秒还没查完，就提示一句「网络问题」。
        // 至少等进世界 2 秒后再发：不在「进入世界」事件当中往聊天栏发消息（别的模组这时可能还没准备好），也不会被进服消息淹没。
        result.copy().completeOnTimeout(null, 10, TimeUnit.SECONDS).thenAcceptAsync(updates -> {
            if (updates != null && updates.isEmpty()) {
                return;
            }
            Minecraft mc = Minecraft.getInstance();
            mc.execute(() -> {
                // 检查还没结束玩家就退出了世界：留到下次进入世界再发
                if (shown || mc.player == null) {
                    return;
                }
                shown = true;
                var lines = updates == null ? List.of(NoticeMessages.offline()) : NoticeMessages.lines(updates);
                for (var line : lines) {
                    mc.player.sendSystemMessage(line);
                }
            });
        }, CompletableFuture.delayedExecutor(2, TimeUnit.SECONDS));
    }

    /** 把 /wiki 加进客户端的指令表：聊天栏里能补全、不会标红。真正执行在 {@link #runWikiCommand}。 */
    public static <S> void addWikiCommand(CommandDispatcher<S> dispatcher) {
        dispatcher.register(WikiCommand.<S>node(arg -> { }));
    }

    /** 玩家在聊天栏发出的指令是 /wiki 时在本地处理，返回 true（不再发给服务器）。 */
    public static boolean runWikiCommand(String command) {
        String arg = WikiCommand.argumentOf(command);
        if (arg == null) {
            return false;
        }
        WikiMessages.show(arg);
        return true;
    }
}
