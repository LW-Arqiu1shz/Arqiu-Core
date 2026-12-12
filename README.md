# 阿秋模组核心 · Arqiu Core

> 本分支 / This branch: **1.21.1NeoForge**

[中文](#中文) · [English](#english)

> Author / 作者：**Arqiu-owo** · Code: `LGPL-3.0-only` · Assets: `CC-BY-NC-SA-4.0` — see [LICENSE.md](LICENSE.md)

---

## 中文

阿秋的模组共用的前置库。它已经以 jar-in-jar 的方式**内嵌进阿秋的每个模组**，玩家**不用单独安装**；
同时装了好几个阿秋的模组时，加载器只会加载版本最新的那一份核心。

### 功能

- **更新提醒**：进入世界时，如果你装的阿秋的模组有新版本，聊天栏会提示「你的模组有新版本啦！」，并列出模组名和「[前往更新]」链接。
  - 鼠标放在模组名上，可以看到「旧版本 → 新版本」和最近几个版本的更新内容。
  - 版本列表放在 <https://lw-arqiu1shz.github.io/mod-updates.json>（国内会自动改用 jsDelivr 镜像）。联网在后台进行，不卡游戏；连不上时只提示一句「由于网络问题，更新检查无法正常进行」。
  - 每次启动游戏只提示一次；专用服务端不发消息，只写日志。
  - 只检查作者写了 `Arqiu-owo` 的模组，不会误报别人的模组。
  - 不想要提醒（比如整合包）：在 `config/arqiucore.properties` 里写 `enabled=false`。
- **模组列表双语名称**（NeoForge / Forge）：模组列表里的名称跟随游戏语言，并按翻译后的名称排序；搜索时中文名和英文原名都能搜到。
  1.20.1 Forge 还会翻译模组简介。Fabric 版不需要（Mod Menu 本来就支持）。
- **Wiki**（1.1.0 起）：游戏里输入 `/wiki 模组英文名`（按 Tab 补全），聊天栏里可以选择打开在线 Wiki 或本地 Wiki。
  联网启动游戏时会把 Wiki 缓存到 `.minecraft/ArqiuWikis`，没网也能看。

### 支持的版本

| 分支 | Minecraft | 加载器 |
|---|---|---|
| [`1.20.1Forge`](../../tree/1.20.1Forge) | 1.20.1 | Forge 47+ |
| [`1.21.1NeoForge`](../../tree/1.21.1NeoForge) | 1.21.1 | NeoForge 21.1.1+ |
| [`26.1.2Fabric`](../../tree/26.1.2Fabric) | 26.1.2 | Fabric Loader 0.19.3+ |
| [`26.1.2NeoForge`](../../tree/26.1.2NeoForge) | 26.1.2 | NeoForge 26.1.2.103+ |
| [`26.2Fabric`](../../tree/26.2Fabric) | 26.2 | Fabric Loader 0.19.3+ |
| [`26.2NeoForge`](../../tree/26.2NeoForge) | 26.2 | NeoForge 26.2.0.95+ |
| [`26.3Fabric`](../../tree/26.3Fabric) | 26.3 | Fabric Loader 0.19.3+ |
| [`26.3NeoForge`](../../tree/26.3NeoForge) | 26.3 | NeoForge 26.3.0.51-beta+ |

每个版本是仓库里的一个**分支**（`26.1.2NeoForge` 是默认分支），分支根目录就是 Gradle 工程，更新记录见 [CHANGELOG.md](CHANGELOG.md)。

### 给模组作者：怎么内嵌

Maven 坐标是 `io.github.lwarqiu1shz:arqiucore`。把对应版本的 jar 放进你模组的 `compile-libs/`，然后：

```groovy
repositories { flatDir { dirs 'compile-libs' } }
dependencies {
    // NeoForge（ModDevGradle）
    jarJar(implementation('io.github.lwarqiu1shz:arqiucore')) {
        version { strictly '[1.0.0,2.0.0)'; prefer '1.0.0+26.1.2NeoForge' }
    }
    // Fabric（Loom）
    // include(implementation('io.github.lwarqiu1shz:arqiucore:1.0.0+26.1.2Fabric'))
}
```

### 自己编译

需要对应的 JDK（1.20.1 / 1.21.1 用 JDK 21，26.x 用 JDK 25）。切换到想要的版本分支，在根目录运行 `gradle build`（需要 **Gradle 9.7+**，仓库里没有附带 Gradle Wrapper）；
`1.20.1Forge` 分支自带 Wrapper，用 `gradlew build`。jar 会生成在 `build/libs/` 里。

---

## English

A shared library used by all of Arqiu's mods. It is **bundled inside each of Arqiu's mods** via jar-in-jar, so players
**do not need to install it separately**; when several of Arqiu's mods are installed, the loader loads only the newest copy.

### Features

- **Update notice**: when you join a world and one of Arqiu's mods you have installed has a newer version, the chat shows
  "New versions of your mods are out!", listing each mod with a "[Update]" link.
  - Hover a mod name to see "old → new version" and the changes of the latest few versions.
  - The version list lives at <https://lw-arqiu1shz.github.io/mod-updates.json> (a jsDelivr mirror is used as a fallback). The check runs in the background and never stalls the game; if the site can't be reached you only get a one-line notice.
  - Shown once per game launch; dedicated servers only write to the log.
  - Only mods whose authors include `Arqiu-owo` are checked, so other people's mods are never flagged.
  - To turn it off (e.g. in a modpack): set `enabled=false` in `config/arqiucore.properties`.
- **Translated mod list names** (NeoForge / Forge): mod names in the mod list follow the game language and are sorted by
  the translated name; searching matches both the translated and the original English name.
  On 1.20.1 Forge the mod description is translated as well. Not needed on Fabric (Mod Menu already does this).
- **Wiki** (since 1.1.0): type `/wiki <mod name>` in chat (Tab completes it) and pick the online or the local wiki.
  Wikis are saved to `.minecraft/ArqiuWikis` when the game starts online, so they work offline too.

### Supported versions

| Branch | Minecraft | Loader |
|---|---|---|
| [`1.20.1Forge`](../../tree/1.20.1Forge) | 1.20.1 | Forge 47+ |
| [`1.21.1NeoForge`](../../tree/1.21.1NeoForge) | 1.21.1 | NeoForge 21.1.1+ |
| [`26.1.2Fabric`](../../tree/26.1.2Fabric) | 26.1.2 | Fabric Loader 0.19.3+ |
| [`26.1.2NeoForge`](../../tree/26.1.2NeoForge) | 26.1.2 | NeoForge 26.1.2.103+ |
| [`26.2Fabric`](../../tree/26.2Fabric) | 26.2 | Fabric Loader 0.19.3+ |
| [`26.2NeoForge`](../../tree/26.2NeoForge) | 26.2 | NeoForge 26.2.0.95+ |
| [`26.3Fabric`](../../tree/26.3Fabric) | 26.3 | Fabric Loader 0.19.3+ |
| [`26.3NeoForge`](../../tree/26.3NeoForge) | 26.3 | NeoForge 26.3.0.51-beta+ |

Each version is a **branch** of this repository (`26.1.2NeoForge` is the default branch); the branch root is the Gradle project.
See [CHANGELOG.md](CHANGELOG.md) for the changelog.

### For mod authors: bundling it

The Maven coordinates are `io.github.lwarqiu1shz:arqiucore`. Put the matching jar in your mod's `compile-libs/` and use
the Gradle snippet shown in the Chinese section above (`jarJar` on NeoForge, `include` on Fabric).

### Building

Use the matching JDK (JDK 21 for 1.20.1 / 1.21.1, JDK 25 for 26.x). Check out the branch you want and run `gradle build`
in its root (requires **Gradle 9.7+**; no Gradle Wrapper is included). The `1.20.1Forge` branch ships a Wrapper — use
`gradlew build`. The jar is written to `build/libs/`.

---

## 贡献者 / Contributors

- **Arqiu-owo** — 设计、调试 / Design and testing
- **Claude**（Anthropic）— 程序、项目管理 / Programming and project management

## License / 许可证

- Code / 代码：[GNU LGPL v3.0](COPYING.LESSER)（with [GPL v3.0](COPYING)）
- Assets (images) / 素材（图片）：[CC BY-NC-SA 4.0](https://creativecommons.org/licenses/by-nc-sa/4.0/)

Details / 详情：[LICENSE.md](LICENSE.md)
