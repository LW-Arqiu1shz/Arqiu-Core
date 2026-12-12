package io.github.lwarqiu1shz.arqiucore.mixin;

import io.github.lwarqiu1shz.arqiucore.ArqiuCoreClient;
import io.github.lwarqiu1shz.arqiucore.core.WikiCommand;
import net.minecraft.client.multiplayer.ClientPacketListener;
import net.minecraft.network.protocol.game.ClientboundCommandsPacket;
import net.minecraft.network.protocol.game.ClientboundLoginPacket;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * 不依赖 Fabric API 的客户端钩子：
 * 进入世界（收到登录包、本地玩家已创建）时通知 {@link ArqiuCoreClient}；
 * 客户端指令 /wiki：收到服务器的指令表后把 /wiki 加进去（聊天栏能补全），玩家发出 /wiki 时在本地处理、不发给服务器。
 */
@Mixin(ClientPacketListener.class)
public abstract class ClientPacketListenerMixin {
    @Inject(method = "handleLogin", at = @At("TAIL"))
    private void arqiucore$onLogin(ClientboundLoginPacket packet, CallbackInfo ci) {
        ArqiuCoreClient.onJoin();
    }

    @Inject(method = "handleCommands", at = @At("TAIL"), require = 0)
    private void arqiucore$addWikiCommand(ClientboundCommandsPacket packet, CallbackInfo ci) {
        ArqiuCoreClient.addWikiCommand(((ClientPacketListener) (Object) this).getCommands());
    }

    @Inject(method = "sendCommand", at = @At("HEAD"), cancellable = true, require = 0)
    private void arqiucore$runWikiCommand(String command, CallbackInfo ci) {
        if (ArqiuCoreClient.runWikiCommand(command)) {
            ci.cancel();
        }
    }
}
