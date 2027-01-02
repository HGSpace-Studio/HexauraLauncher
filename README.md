# Hexaura Launcher · 小蟹启动器

<p align="center">
  <img src="docs/images/hexaura-logo.svg" width="128" alt="Hexaura Launcher"/>
</p>

**Hexaura Launcher（小蟹启动器）** 是 **HGSpace Studio MC 部门**基于 Amethyst-Android 打造的 Minecraft Java 版 Android 启动器。它保留 Amethyst / Pojav 的 Java 运行时与渲染器能力，重写了面向手机玩家的主界面与资源中心，并把「像素颗粒 × 圆角克制」作为统一视觉语言。

> 本应用与 Microsoft、Mojang Studios 没有任何关联，也未获得其认可或赞助。Minecraft 是 Microsoft 的商标。

![Hexaura Launcher 主界面](docs/images/home.png)

## 1.5.0 亮点

- **GitHub 发行版自动更新**：启动自动检测、弹窗展示 Release 说明、一键下载并拉起系统安装（校验包名/版本/签名），安装完成自动删除缓存 APK；API 不可用时回退 `releases.atom`。

## 1.4.4 亮点

- 修复 Minecraft 26.3+（RenderPearl）游戏内竖屏 / 旋转 90°：强制 SDL 横屏方向并同步旋转角。

## 1.4.3 亮点

- **下载源默认改回国际官方**：实测 BMCLAPI 节点不稳定且比官方慢；1.4.2 迁移到国内镜像的会自动改回官方。
- **国内镜像改为自动测速**：每个文件在 BMCLAPI 与官方源之间选最快，失败自动切换。

## 1.4.2 亮点

- **下载源按钮（国内 / 国际）**：设置 → 高级 → 其他设置 → 下载源，默认国内镜像（BMCLAPI + 阿里云 Maven + 国内 GitHub 加速），可一键切回国际官方。
- **下载提速**：大文件多线程 Range 分段下载、游戏文件下载线程提升至 8/12、镜像失败自动回退官方源。
- **设置子页面主题全覆盖**：五套主题新增运行时 ThemeOverlay，子设置页 / 弹窗 / 开关全部跟随；设置图标全面像素化。
- **Minecraft 26.4.1（RenderPearl）启动修复**：SDL 单窗口复用 hook、EGL 归一化、更新 libshaderc.so、SDL 消息框回调，解决 26.3+ 整合包启动报错 / fatal signal 6。

## 1.4.1 亮点

- **正版登录 400 修复**：授权页用 `redirect_uri` 绑定回调后，换取令牌改为统一提交 `redirect_uri`（旧参数 `redirect_url` 仅作被拒后的兼容重试），解决微软 OAuth 在换令牌阶段返回 `HTTP 400 Bad Request` 的问题。
- **可读的错误提示**：解析微软返回的 `error` / `error_description`，授权码失效、登录过期分别给出中文提示；旧账户 refresh token 失效时会清理并弹出「重新登录」按钮，一键进入微软登录页。
- **更干净的日志**：不再把授权码、访问令牌、XSTS 等敏感信息写入 logcat。
- **1.4.0 暗夜暖阳**：整体暗色主题（背景 `#0B0A09`、卡片 `#12100E`、暖金 `#B8935A`、文字 `#E8E0D4`）、深色启动按钮与资源中心 Chip、默认背景压暗，详见下方与更新日志。

## 1.4.0 亮点

- **暗夜暖阳主题（默认）**：整体改为深炭黑底（`#0B0A09`）、近黑卡片（`#12100E`）、低亮暖金点缀（`#B8935A`）与哑光鼠尾草绿；默认黄昏海岛背景整体压暗并加厚暗色遮罩，不再有橙黄亮面和大面积亮色按钮。
- **暗色主按钮**：首页「启动游戏」从亮黄实心改为深色底 + 暖金描边与暖金文字；资源中心分类 Chip 选中态也改为深底金字，保持暗色一致性。
- **底层颜色体系收暗**：设置页、弹窗、滚动条、底部栏、返回箭头等共享的 Material 颜色全部切换到暗夜暖色，不再出现亮黄/亮蓝默认色。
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

