# 更新日志

## 1.7.2 — 2027-01-01

- 启动器设置菜单图标放大到 44dp，更清晰易点。
- 移除自带旧默认版本（1.7.10 / (Default)）配置，默认只保留「小蟹优化-1.0」；旧安装启动时自动清理该旧配置并切到小蟹优化。
- 内置默认键位精简为 5 个基本按钮：聊天、键盘、背包、鼠标、视角；其余交给整合包内 TouchController 模组的基岩触控。

## 1.7.1 — 2027-01-01

- 基岩按钮贴图全部替换为 TouchController 新版（new_*）Minecraft 风格贴图（50 种，含方向键八向、前进/后退、摇杆底盘/摇杆帽、视角、交互、潜行、疾跑、旧版回归切换等），旧 classic_* 自动映射到新版；新建按键默认新版空白贴图。
- 设置 → 控制 新增「隐藏浮窗设置球」开关：隐藏后游戏内按音量上键呼出设置菜单；关闭则显示浮窗球并可拖动吸附边缘。
- 默认鼠标/视角灵敏度改为 150% 基岩手感预设，且触控视角与虚拟鼠标统一使用该速度；控制设置说明同步更新。

## 1.7.0 — 2027-01-01

- 设置按钮改为可拖动浮窗球：小圆球样式，拖动后自动吸附屏幕左右边缘并记住位置，点击打开菜单，减少误触。
- 自定义按键升级为基岩 UI 风格：ControlData 新增 hgsIcon，ControlButton 支持绘制 TouchController 经典基岩贴图与中文标签；新建按键默认基岩空白贴图；编辑面板新增「基岩外观」贴图选择器（鼠标/键盘/攻击/交互/跳跃/潜行/疾跑/方向键/聊天/背包/视角/隐藏HUD/列表/调试等 30 种）。
- 按键映射选择改为标准屏幕键盘弹窗：分辨率适配横屏，QWERTY + F1-F12 + 方向键 + 鼠标 + 特殊功能，同时支持唤起系统键盘直接打字映射；映射显示全中文。
- 重做内置默认键位：去掉遮挡视野的英文 More 抽屉卡片，改为顶部左右两排紧凑中文基岩图标按钮（聊天/键盘/背包/副手 + 调试/隐藏HUD/列表/视角/鼠标），旧默认布局自动迁移备份为 default_legacy.json。
- 主界面模组 hgspace-mainmenu 1.2.0 随启动器内置并自动更新，放大主界面 UI。

## 1.6.5 — 2027-01-01

- 移除 1.6.4 左下角调试信息条；保留 TextureView 横屏修复（已在 Android 17 / OriginOS 真机确认画面方向正常）。
- 更新内置主界面模组 hgspace-mainmenu 1.2.0：放大主界面按钮、Logo、右侧 3D 皮肤预览与底部小按钮；启动器升级时自动替换已安装小蟹优化整合包里的旧版主界面模组。

## 1.6.4 — 2027-01-01

- 针对 Android 17 / OriginOS 仍出现画面旋转 90°：改用 TextureView 承载游戏画面，绕过 SurfaceView 在部分设备上按自然竖屏方向分配/旋转缓冲的问题；新增左下角调试信息条（版本/视图/窗口/旋转）。

## 1.6.3 — 2027-01-01

- 彻底修复游戏内竖屏 / 画面旋转 90°：横屏锁定窗口尺寸，surface 就绪后与 SDL 初始化后强制以横屏尺寸重建 ANativeWindow/EGL surface 并多次重新同步；修正初始化、AWT/GLFW 尺寸与 SDL 窗口尺寸在开机瞬间取到竖屏指标的问题。

## 1.6.2 — 2027-01-01

- 应用显示名称改为纯英文全称「Hexaura Launcher」（去掉中文前缀与分隔点）。

## 1.6.1 — 2027-01-01

- 应用显示名称统一为完整名称「小蟹启动器 · Hexaura Launcher」（安装器、应用列表、桌面图标），不再只显示英文 Hexaura Launcher。
- 包含 1.6.0 全部内容：自动更新每 7 天一次、多 GitHub 镜像备用源、关于页开发者成员卡片、SDL 方向/尺寸进一步同步。

## 1.6.0 — 2027-01-01

- 自动更新检查改为每 7 天最多一次（手动检查不受限）；GitHub API / releases.atom / APK 下载都带多条国内加速镜像自动回退（gh-proxy.com、ghproxy.net、ghfast.top、github.moeyy.xyz、mirror.ghproxy.com）。
- 关于页新增「开发者成员」小磁贴：头像、昵称灰白、@h0mble、GitHub 简介，点击跳转 github.com/h0mble；关于页也跟随当前主题。
- 进一步修复游戏内竖屏/旋转：SDL surfaceChanged 改用实际窗口尺寸，并在游戏 surface 就绪后及 SDL 初始化后延时同步 Activity 方向/旋转角到原生 SDL。

## 1.5.0 — 2027-01-01

**GitHub 发行版自动更新**

