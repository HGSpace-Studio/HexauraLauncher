# Hexaura Launcher 1.4.0 · 暗夜暖阳

**小蟹启动器 · HGSpace Studio MC 部门**

## 本次更新了什么

这次主要把界面从「橙黄亮色」整体改成真正的暗色主题：

- **默认主题「暗夜暖阳」**：背景改为深炭黑 `#0B0A09`，卡片改为近黑 `#12100E`，描边 `#2E2822`，点缀色从亮橙黄降到低亮暖金 `#B8935A` 与哑光鼠尾草绿 `#7E9B7A`，文字 `#E8E0D4`。原有的 5 套主题仍可在「设置 → 外观与主题 → 主题配色」切换。
- **启动按钮不再是大块亮黄**：主界面「启动游戏」改为深色底 + 暖金描边、暖金文字和图标，按下高亮也使用低亮暖金。
- **资源中心分类 Chip 改暗**：模组 / 资源包 / 光影 / 整合包选中态由亮色实心块改为深色底 + 暖金描边与文字。
- **默认背景压暗**：内置黄昏像素海岛背景整体降低亮度与饱和度，暗色遮罩加重，卡片区域和空白区域都保持暗色，不再透出橙红亮带。
- **全局基础色收暗**：设置页、弹窗、底栏、分隔线、滚动条、进度条等共用 Material 颜色从原来的亮黄 `#FFD447`、亮蓝 `#58D6FF` 换成暗夜暖色，避免某些页面仍冒出亮色。
- 版本号 `1.4.0`（versionCode `1004000`），包名仍为 `studio.hgspace.hlauncher`，可直接覆盖安装保留账号、整合包和服务器。

## 下载

- `HexauraLauncher-1.4.0.apk`（约 363 MB，Android 7.0+，arm64 推荐）
- SHA-256：`47b1c1fba5c787022e7556e2b13275bc47819191dc179c8344e13a0f1685daa7`
- GitHub Release：https://github.com/HGSpace-Studio/HexauraLauncher/releases/tag/v1.4.0
- 备用直链（APK）：https://jihulab.com/happygray110/hgspace-mcpack/-/jobs/31220132/artifacts/raw/HexauraLauncher-1.4.0.apk
- 上一版 1.3.0 宣传片仍保留：https://github.com/HGSpace-Studio/HexauraLauncher/releases/tag/v1.3.0 （界面为 1.3.0 亮色版本）

## 1.3.0 已有内容

- 像素 × 圆角 UI、暖色像素图标、五套主题、自定义背景、游戏鼠标指针
- 快速加入哈蟹岛（在线人数/延迟，点击直接启动进服）、快速加入存档
- 资源中心 Modrinth 四分类
- FCL / ZL2 键位 JSON 自动导入转换
- MobileGlues / Kopper Zink / 系统 GLES / ANGLE 渲染器
- 内置小蟹优化-1.0、Java 8/17/21/25、JNA 5.19.1 AAR 修复、正版登录回调修复、默认忽略刘海屏

## 注意

本应用与 Microsoft / Mojang 无关；Minecraft 是 Microsoft 的商标。首次启动需授予通知与所有文件访问权限；首次进入游戏需联网下载基础文件。
