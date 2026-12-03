package io.github.lwarqiu1shz.arqiucore.mixin.client;

import io.github.lwarqiu1shz.arqiucore.ModListNames;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import net.minecraft.network.chat.Component;
import net.neoforged.fml.ModList;
import net.neoforged.neoforge.client.gui.modlist.ModDisplayInfo;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;

/** 新版模组列表的搜索过滤：同时匹配翻译名与原名（中文界面下搜英文名也能找到）。对所有模组生效。 */
@Pseudo
@Mixin(targets = "net.neoforged.neoforge.client.gui.modlist.ModListScreen")
public abstract class ModListSearchMixin {
    /** require = 0：别的 NeoForge 小版本 lambda 编号可能不同，挂不上时只少掉「双名搜索」，不会让游戏启动失败。 */
    @WrapOperation(method = "lambda$updateModsList$0", require = 0,
            at = @At(value = "INVOKE", target = "Lnet/neoforged/neoforge/client/gui/modlist/ModDisplayInfo;displayName()Lnet/minecraft/network/chat/Component;"))
    private static Component arqiucore$searchBothNames(ModDisplayInfo info, Operation<Component> original) {
        Component shown = original.call(info);
        String raw = ModList.get().getModContainerById(info.id())
                .map(container -> container.getModInfo().getDisplayName()).orElse("");
        String text = ModListNames.searchText(info.id(), shown.getString(), raw);
        return text.equals(shown.getString()) ? shown : Component.literal(text);
    }
}
