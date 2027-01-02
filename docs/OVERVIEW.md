# Hexaura Launcher（小蟹启动器）项目总览

**Hexaura Launcher（小蟹启动器）** 是 **HGSpace Studio MC 部门**基于 Amethyst-Android 打造的 Minecraft Java 版 Android 启动器。它保留 Amethyst / Pojav 的 Java 运行时与渲染器能力，并按 ZL2Plus 的操作习惯重做了竖屏界面、账户中心、下载中心、设置中心、文件管理器与截屏视频库。

> 本应用与 Microsoft、Mojang Studios 没有任何关联，也未获得其认可或赞助。Minecraft 是 Microsoft 的商标。

- 当前版本：**2.8.0**
- 应用包名：`studio.hgspace.hlauncher`
- 原生架构：`armeabi-v7a` / `arm64-v8a` / `x86_64` 三个独立架构包 + 三架构通用包（自动更新自动识别本机 CPU 架构获取对应包）
- 官网：<https://www.hgspace.work>
- GitHub：<https://github.com/HGSpace-Studio/HexauraLauncher>
- 最新发行版：<https://github.com/HGSpace-Studio/HexauraLauncher/releases/latest>

## 界面与功能

| 模块 | 说明 |
| --- | --- |
| 主界面 | 竖屏全屏；暗夜暖阳主题与像素星月海岛背景（支持图片 / MP4 视频背景、不透明度、模糊、音量）；顶栏品牌 Logo + 4 个自绘线性图标（文件管理 / 截屏与视频 / 下载 / 设置）；角色卡片：账户信息 + 可旋转/倾斜的 3D 玩家皮肤模型（经典/Alex、外层皮肤、镜像拉取与缓存）；带胶带装饰的游戏时长贴纸（仅统计游戏内前台时长，时段问候语 + 用户名 + 今日 / 启动次数，点击进入统计）；快速加入哈蟹岛（实时人数与延迟）、快速加入存档、底部版本管理入口与启动游戏 |
| 账户中心 | Microsoft 网页登录、离线账户、Ely.by、添加验证服务器（authlib-injector 自动下载与注入）；账户导入导出 JSON；彩色名称、彩虹用户名；Microsoft 正版账户官方披风管理（查询账户拥有的全部披风、PUT/DELETE 官方接口切换装备并自动刷新过期的 Microsoft 令牌） |
| 下载中心 | Modrinth 模组 / 资源包 / 光影包 / 整合包，左侧分类 + 搜索、版本、排序、加载器、分类筛选与分页；按 ID / slug 查询；整合包导入（.mrpack / zip）；本地存档管理（打开 / 导出 / 导入 / 删除） |
| 设置中心 | 左侧分类栏（启动器 / 游戏 / 控制 / 渲染器 / Java / 手柄 / 关于）+ Material 卡片；设置 JSON 导入导出；5 套主题 + 自定义主题色；外观弹窗合并；主题色全局跟随；挖孔屏安全区适配 |
| 渲染器 | 全局渲染器、分辨率缩放、忽略刘海、持续性能、SurfaceView、Zink / Vulkan 选项、大核绑定、着色器日志；MobileGlues 高级渲染设置（GLSL 缓存、ANGLE 模式、错误过滤、F3 GPU 占用修复、ANGLE 穿模修复、计算着色器 / DSA 扩展） |
| Java | 运行时管理器（已安装列表、设为默认、删除、下载 JRE 8/17/21/25、导入本地 .xz）；内存分配动态上限；JVM 参数；自动选择 JRE 开关；执行 Jar 安装模组加载器；内置 arm64 JRE |
| 版本管理 | 全新 ZL2Plus 风格竖屏页面：配置列表 / 使用 / 编辑 / 复制 / 删除；新建配置支持原版 / Fabric / Quilt / Forge / NeoForge / OptiFine 与新 UI 版本列表；编辑名称、版本、目录、Java 运行时、渲染器、JVM 参数；导入整合包入口 |
| 控制与手柄 | 自定义按键编辑器（基岩贴图、自定义按钮文本）与 FCL / ZL2 布局导入；触控与视角灵敏度、反转轴、虚拟鼠标、按钮缩放、长按延迟、手势、TouchController、陀螺仪；手柄死区、SDL 直通、手柄按键映射与重置 |
| 文件与媒体 | 内置文件管理器（浏览、新建、重命名、删除、复制路径）与文本编辑器（自动创建 / 保存 / 未保存提示 / 图片预览）；截屏与视频库自动汇总游戏截图与录制模组导出的视频，支持筛选、查看、播放与删除 |
| 启动与更新 | 游玩时长统计；GitHub 发行版自动检查（7 天一次、多镜像回退、自动检测 CPU 架构选择 ARMv8 / ARMv7 / x86_64 对应安装包、下载后校验架构 / 包名 / 版本 / 签名后调起安装，无对应架构包回退通用包）；默认 8 个 44dp 紧凑基岩键位，游戏内点击左下角呼出菜单 |
| 视觉规范 | 暗夜暖阳默认主题：背景 `#0B0A09`、卡片 `#12100E`、描边 `#2E2822`、暖金 `#B8935A`、鼠尾草绿 `#7E9B7A`、文字 `#E8E0D4`；24dp 大圆角卡片、Material3 开关、全部功能图标自主绘制矢量路径 |

