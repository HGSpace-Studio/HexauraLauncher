# Hexaura Launcher · 小蟹启动器

<p align="center">
  <img src="docs/images/hexaura-logo.svg" width="128" alt="Hexaura Launcher"/>
</p>

**Hexaura Launcher（小蟹启动器）** 是 **HGSpace Studio MC 部门**基于 Amethyst-Android 打造的 Minecraft Java 版 Android 启动器。它保留 Amethyst / Pojav 的 Java 运行时与渲染器能力，重写了面向手机玩家的主界面与资源中心，并把「像素颗粒 × 圆角克制」作为统一视觉语言。

> 本应用与 Microsoft、Mojang Studios 没有任何关联，也未获得其认可或赞助。Minecraft 是 Microsoft 的商标。

![Hexaura Launcher 主界面](docs/images/home.png)

## 1.3.0 亮点

- **暖阳沙丘主题**：深咖啡底、暖金主色、鼠尾草绿点缀；像素小蟹 + 六边形星环 Logo，全部界面图标为 16×16 像素风暖色重绘。
- **快速加入哈蟹岛**：主界面服务器卡片直接显示在线人数与延迟（支持 `_minecraft._tcp` SRV 解析），点击卡片直接启动游戏并加入服务器；无下拉箭头与多余列表。
- **快速加入存档**：折叠卡片列出存档，点击直接进入。
- **视觉与外观**：5 套预设主题、自定义启动器背景图片、默认像素星月海岛/暖色黄昏背景、游戏鼠标指针（透明 / 像素小蟹 / 像素箭头）。
- **资源中心**：Modrinth 模组 / 资源包 / 光影 / 整合包四分类，自动适配当前版本与 Fabric，下载到当前整合包对应目录。
- **键位兼容**：支持导入 Fold Craft Launcher（FCL）与 Zalith Launcher 2（ZL2）的控制布局 JSON，并自动转换为 Hexaura v8 布局。
- **更多渲染器**：MobileGlues、Kopper Zink、OpenGL ES（系统驱动）、ANGLE（系统 GLES），保留 MobileGlues 设置页。
- **正版与离线**：微软 OAuth 登录修复（回调、账户刷新）；离线账号可正常下载、登录与启动。
- **内置整合包**：`小蟹优化-1.0`（Minecraft 26.4.1 / Fabric 0.20.1，含 TouchController），随 APK 安装且不可删除；`servers.dat` 仅包含公开服 `哈蟹岛 / land.hgspace.work`。
- **Java 与修复**：内置 arm64 Java 8 / 17 / 21 / 25；修复 Minecraft 26.4.1 的 JNA `5.19.1-mojang` 原生库下载（改用 `jna-5.19.1.aar`，含阿里云镜像与内置 `libjnidispatch.so` 回退）；默认开启忽略刘海屏。

## 宣传片

