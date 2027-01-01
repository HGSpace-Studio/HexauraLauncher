# 致谢与许可

## 上游与开源组件

- **Amethyst-Android / PojavLauncher / Boardwalk**：启动器核心、Java 运行时管理、控制布局、账户与下载链；LGPL-3.0。本项目保留 `LICENSE`。
- **TouchController**（`TouchController-0.3.2+fabric`）：基岩风触控模组及其 proxy-client。
- **MobileGlues**、**ANGLE**、**Zink/Kopper (Mesa)**、**SDL**、**OpenAL Soft**、**LWJGL**：图形与音频运行时。
- **AngelAuraMC openjdk builds**：arm64 Java 8/17/21/25 运行时。
- **Modrinth API**：资源中心搜索与下载。
- **HGSpace Studio 像素 Logo、暖色图标集、默认背景、宣传片**：本项目原创设计，HGSpace Studio MC 部门。

## 宣传片配乐

- 安雪璃、小敢、MACE —《准备出发！》，来自服主个人收藏，仅用于本项目宣传片，版权归原作者及权利人所有。

## 免责声明

Hexaura Launcher（小蟹启动器）与 Microsoft、Mojang Studios 及 Minecraft 官方没有任何关联，也未获得其认可或赞助。Minecraft 是 Microsoft 的商标。

## 第三方二进制与思路致谢

- `libshaderc.so`（shaderc / SPIRV-Tools，Apache-2.0）为 Android 重新打包的版本，取自 Fold Craft Launcher 的 LWJGL 3.4.1 natives 构建，用于支持 Minecraft 26.3+ RenderPearl 的 SPIRV 校验。
- SDL3 单窗口复用 / RenderPearl 启动修复思路参考 Amethyst-Android 与 Fold Craft Launcher、Zalith Launcher 2 的 `feat/sdl3` 实现。

## TouchController Bedrock UI Textures

`app_pojavlauncher/src/main/assets/hgs_ui/` 中的 `classic_*` 贴图来自开源项目 [TouchController](https://github.com/TouchController/TouchController)（版权归 TouchController 作者所有，许可证 LGPL-3.0-or-later），用于启动器自定义按键的基岩 UI 外观。`hgs_mouse`、`hgs_keyboard`、`hgs_settings`、`hgs_blank` 为 HGSpace Studio 基于其按钮底板生成的补充图标。
