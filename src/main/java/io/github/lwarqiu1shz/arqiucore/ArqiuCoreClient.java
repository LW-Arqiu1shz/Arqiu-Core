package io.github.lwarqiu1shz.arqiucore;

import io.github.lwarqiu1shz.arqiucore.core.Settings;
import io.github.lwarqiu1shz.arqiucore.core.UpdateCheck;
import io.github.lwarqiu1shz.arqiucore.core.WikiCache;
import io.github.lwarqiu1shz.arqiucore.core.WikiCommand;
import java.util.List;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.TimeUnit;
import net.minecraft.client.Minecraft;
import net.neoforged.fml.loading.FMLPaths;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.common.Mod;
import net.neoforged.neoforge.client.event.ClientPlayerNetworkEvent;
import net.neoforged.neoforge.client.event.RegisterClientCommandsEvent;
import net.neoforged.neoforge.common.NeoForge;

/**
 * 客户端入口（专用服务端不会加载此类）：进入世界时把检查结果发到聊天栏，每次启动游戏只发一次；
 * 缓存 WIKI，注册客户端指令 /wiki。
 */
@Mod(value = ArqiuCore.MOD_ID, dist = Dist.CLIENT)
public final class ArqiuCoreClient {
    private static boolean shown;

    public ArqiuCoreClient(ModContainer modContainer) {
        NeoForge.EVENT_BUS.addListener(ArqiuCoreClient::onLoggingIn);
        NeoForge.EVENT_BUS.addListener(ArqiuCoreClient::onRegisterCommands);
        WikiCache.start(FMLPaths.GAMEDIR.get(), Settings.enabled(FMLPaths.CONFIGDIR.get(), ArqiuCore.LOG), ArqiuCore.LOG);
    }

    private static void onRegisterCommands(RegisterClientCommandsEvent event) {
        event.getDispatcher().register(WikiCommand.node(WikiMessages::show));
    }

    private static void onLoggingIn(ClientPlayerNetworkEvent.LoggingIn event) {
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
}