- 视频：`docs/promo/HexauraLauncher-1.3.0-Promo.mp4`（1920×1080，30fps，约 38 秒）
- 在线观看 / 下载：[GitHub Release v1.3.0](https://github.com/HGSpace-Studio/HexauraLauncher/releases/tag/v1.3.0) · [备用直链](https://jihulab.com/happygray110/hgspace-mcpack/-/jobs/31219638/artifacts/raw/HexauraLauncher-1.3.0-Promo.mp4)（SHA-256 `7226fa95e337276704bac64987d376df9549a087f0b89cdd6e2ff1b6a62f2475`）
- 配乐：安雪璃、小敢、MACE —《准备出发！》（来自服主个人收藏）
- 制作方式：真实模拟器录屏 + 实机截图 + 暖色像素排版；无 AI 生成界面。

![Promo](docs/images/promo-thumb.png)

## 下载

- 最新版本：**Hexaura Launcher 1.3.0**
- APK 文件名：`HexauraLauncher-1.3.0.apk`（约 363 MB，arm64 推荐）
- SHA-256：`bc6c92c102b879fdbdbee5ce1f083c120abe390f535c079ef9203874449a68ea`
- GitHub Release：[v1.3.0 · Hexaura Launcher 1.3.0](https://github.com/HGSpace-Studio/HexauraLauncher/releases/tag/v1.3.0)（含 APK 与宣传片）
- APK 直链：[GitHub](https://github.com/HGSpace-Studio/HexauraLauncher/releases/download/v1.3.0/HexauraLauncher-1.3.0.apk) · [备用](https://jihulab.com/happygray110/hgspace-mcpack/-/jobs/31218834/artifacts/raw/HexauraLauncher-1.3.0.apk)

首次启动会依次请求通知权限与「所有文件访问权限」。建议在 Wi-Fi 下首次进入游戏（需要下载 Minecraft 26.4.1 与 Fabric 基础文件）。

## 功能说明

| 模块 | 说明 |
| --- | --- |
| 主界面 | 竖屏；暖色黄昏像素背景；快速加入哈蟹岛（实时人数/延迟，点击直进）；快速加入存档；资源中心；更多功能；底部版本选择、编辑、启动游戏 |
| 外观 | 设置 → 外观与主题：主题配色、自定义背景、恢复默认背景、游戏鼠标指针 |
| 资源中心 | 搜索 Modrinth 分类：模组 / 资源包 / 光影 / 整合包；版本自动按当前 MC 与 Fabric 过滤；模组写入 `mods/`，资源包写入 `resourcepacks/`，光影写入 `shaderpacks/` |
| 控制 | 默认游戏内只保留右上角 More 抽屉与自带设置按钮，鼠标指针默认透明；支持 FCL/ZL2 键位导入；自定义控制编辑器保留 |
| Java | 内置 arm64 JRE 8/17/21/25；按需要自动解包；也支持外部/下载运行时 |
| 渲染 | MobileGlues、Kopper Zink、系统 GLES、ANGLE；支持 Zink 缓存/垂直同步等原有设置 |
| 账号 | 微软正版 OAuth + 本地离线账号；账户栏即时刷新 |
| 关于 | HGSpace Studio Logo、官网 `www.hgspace.work`、QQ 群（群一 737985666 / 群二 1104906504）、免责声明 |

## 键位文件兼容

在文件管理器中用「Hexaura Launcher 导入控制布局」打开 JSON，或将 JSON 放进 `controlmap` 目录后在控制编辑器中选择加载：

- **FCL**：检测 `controllerVersion` + `viewGroups` / `viewData.buttonList` / `directionList`。
- **ZL2**：检测 `editorVersion` + `layers` / `normalButtons` / `textBoxes` / `joystickButtons`。
- 转换内容：文字、位置、尺寸（百分比/绝对/换行估算）、样式颜色与圆角、键码（GLFW/FCL 映射）、鼠标按键、滚轮、输入法/菜单特殊键、开关按钮、装饰文本、摇杆。
- 已知简化：隐藏图层不导入；跨图层显示切换事件忽略；Pojav 摇杆方向键固定 WASD；复杂动画/条件事件不保留。详见 `docs/CONTROLS.md`。

## 文档

- [架构说明](docs/ARCHITECTURE.md)
- [构建指南](docs/BUILD.md)
- [键位兼容](docs/CONTROLS.md)
- [主题与外观](docs/THEMES.md)
- [更新日志](docs/CHANGELOG.md)
- [1.3.0 发布说明](docs/RELEASE_NOTES.md)
- [致谢与许可](docs/CREDITS.md)

## 许可

本项目基于 Amethyst-Android（LGPL-3.0）修改，遵循 **LGPL-3.0**；详见 `LICENSE` 与 `docs/CREDITS.md`。内置的 Java 运行时、Modrinth 内容、TouchController、MobileGlues、ANGLE 等遵循各自许可证。
