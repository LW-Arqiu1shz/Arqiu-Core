package io.github.lwarqiu1shz.arqiucore.mixin.client;

import io.github.lwarqiu1shz.arqiucore.ModListNames;
import net.minecraftforge.forgespi.language.IModInfo;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

/** 模组列表按名称排序时也用翻译名（低优先级的原因见 ModListEntryMixin）。 */
@Mixin(targets = "net.minecraftforge.client.gui.ModListScreen$SortType", priority = 500, remap = false)
public abstract class ModListSortMixin {
    @Redirect(method = "compare(Lnet/minecraftforge/forgespi/language/IModInfo;Lnet/minecraftforge/forgespi/language/IModInfo;)I", require = 0,
            at = @At(value = "INVOKE", target = "Lnet/minecraftforge/forgespi/language/IModInfo;getDisplayName()Ljava/lang/String;"))
    private String arqiucore$translatedName(IModInfo info) {
        return ModListNames.displayName(info.getModId(), info.getDisplayName());
    }
}
