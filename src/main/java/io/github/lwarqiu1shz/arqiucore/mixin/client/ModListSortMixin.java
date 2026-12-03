package io.github.lwarqiu1shz.arqiucore.mixin.client;

import io.github.lwarqiu1shz.arqiucore.ModListNames;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import net.neoforged.neoforgespi.language.IModInfo;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/** 旧版模组列表按名称排序时也用翻译名，位置和显示的名字一致。 */
@Mixin(targets = "net.neoforged.neoforge.client.gui.ModListScreen$SortType")
public abstract class ModListSortMixin {
    @WrapOperation(method = "compare", require = 0,
            at = @At(value = "INVOKE", target = "Lnet/neoforged/neoforgespi/language/IModInfo;getDisplayName()Ljava/lang/String;"))
    private String arqiucore$translatedName(IModInfo info, Operation<String> original) {
        return ModListNames.displayName(info.getModId(), original.call(info));
    }
}