按用户要求**未内置**：陶瓦联机、Turnip 驱动下载、内置屏幕录制。手柄仅保留基础映射与设置，不做额外扩展。

## 自 2.6.0 起的设置架构

2.6.0 删除了全部旧版 `PreferenceFragment` 设置界面（`pref_main / pref_video / pref_control / pref_java / pref_renderer / pref_misc / pref_experimental.xml` 与对应 Fragment、`HgsLegacyPrefActivity`），所有设置统一由新版竖屏设置中心承载，不再存在点进去回不来的旧页面。渲染器专属的 MobileGlues 高级选项已内嵌在「渲染器」分类底部，Java 运行时管理器与手柄按键映射也已改为新 UI。

## 版本线

| 阶段 | 版本 | 主要节点 |
| --- | --- | --- |
| 起步 | 1.0.0 – 1.1.1 | 基于 Amethyst-Android 的首个 HGSpace 定制版、小蟹优化-1.0、Material 3 主界面、正版登录修复 |
| 品牌与主题 | 1.2.0 – 1.4.4 | 更名 Hexaura Launcher、像素小蟹 Logo、暗夜暖阳主题、国内镜像自动测速、Minecraft 26.4.1 启动修复、横屏方向修复 |
| 自动更新与稳定性 | 1.5.0 – 1.6.5 | GitHub 发行版自动更新与签名校验、多镜像回退、开发者卡片、TextureView 旋转修复、主界面模组 1.2.0 |
| 基岩交互重做 | 1.7.0 – 1.7.8 | 基岩按键与布局编辑器、浮窗球（拖动 / 吸附 / 无残影 / 最终改为左下角呼出菜单）、8 个 44dp 默认键位 |
| ZL2Plus 化 | 2.0.0 – 2.1.0 | 竖屏界面大改、账户中心、下载中心、设置中心、截屏视频库、内置文件管理与编辑器、主页视频背景、游玩时长 |
| 精修与通用包 | 2.2.0 – 2.5.0 | 三架构通用包、入口去重、主题色统一、自绘全部矢量图标、挖孔屏安全区适配 |
| 统一设置中心 | 2.6.0 | 移除全部旧版设置界面，迁移 MobileGlues / Java 运行时 / 手柄映射到新 UI，文档按版本拆分 |
| 3D 皮肤与版本管理重构 | 2.8.0 | 主界面 3D 可旋转玩家皮肤模型；清理 Pojav 风格配置界面，重做 ZL2Plus 风格版本管理/新建/编辑配置；修正游戏时长仅统计游戏内时间 |
| 主界面体验与全面自查 | 2.7.0 | 主界面游玩时长贴纸与时段问候语、今日 / 上次时长统计；修复主页导航、按 ID 搜索重复、存档导出、文件刷新、截屏标签与高清查看等体验问题；重做关于页与统一线性图标 |

每个版本的详细更新内容与安装包信息见 [`docs/releases/`](releases/README.md)。

## 文档导航

- [版本归档索引](releases/README.md)
- [架构说明](ARCHITECTURE.md)
- [构建指南](BUILD.md)
- [键位兼容](CONTROLS.md)
- [主题与外观](THEMES.md)
- [致谢与许可](CREDITS.md)

## 发布与下载

正式版通过 GitHub Releases 发布，APK 采用分片上传再由 Release 工作流合并并校验 SHA-256。下载与安装说明见 [README](../README.md) 与最新版本的 `docs/releases/<版本>.md`。签名证书 SHA-256：

`64134db1d173da3d0a9b5a908fc3b1b4da6525448fcebfdaa527436ba6833c61`

## 许可

本项目基于 Amethyst-Android（LGPL-3.0）修改，遵循 **LGPL-3.0**；详见仓库 `LICENSE` 与 [CREDITS.md](CREDITS.md)。内置 Java 运行时、Modrinth 内容、TouchController、MobileGlues、ANGLE 等遵循各自许可证。
