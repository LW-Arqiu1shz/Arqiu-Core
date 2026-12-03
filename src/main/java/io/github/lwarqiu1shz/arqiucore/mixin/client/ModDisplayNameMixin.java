package io.github.lwarqiu1shz.arqiucore.mixin.client;

import io.github.lwarqiu1shz.arqiucore.ModListNames;
import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import net.minecraft.network.chat.Component;
import net.neoforged.neoforge.client.gui.modlist.DefaultModDisplayInfo;
import net.neoforged.neoforge.client.gui.modlist.ModDisplayInfo;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/**
 * 新版模组列表：默认的模组信息只显示 mods.toml 里写死的英文名，这里换成当前语言的翻译名。
 * 对所有没有自己注册 ModDisplayInfo 的模组生效。
 */
@Mixin(DefaultModDisplayInfo.class)
public abstract class ModDisplayNameMixin {
    @ModifyReturnValue(method = "displayName", at = @At("RETURN"), require = 0)
    private Component arqiucore$translatedName(Component original) {
        String name = ModListNames.translated(((ModDisplayInfo) (Object) this).id());
        return name == null ? original : Component.literal(name);
    }
}
