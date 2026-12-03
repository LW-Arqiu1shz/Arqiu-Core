package io.github.lwarqiu1shz.arqiucore;

import com.mojang.logging.LogUtils;
import io.github.lwarqiu1shz.arqiucore.core.Settings;
import io.github.lwarqiu1shz.arqiucore.core.UpdateCheck;
import java.util.LinkedHashMap;
import java.util.Map;
import net.neoforged.fml.ModList;
import net.neoforged.fml.common.Mod;
import net.neoforged.fml.loading.FMLPaths;
import net.neoforged.neoforgespi.language.IModInfo;
import org.slf4j.Logger;

/**
 * 阿秋模组核心：阿秋的模组共用的功能（更新提醒、模组列表双语名称…），内嵌在阿秋的每个模组里（jar-in-jar，多个模组都带着时 NeoForge 只加载最新的一份）。
 *
 * <p>启动时在后台下载一次版本列表，和本机装着的模组比对。客户端在进入世界时把结果发到聊天栏
 * （{@link ArqiuCoreClient}）；专用服务端只写进日志。</p>
 */
@Mod(ArqiuCore.MOD_ID)
public final class ArqiuCore {
    public static final String MOD_ID = "arqiucore";
    public static final Logger LOG = LogUtils.getLogger();

    public ArqiuCore() {
        if (!Settings.enabled(FMLPaths.CONFIGDIR.get(), LOG)) {
            LOG.info("[Arqiu Core] Turned off in config/{}", Settings.FILE_NAME);
            return;
        }
        String mcVersion = ModList.get().getModContainerById("minecraft")
                .map(c -> c.getModInfo().getVersion().toString()).orElse("");
        UpdateCheck.start(installedMods(), mcVersion, "neoforge", LOG);
    }

    /**
     * 本机装着的模组。内嵌在别的模组里的不算（比如合集里的单个模组）：玩家没法单独更新它们，
     * 要提醒也该提醒外面那个模组。作者里没写 Arqiu-owo 的也不算（见 UpdateCheck.isArqiuMod）。
     */
    private static Map<String, String> installedMods() {
        Map<String, String> mods = new LinkedHashMap<>();
        for (IModInfo info : ModList.get().getMods()) {
            try {
                if (info.getOwningFile().getFile().getDiscoveryAttributes().parent() != null) {
                    continue;
                }
            } catch (RuntimeException e) {
                // 拿不到来源信息时照常检查
            }
            Object authors = info.getConfig().getConfigElement("authors").orElse(null);
            if (!UpdateCheck.isArqiuMod(authors == null ? null : authors.toString())) {
                continue;
            }
            mods.put(info.getModId(), info.getVersion().toString());
        }
        return mods;
    }
}
