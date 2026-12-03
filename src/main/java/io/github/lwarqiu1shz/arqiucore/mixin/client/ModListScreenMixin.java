package io.github.lwarqiu1shz.arqiucore.mixin.client;

import io.github.lwarqiu1shz.arqiucore.ModListNames;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import net.neoforged.neoforge.client.gui.ModListScreen;
import net.neoforged.neoforgespi.language.IModInfo;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/** 旧版模组列表界面：右侧标题、列表宽度用翻译名；搜索同时匹配翻译名与原名。对所有模组生效。 */
@Mixin(ModListScreen.class)
public abstract class ModListScreenMixin {
    @WrapOperation(method = {"init", "updateCache"}, require = 0,
            at = @At(value = "INVOKE", target = "Lnet/neoforged/neoforgespi/language/IModInfo;getDisplayName()Ljava/lang/String;"))
    private String arqiucore$translatedName(IModInfo info, Operation<String> original) {
        return ModListNames.displayName(info.getModId(), original.call(info));
    }

    /** reloadMods 里的搜索过滤 lambda。require = 0：别的 NeoForge 小版本 lambda 编号可能不同，挂不上时只少掉「双名搜索」。 */
    @WrapOperation(method = "lambda$reloadMods$10", require = 0,
            at = @At(value = "INVOKE", target = "Lnet/neoforged/neoforgespi/language/IModInfo;getDisplayName()Ljava/lang/String;"))
    private String arqiucore$searchBothNames(IModInfo info, Operation<String> original) {
        return ModListNames.searchText(info.getModId(), original.call(info), info.getDisplayName());
    }
}