- 启动器启动后自动检测 GitHub 最新发行版（`HGSpace-Studio/HexauraLauncher/releases/latest`），有更新时弹窗显示版本号与发行版说明（Release Notes）；设置 → 关于 → 「检查更新」也可手动检查。
- 更新弹窗展示当前版本、最新版本与完整更新内容，提供「立即更新 / 发布页 / 稍后」。
- 点击「立即更新」后自动下载发行版 APK：走多源测速加速（官方 + 国内代理），带进度弹窗（百分比）。
- 下载完成后校验 APK 包名、版本号与签名证书（必须与当前应用一致且版本更高）后再调起系统安装程序；校验失败会删除安装包并提示。
- 首次使用需允许「安装未知应用」，未授权时会引导到系统授权页，授权返回后自动继续。
- 安装完成后（新版本启动时）自动清理缓存目录 `cache/updates/` 里的旧安装包。
- 检测到 GitHub API 限流/不可达时自动回退解析 `releases.atom`（并支持 `gh-proxy.com` 备用）。
- 顺带修复分段 Range 下载在 keep-alive 连接下可能卡在 99% 的问题（按区间精确读取，不再等待 EOF）。
- 版本号 1.5.0（versionCode 1005000）。

## 1.4.4 — 2027-01-01

**修复 Minecraft 26.3+ 游戏内竖屏 / 旋转 90°**

- 原因：Minecraft 26.3+（RenderPearl）启动时先创建 320x480 的隐藏工具窗口，SDL 的 Android 后端据此请求竖屏方向，把已是横屏的 MainActivity 改成竖屏，游戏画面变成竖屏并在横屏窗口里旋转 90°。
- 修复：`SDL_InitSubSystem` 时设置 `SDL_ORIENTATIONS=LandscapeLeft LandscapeRight`；`SDLActivity.setOrientationBis` 忽略 SDL 的竖屏请求、强制横屏；`CallbackBridge` 初始化 SDL 集成后与 `MainActivity.onConfigurationChanged` 同步自然方向与旋转角到原生 SDL。
- 版本号 1.4.4（versionCode 1004004）。

## 1.4.3 — 2027-01-01

**下载源默认改回国际官方；国内镜像改为自动测速**

- 实测 BMCLAPI 的跳转节点不稳定（部分节点 HTTP 512 / 几十 KB/s），官方 CDN 反而更快；默认下载源重新改为「国际官方」，1.4.2 自动迁移到国内镜像的设置会一次性改回国际官方。
- 「国内镜像」不再强制走 BMCLAPI：每个文件在 BMCLAPI 镜像与官方源之间自动测速选择最快的源，失败自动切换；Java 运行时同样在国内加速代理与官方 GitHub 间测速。
- 下载源按钮选项顺序调整为：国际官方（推荐）/ 国内镜像（自动测速）。
- 版本号 1.4.3（versionCode 1004003）。

## 1.4.2 — 2027-01-01

**国内镜像加速 + 设置界面主题全覆盖 + Minecraft 26.4.1 启动修复**

- **下载源改为按钮选择（国内 / 国际）**：设置 → 高级 → 其他设置 → 下载源，点击弹出两个选项：
  - 国内镜像（推荐，新的默认值）：Minecraft 版本清单 / 版本 JSON / 客户端 / 资源索引 / 资源对象全部走 BMCLAPI，依赖库走 BMCLAPI maven 与阿里云 Maven，Fabric / Quilt / Forge / NeoForge 元数据与安装器走 BMCLAPI，Java 运行时走国内 GitHub 加速并自动选最快源。
  - 国际官方：直连 Mojang / Fabric / GitHub 官方服务器。
  - 旧版本默认值（default / bmclapi）首次启动会一次性迁移到国内镜像，之后可随时在按钮里切换。
- **下载提速**：大文件（客户端、JRE、模组等）启用多线程 Range 分段下载（最多 4 连接，失败自动回退单线程）；游戏文件下载线程 4 → 8/12；镜像失败自动回退官方源；设置中不再使用旧的 ListPreference 下拉框。
- **设置界面主题全覆盖**：五套主题（暗夜暖阳 / 深海蓝 / 像素日落 / 薄荷绿 / 经典黑金）新增运行时 ThemeOverlay，子设置页（视频与渲染器、控制、Java、其他、渲染器专属）、弹窗、输入框、开关与进度条全部跟随主题；切换主题即时重建界面生效。
- **设置界面像素图标补全**：新增下载、地球、速度、内存芯片、手势、手柄、显示、陀螺仪、性能、盾牌等像素图标，替换剩余的旧 Material 图标；补齐少量缺失的简体中文翻译（键盘上移画面、DSA 扩展、强制 Sodium 等）。
- **Minecraft 26.4.1（RenderPearl）启动修复**：
  - 移植单窗口复用 hook：Minecraft 26.3+ 启动时会先创建隐藏工具 SDL 窗口再创建主窗口，Android SDL 只允许一个窗口导致 `Android only supports one window` / 启动报错；现在后续窗口创建请求复用首个窗口并做引用计数，事件窗口解析失败回退到最近窗口，`SDL_SetWindowSize` 返回成功。
  - 新增 EGL 配置/上下文归一化代理（针对 MobileGlues 等移动 ES 渲染器），解决 `eglCreateContext` 失败 `EGL_BAD_CONFIG` 与 ES/桌面 GL profile 属性不兼容。
  - 更新内置 `libshaderc.so`（补齐 SPIRV-Tools 的 `spvSoftwareVersionString` 等符号），解决启动时 `A required function is missing: spvSoftwareVersionString` 崩溃。
  - `MainActivity` 实现 SDL3 的 `messageboxShowMessageBox` JNI 回调，SDL 报错弹窗不再触发 `JNI DETECTED ERROR` 导致 SIGABRT 闪退。
