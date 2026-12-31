# Hexaura Launcher 架构说明

## 基础

- 上游：Amethyst-Android / PojavLauncher / Boardwalk 的 Android 启动器实现，保留其 Java 运行时、LWJGL、GLFW keycode、控制布局编辑器、资源下载与账户系统。
- 包名继续使用 `studio.hgspace.hlauncher`，便于从 H Launcher 1.x 覆盖升级；英文名 **Hexaura Launcher**，中文名 **小蟹启动器**。
- 最低 API 21，targetSdk 34，compileSdk 37；Java 源码兼容级别 8，构建 JDK 21+，Purpur/Pojav 组件由 Gradle 管理。

## 核心模块

| 模块 | 位置 | 责任 |
| --- | --- | --- |
| 启动入口 | `LauncherActivity`、`TestStorageActivity` | 权限引导、竖屏锁定、图标与主题刷新、内置整合包引导 |
| 主界面 | `fragments/MainMenuFragment` + `layout/fragment_launcher.xml` | 快速加入哈蟹岛、存档列表、资源中心、更多功能、版本与启动 |
| 主题与外观 | `HgsThemeManager` | 五套主题配色、圆角/描边、自定义背景、鼠标指针、免责声明文案 |
| 服务器状态 | `HgsServerPing` | Minecraft Server List Ping；解析 `_minecraft._tcp` SRV、读取在线人数与延迟 |
| 资源中心 | `fragments/SearchModFragment`、`ModrinthApi`、`ModItemAdapter` | Modrinth 四类项目检索、版本筛选、按类型安装 |
| 控制兼容 | `customcontrols/HgsControlConverter`、`LayoutConverter`、`ImportControlActivity` | 将 FCL（`viewGroups`）和 ZL2（`layers`）布局 JSON 转为 v8 控制布局 |
| 内置包引导 | `HgsBootstrap` | 首次启动复制 APK 内 `xiaoxie-1.0.mrpack` 并导入、选择当前整合包 |
| 登录修复 | `MicrosoftLoginFragment`、`mcAccountSpinner` | OAuth `redirect_uri`、WebView 回调双检测、登录完成立即刷新账户栏 |
| 原生库修复 | `tasks/MinecraftDownloader`、`NativesExtractor` | JNA `-mojang` 后缀剥离、阿里云 Maven AAR、缺失原生库回退 |
| 品牌资源 | `branding/`、`res/mipmap-*`、`res/drawable-nodpi` | 像素小蟹 Logo、暖色图标集、默认背景与启动图标 |

## 关键流程

### 主界面

1. `TestStorageActivity` 检查存储 → 初始化首选项与组件解包。
2. `LauncherActivity` 启动 `MainMenuFragment`；`HgsBootstrap` 首次导入内置整合包。
3. `MainMenuFragment` 读取选定整合包目录的 `servers.dat`（仅公开服 `land.hgspace.work`）与 `saves/*/level.dat`。
4. `HgsServerPing.fetch` 在后台线程完成 SRV 查询 + TCP status 握手；结果回到主线程更新「快速加入哈蟹岛」摘要。
5. 点击卡片调用 `LauncherActivity.requestQuickPlay(null, host)` → `Tools.launchMinecraft` 附加 `--quickPlayMultiplayer`。

### 资源中心

- `SearchModFragment` 通过 `hgs_resource_center` 参数进入资源中心模式；分类标签取值 `mod` / `resourcepack` / `shader` / `modpack`。
- `ModrinthApi.searchMod` 使用 facets：`project_type:<type>` + `versions:<mc>`；模组额外限定 `categories:fabric`。
- `ModrinthApi.getModDetails` 对模组过滤 Fabric 与目标版本；资源包/光影按目标版本过滤；整合包保留全部版本。
- 安装：整合包走 `ModpackInstaller`；其他项目由 `installModFile` 按类型写入 `mods` / `resourcepacks` / `shaderpacks`。

### FCL / ZL2 键位转换

`HgsControlConverter.convertIfNeeded` 检测格式并返回 v8 `CustomControls`：

- 按钮：名称、位置、尺寸、颜色/描边/圆角、键码（GLFW 反射映射 / FCL 整数表）、鼠标按键、滚轮、输入法、菜单、开关、装饰文本。
- 摇杆：FCL `directionList` 与 ZL2 `joystickButtons` 转为 `ControlJoystickData`（方向键为 WASD）。
- 限制：不保留隐藏图层/跨层切换；FCL 复杂事件与 ZL2 文本输入事件只做近似。

### 主题与外观

- `HgsThemeManager.THEMES` 内置五套配色（crab/ocean/sunset/mint/midnight）；默认 `crab` 暗夜暖阳（深炭黑底 + 低亮暖金）。
- `applyMainMenu` 对卡片、文字、按钮、图标、底部栏和背景进行运行时着色，不依赖重建 Activity。
- 自定义背景保存在应用私有 `files/hgs_background.img`，读取时按需下采样；恢复默认只需删除该文件。
- 鼠标指针由 `Touchpad` 通过 `HgsThemeManager.getMouseCursorDrawable` 读取，可选透明、像素小蟹、像素箭头。

### JNA 修复

Minecraft 26.4.1 的库元数据为 `net.java.dev.jna:jna:5.19.1-mojang`，但 Maven 中央仓库/阿里云仅提供 `jna-5.19.1.aar`。`scheduleNativeLibraryDownload` 去掉 `-mojang` 后缀并下载 `jna-5.19.1.aar`，通过 SHA1 校验；`NativesExtractor` 跳过缺失压缩包，并用 APK 内置 `libjnidispatch.so` 兜底。