- 最新宣传片：`docs/promo/HexauraLauncher-1.4.1-Promo.mp4`（1920×1080，30fps，42 秒；1.4.1 暗夜暖阳 + 正版登录修复，模拟器实录）
- 最新宣传片：`docs/promo/HexauraLauncher-1.7.3-Showcase.mp4`（1.7.3 全功能展示，1080p30，66.6 秒）
- 封面：`docs/promo/HexauraLauncher-1.7.3-Cover.jpg`
- 配乐：Max Oazo, Moonessa —《Once Upon A Time (House Mix)》（130 BPM 卡点，来自服主个人收藏）
- 旧版宣传片：`docs/promo/HexauraLauncher-1.3.0-Promo.mp4`（1.3.0 亮色主题版本）
- 配乐：安雪璃、小敢、MACE —《准备出发！》（来自服主个人收藏）
- 制作方式：真实截图 + 程序化动效排版；无 AI 生成界面。

![Promo](docs/images/promo-thumb.png)

## 下载

- 最新版本：**Hexaura Launcher 2.3.0**
- APK 文件名：`HexauraLauncher-2.3.0.apk`（363,181,352 字节，约 346 MB，支持 ARMv7 / ARMv8 / x86_64）
- SHA-256：`56e6038737cd7294c94357fc61a872dc06fcdb45e9d11bc649d6d276d6c15c0f`
- GitHub Release：[v2.3.0 · Hexaura Launcher 2.3.0](https://github.com/HGSpace-Studio/HexauraLauncher/releases/tag/v2.3.0)
- 上一版：[v1.4.0 · Hexaura Launcher 1.4.0](https://github.com/HGSpace-Studio/HexauraLauncher/releases/tag/v1.4.0)

首次启动会依次请求通知权限与「所有文件访问权限」。建议在 Wi-Fi 下首次进入游戏（需要下载 Minecraft 26.4.1 与 Fabric 基础文件）。

## 功能说明

| 模块 | 说明 |
| --- | --- |
| 主界面 | 竖屏；压暗的像素黄昏海岛背景 + 暗夜暖阳主题；快速加入哈蟹岛（实时人数/延迟，点击直进）；快速加入存档；资源中心；更多功能；底部版本选择、编辑、启动游戏 |
| 外观 | 设置 → 外观与主题：主题配色（默认暗夜暖阳）、自定义启动器 Logo/恢复默认、自定义背景/恢复默认、游戏鼠标指针（预设 + 自定义图片）、自定义基岩按键贴图入口 |
| 资源中心 | 搜索 Modrinth 分类：模组 / 资源包 / 光影 / 整合包；版本自动按当前 MC 与 Fabric 过滤；模组写入 `mods/`，资源包写入 `resourcepacks/`，光影写入 `shaderpacks/` |
| 控制 | 默认 8 个 44dp 紧凑基岩图标按钮（左侧键盘 / 模式切换 / 鼠标显示 / 游戏菜单，右侧调试 / 视角 / 背包 / 聊天）；浮窗设置球可拖动吸附边缘，隐藏后按音量上键呼出；按键映射为浮窗式标准全键盘；自定义文字写在按钮内部；支持 FCL/ZL2 键位导入 |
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
- [1.4.2 发布说明](docs/RELEASE_NOTES.md)
- [致谢与许可](docs/CREDITS.md)

## 许可

本项目基于 Amethyst-Android（LGPL-3.0）修改，遵循 **LGPL-3.0**；详见 `LICENSE` 与 `docs/CREDITS.md`。内置的 Java 运行时、Modrinth 内容、TouchController、MobileGlues、ANGLE 等遵循各自许可证。
