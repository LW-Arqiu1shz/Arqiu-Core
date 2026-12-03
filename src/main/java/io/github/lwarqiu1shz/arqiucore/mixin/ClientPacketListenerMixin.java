package io.github.lwarqiu1shz.arqiucore.mixin;

import io.github.lwarqiu1shz.arqiucore.ArqiuCoreClient;
import net.minecraft.client.multiplayer.ClientPacketListener;
import net.minecraft.network.protocol.game.ClientboundLoginPacket;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** 进入世界（收到登录包、本地玩家已创建）时通知 {@link ArqiuCoreClient}。不依赖 Fabric API。 */
@Mixin(ClientPacketListener.class)
public abstract class ClientPacketListenerMixin {
    @Inject(method = "handleLogin", at = @At("TAIL"))
    private void arqiucore$onLogin(ClientboundLoginPacket packet, CallbackInfo ci) {
        ArqiuCoreClient.onJoin();
    }
}
