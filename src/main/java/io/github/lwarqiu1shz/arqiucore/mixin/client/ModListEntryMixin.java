package io.github.lwarqiu1shz.arqiucore.mixin.client;

import io.github.lwarqiu1shz.arqiucore.ModListNames;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import net.neoforged.neoforgespi.language.IModInfo;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/** 旧版模组列表：左侧每一行的名称（以及旁白朗读）用翻译名。对所有模组生效。 */
@Mixin(targets = "net.neoforged.neoforge.client.gui.widget.ModListWidget$ModEntry")
public abstract class ModListEntryMixin {
    @WrapOperation(method = "*", require = 0,
            at = @At(value = "INVOKE", target = "Lnet/neoforged/neoforgespi/language/IModInfo;getDisplayName()Ljava/lang/String;"))
    private String arqiucore$translatedName(IModInfo info, Operation<String> original) {
        return ModListNames.displayName(info.getModId(), original.call(info));
    }
}
