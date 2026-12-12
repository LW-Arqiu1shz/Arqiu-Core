package io.github.lwarqiu1shz.arqiucore;

import com.mojang.logging.LogUtils;
import io.github.lwarqiu1shz.arqiucore.core.Settings;
import io.github.lwarqiu1shz.arqiucore.core.UpdateCheck;
import io.github.lwarqiu1shz.arqiucore.core.WikiCache;
import java.util.LinkedHashMap;
import java.util.Map;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.ModInitializer;
import net.fabricmc.loader.api.FabricLoader;
import net.fabricmc.loader.api.ModContainer;
import org.slf4j.Logger;

/**
 * 阿秋模组核心：阿秋的模组共用的功能（更新提醒、模组列表双语名称…），内嵌在阿秋的每个模组里（jar-in-jar，多个模组都带着时 Fabric 只加载最新的一份）。
 *
 * <p>启动时在后台下载一次版本列表，和本机装着的模组比对。客户端在进入世界时把结果发到聊天栏
 * （{@link ArqiuCoreClient}）；专用服务端只写进日志。</p>
 */
public final class ArqiuCore implements ModInitializer {
    public static final String MOD_ID = "arqiucore";
    public static final Logger LOG = LogUtils.getLogger();

    @Override
    public void onInitialize() {
        FabricLoader loader = FabricLoader.getInstance();
        boolean enabled = Settings.enabled(loader.getConfigDir(), LOG);
        if (loader.getEnvironmentType() == EnvType.CLIENT) {
            // 缓存 WIKI（客户端指令 /wiki 见 ClientPacketListenerMixin）
            WikiCache.start(loader.getGameDir(), enabled, LOG);
        }
        if (!enabled) {
            LOG.info("[Arqiu Core] Turned off in config/{}", Settings.FILE_NAME);
            return;
        }
        String mcVersion = loader.getModContainer("minecraft")
                .map(c -> c.getMetadata().getVersion().getFriendlyString()).orElse("");
        UpdateCheck.start(installedMods(loader), mcVersion, "fabric", LOG);
    }

    /**
     * 本机装着的模组。内嵌在别的模组里的不算（比如合集里的单个模组）：玩家没法单独更新它们，
     * 要提醒也该提醒外面那个模组。作者里没写 Arqiu-owo 的也不算（见 UpdateCheck.isArqiuMod）。
     */
    private static Map<String, String> installedMods(FabricLoader loader) {
        Map<String, String> mods = new LinkedHashMap<>();
        for (ModContainer mod : loader.getAllMods()) {
            if (mod.getContainingMod().isPresent()) {
                continue;
            }
            StringBuilder authors = new StringBuilder();
            mod.getMetadata().getAuthors().forEach(p -> authors.append(p.getName()).append(';'));
            if (!UpdateCheck.isArqiuMod(authors.toString())) {
                continue;
            }
            mods.put(mod.getMetadata().getId(), mod.getMetadata().getVersion().getFriendlyString());
        }
        return mods;
    }
}
