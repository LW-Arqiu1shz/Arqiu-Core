package io.github.lwarqiu1shz.arqiucore.mixin.client;

import io.github.lwarqiu1shz.arqiucore.ModListNames;
import net.minecraftforge.forgespi.language.IModInfo;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

/**
 * 模组列表左侧每一行的名称（以及旁白朗读）用翻译名。对所有模组生效。
 *
 * <p>Forge 1.20.1 没有自带 MixinExtras，只能用 @Redirect，而同一处调用只能有一个 @Redirect。
 * 所以这里优先级设低（500）、require = 0：别的模组（比如旧版的这长矛有力气）也改这里时，让它接管，
 * 本模组安静地让开，不会让游戏启动失败。</p>
 */
@Mixin(targets = "net.minecraftforge.client.gui.widget.ModListWidget$ModEntry", priority = 500, remap = false)
public abstract class ModListEntryMixin {
    @Redirect(method = "*", require = 0,
            at = @At(value = "INVOKE", target = "Lnet/minecraftforge/forgespi/language/IModInfo;getDisplayName()Ljava/lang/String;"))
    private String arqiucore$translatedName(IModInfo info) {
        return ModListNames.displayName(info.getModId(), info.getDisplayName());
    }
}
