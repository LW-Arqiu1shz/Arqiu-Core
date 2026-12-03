package io.github.lwarqiu1shz.arqiucore.mixin.client;

import io.github.lwarqiu1shz.arqiucore.ModListNames;
import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import net.minecraft.network.chat.Component;
import org.spongepowered.asm.mixin.Pseudo;
import net.neoforged.neoforge.client.gui.modlist.ModDisplayInfo;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/**
 * 新版模组列表：默认的模组信息只显示 mods.toml 里写死的英文名，这里换成当前语言的翻译名。
 * 对所有没有自己注册 ModDisplayInfo 的模组生效。
 *
 * <p>{@code @Pseudo}：老的 26.1.2 NeoForge 没有新版列表，Mixin 会直接跳过。</p>
 */
@Pseudo
@Mixin(targets = "net.neoforged.neoforge.client.gui.modlist.DefaultModDisplayInfo")
public abstract class ModDisplayNameMixin {
    @ModifyReturnValue(method = "displayName", at = @At("RETURN"), require = 0)
    private Component arqiucore$translatedName(Component original) {
        String name = ModListNames.translated(((ModDisplayInfo) (Object) this).id());
        return name == null ? original : Component.literal(name);
    }
}
