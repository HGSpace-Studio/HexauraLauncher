# Hexaura Launcher · 小蟹启动器

<p align="center">
  <img src="docs/images/hexaura-logo.svg" width="128" alt="Hexaura Launcher"/>
</p>

**Hexaura Launcher（小蟹启动器）** 是 **HGSpace Studio MC 部门**基于 Amethyst-Android 打造的 Minecraft Java 版 Android 启动器。保留 Amethyst / Pojav 的 Java 运行时与渲染器能力，按 ZL2Plus 的操作习惯重做竖屏界面、账户中心、下载中心、设置中心、内置文件管理器与截屏视频库；全部图标自主绘制，默认提供暗夜暖阳主题。

> 本应用与 Microsoft、Mojang Studios 没有任何关联。Minecraft 是 Microsoft 的商标。请使用正版账号游玩。

![Hexaura Launcher 主界面](docs/images/home.png)

## 最新版本 · 2.8.0

- 主界面新增「游玩时长贴纸」：每次打开应用都会展示按时段变化的问候语（早上好 / 中午好 / 下午好 / 晚上好）+ 用户名，以及累计 / 今日游玩时长与启动次数，点击可进入统计。
- 修复顶栏主页按钮返回、下载中心按 ID 搜索重复追加、存档 zip 导出、文件管理器刷新、截屏视频页选中态与高清查看、账户操作按钮可见性等体验问题。
- 全新「关于小蟹启动器」页与统一自绘线性图标；继续保留全部旧版设置界面已移除的新版设置中心。
- 每个版本同时编译 ARMv8 / ARMv7 / x86_64 三个 CPU 架构独立包与通用包；自动更新会检测本机 CPU 架构并获取对应架构的安装包；全部安装包启用 v1 / v2 / v3 签名，适配 OriginOS 7 等更严格的安装校验。
- 每个版本单独一份更新说明：见 [版本归档](docs/releases/README.md) 与 [项目总览](docs/OVERVIEW.md)。

## 下载

- 最新版本：**Hexaura Launcher 2.8.0**
- 通用包：`HexauraLauncher-2.8.0.apk`（363,256,706 字节，约 346 MB，Android 7.0+，含 ARMv7 / ARMv8 / x86_64）
- SHA-256：`c5556242876f5e9d1e76104529868358786c60c0c2b056fe90f2bea214768908`
- 三架构独立包：`HexauraLauncher-arm64-v8a-2.8.0.apk`（316 MB）/ `HexauraLauncher-armeabi-v7a-2.8.0.apk`（312 MB）/ `HexauraLauncher-x86_64-2.8.0.apk`（315 MB）
- GitHub Release：[v2.8.0](https://github.com/HGSpace-Studio/HexauraLauncher/releases/tag/v2.8.0)（自动更新会检测本机 CPU 架构并获取对应包）
- 所有版本：[Releases](https://github.com/HGSpace-Studio/HexauraLauncher/releases) · [版本索引](docs/releases/README.md)

首次启动会依次请求通知权限与「所有文件访问权限」。建议在 Wi-Fi 下首次进入游戏（需要下载 Minecraft 26.4.1 与 Fabric 基础文件）。

## 核心功能

- **主界面与体验**：角色卡片内置可拖动旋转的 **3D 玩家皮肤模型**（经典 / Alex 纤细手臂 + 外层皮肤，按用户名从 SkinsRestorer 镜像拉取并缓存）；带胶带装饰的游戏时长贴纸（时段问候语 + 用户名 + 仅统计游戏内前台时长 / 今日时长 / 启动次数）；图片 / 视频背景；暗夜暖阳等 5 套主题与自定义主题色。
- **版本管理（ZL2Plus 风格）**：全新版本管理、编辑配置、新建配置与游戏版本选择页面，支持原版 / Fabric / Quilt / Forge / NeoForge / OptiFine 配置创建与导入整合包，不再出现旧版 Pojav 风格配置界面。
- **ZL2Plus 风格竖屏 UI**：左侧分类栏 + 卡片式设置中心、账户中心、下载中心；内置文件管理器与文本编辑器；截屏与录制模组视频汇总库；游玩时长统计（今日 / 上次 / 按版本）。
- **账户与下载**：Microsoft / 离线 / Ely.by / 添加验证服务器（authlib-injector）；账户导入导出、彩色名称、彩虹用户名；Microsoft 正版账户可通过 Mojang 官方接口读取并装备账户拥有的全部官方披风；Modrinth 模组 / 资源包 / 光影 / 整合包搜索筛选分页、按 ID 查询、整合包导入与存档管理。
- **控制与渲染**：8 个 44dp 紧凑默认基岩键位、浮窗标准全键盘、FCL / ZL2 键位导入、触控 / 鼠标 / 陀螺仪 / 手柄设置；MobileGlues、Zink、系统 GLES、ANGLE 渲染器与 MobileGlues 高级渲染设置。
- **Java 与更新**：内置 arm64 JRE，支持下载 / 导入 / 管理外部运行时；GitHub 发行版自动检查（多镜像回退、APK 包名 / 版本 / 签名校验）。
- **三架构通用包**：`armeabi-v7a` + `arm64-v8a` + `x86_64`。

完整功能说明、版本线与架构说明见 [docs/OVERVIEW.md](docs/OVERVIEW.md)。

## 宣传片

- `docs/promo/HexauraLauncher-1.7.3-Showcase.mp4`（全功能展示，1080p30，66.6 秒）
- 封面：`docs/promo/HexauraLauncher-1.7.3-Cover.jpg`
- 配乐：Max Oazo, Moonessa —《Once Upon A Time (House Mix)》
- 旧版：`docs/promo/HexauraLauncher-1.4.1-Promo.mp4`、`docs/promo/HexauraLauncher-1.3.0-Promo.mp4`

## 文档

- [项目总览](docs/OVERVIEW.md)
- [版本归档（每版本单独一份）](docs/releases/README.md)
- [架构说明](docs/ARCHITECTURE.md)
- [构建指南](docs/BUILD.md)
- [键位兼容](docs/CONTROLS.md)
- [主题与外观](docs/THEMES.md)
- [致谢与许可](docs/CREDITS.md)

## 构建

```bash
JAVA_HOME=/usr/lib/jvm/java-21-openjdk \
HLAUNCHER_STORE_PASSWORD=*** HLAUNCHER_KEY_PASSWORD=*** \
./gradlew --no-daemon :app_pojavlauncher:assembleRelease
```

产物：`app_pojavlauncher/build/outputs/apk/release/app_pojavlauncher-release.apk`。详见 [docs/BUILD.md](docs/BUILD.md)。

## 许可

本项目基于 Amethyst-Android（LGPL-3.0）修改，遵循 **LGPL-3.0**；详见 `LICENSE` 与 [docs/CREDITS.md](docs/CREDITS.md)。
