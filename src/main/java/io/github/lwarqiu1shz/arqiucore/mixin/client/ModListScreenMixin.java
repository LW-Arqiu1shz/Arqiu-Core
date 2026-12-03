package io.github.lwarqiu1shz.arqiucore.mixin.client;

import io.github.lwarqiu1shz.arqiucore.ModListNames;
import net.minecraftforge.client.gui.ModListScreen;
import net.minecraftforge.forgespi.language.IModInfo;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

/** 模组列表界面：名称、简介用翻译；搜索同时匹配翻译名与原名。对所有模组生效（低优先级的原因见 ModListEntryMixin）。 */
@Mixin(value = ModListScreen.class, priority = 500, remap = false)
public abstract class ModListScreenMixin {
    @Redirect(method = {"init", "updateCache"}, require = 0,
            at = @At(value = "INVOKE", target = "Lnet/minecraftforge/forgespi/language/IModInfo;getDisplayName()Ljava/lang/String;"))
    private String arqiucore$translatedName(IModInfo info) {
        return ModListNames.displayName(info.getModId(), info.getDisplayName());
    }

    /** Forge 1.20.1 不翻译模组简介，这里补上。 */
    @Redirect(method = "updateCache", require = 0,
            at = @At(value = "INVOKE", target = "Lnet/minecraftforge/forgespi/language/IModInfo;getDescription()Ljava/lang/String;"))
    private String arqiucore$translatedDescription(IModInfo info) {
        return ModListNames.description(info.getModId(), info.getDescription());
    }

    /** reloadMods 里的搜索过滤 lambda。 */
    @Redirect(method = "lambda$reloadMods$10", require = 0,
            at = @At(value = "INVOKE", target = "Lnet/minecraftforge/forgespi/language/IModInfo;getDisplayName()Ljava/lang/String;"))
    private String arqiucore$searchBothNames(IModInfo info) {
        String raw = info.getDisplayName();
        return ModListNames.searchText(info.getModId(), ModListNames.displayName(info.getModId(), raw), raw);
    }
}