- 版本号 1.4.2（versionCode 1004002）。

## 1.4.1 — 2027-01-01

**正版登录 400 修复**

- 修复 Microsoft 正版登录换取令牌时报 `HTTP 400 Bad Request` 的问题：授权页用 `redirect_uri` 绑定了回调地址，换取令牌却仍提交旧参数 `redirect_url`，授权码校验失败（`invalid_grant`）。现在换取令牌统一提交 `redirect_uri`，被拒时自动用旧参数 `redirect_url` 重试一次。
- 令牌接口报错会解析微软返回的 `error` / `error_description`：授权码失效（`microsoft_login_code_invalid`）与登录过期（`microsoft_login_expired`）分别显示中文提示，不再只抛英文 `Bad Request`。
- 已保存的正版账户在刷新令牌失效时清掉失效的 refresh token，并弹出「重新登录」对话框，点击直接进入微软登录页，不再反复发送无效请求。
- 微软登录页返回 `error` 时提示具体原因；移除日志里的授权码、访问令牌、XSTS 等敏感信息。
- 版本号 1.4.1（versionCode 1004001）。

## 1.4.0 — 2026-12-31

**暗夜暖阳：把「橙黄亮色」整体收暗**

- 默认主题 `crab` 从「暖阳沙丘」改为「暗夜暖阳」：背景 `#0B0A09`、卡片 `#12100E`、描边 `#2E2822`、主色 `#B8935A`、辅助色 `#7E9B7A`、文字 `#E8E0D4`。
- 首页「启动游戏」按钮改为深色底 + 暖金描边 / 暖金文字与图标，去掉大块亮黄色填充。
- 资源中心分类 Chip 选中态改为深底暖金文字，不再使用亮色实心填充。
- 默认像素海岛背景整体压暗（亮度 0.48、饱和度 0.78），暗色遮罩不透明度从约 47% 提升到约 75%。
- 同步收暗共享 Material 颜色：设置页、弹窗、底部栏、分隔线、滚动条、输入进度条等不再出现默认亮黄 `#FFD447` 与亮蓝 `#58D6FF`。
- 版本号 1.4.0（versionCode 1004000）。

## 1.3.0（2026-12-31）

- 默认主题改为「暖阳沙丘」，去除默认冷蓝 AI 感；暖色黄昏像素海岛背景、暖金像素小蟹 + 鼠尾草绿星环 Logo、全套暖色像素图标。
- 像素 × 圆角：卡片圆角 20dp → 12dp，描边 2dp，按钮 10dp，保留像素颗粒质感。
- 主界面「快速加入服务器」改为「快速加入哈蟹岛」：去掉向下箭头和展开列表，直接显示在线人数/延迟，点击直接启动并加入。
- 默认开启忽略刘海屏（`ignoreNotch` 默认 true）。
- 设置重排为 ZL2 风格四大类：游戏与启动 / 外观与主题 / 高级 / 关于；删除强制英文、重复通知/麦克风入口等。
- 新增 FCL / ZL2 控制布局 JSON 自动转换导入；支持按钮、键码、样式、摇杆等。
- 新增渲染器：OpenGL ES（系统驱动）、ANGLE（系统 GLES）。
- 新增设置内「免责声明」入口。

## 1.2.0

- 品牌更名为 Hexaura Launcher / 小蟹启动器（HGSpace Studio MC 部门）。
- Material 3 深色 UI；自研像素小蟹 Logo；HGSpace 横版 Logo 仅用于关于页。
- 主界面折叠服务器/存档、在线人数与延迟（SRV 解析）、资源中心四分类、外观设置（主题、自定义背景、鼠标指针）与免责声明。

## 1.1.1

- 修复 Minecraft 26.4.1 JNA `5.19.1-mojang.aar` 缺失：去后缀下载 `jna-5.19.1.aar`，国内镜像 + SHA1 校验 + 内置 `libjnidispatch.so` 回退。
- 原生库压缩包缺失不再导致启动崩溃。

## 1.1.0

- 更名 HA Launcher；全新图标与关于页；Material 3 主界面；资源中心分类；服务器延迟/在线人数；正版登录回调与账户刷新修复；移除冷色图标纯色染色。

## 1.0.0

- 基于 Amethyst-Android 的首个 HGSpace 定制版本：竖屏基岩风主界面、内置小蟹优化-1.0、Java 8/17/21/25（arm64）、TouchController、离线账号、透明鼠标指针、More 抽屉、资源中心基础版。
