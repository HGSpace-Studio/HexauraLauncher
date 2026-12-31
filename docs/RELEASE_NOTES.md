# Hexaura Launcher 1.4.1 · 暗夜暖阳 · 正版登录 400 修复

**小蟹启动器 · HGSpace Studio MC 部门**

## 本次修复了什么

1.4.0 起部分账号点击「正版登录」后会在换令牌阶段报 `java.lang.RuntimeException: Bad Request`（HTTP 400）。原因是授权页已经用 `redirect_uri` 绑定回调地址，换取令牌时却仍提交旧参数 `redirect_url`，微软将授权码判为 `invalid_grant`。

- 换取令牌统一提交 `redirect_uri`；若仍被拒，会自动用旧参数 `redirect_url` 重试一次。
- 令牌接口报错改为解析 `error` / `error_description`：
  - 授权码失效：「微软授权码无效或已过期，请重新登录正版账户。」
  - 刷新令牌失效：「微软登录已过期或已失效，请点击「重新登录」再次验证正版账户。」
  - 其它错误显示具体原因，不再是裸的英文 `Bad Request`。
- 旧账户的 refresh token 失效时自动清理并弹出「重新登录」按钮，一键进入微软登录页。
- 移除日志中的授权码、访问令牌、XSTS 等敏感信息。
- 界面与功能与 1.4.0 一致（暗夜暖阳默认主题、快速加入哈蟹岛 / 存档、资源中心四分类、主题 / 背景 / 鼠标指针、FCL&ZL2 键位导入、内置小蟹优化-1.0）。

## 下载

- `HexauraLauncher-1.4.1.apk`（379,599,394 字节，约 362 MB，Android 7.0+，arm64 推荐）
- SHA-256：`ff08d1c65201d396a72979ac0c887db0d97174a031423af10fc6228c0af081e9`
- 签名证书 SHA-256：`64134db1d173da3d0a9b5a908fc3b1b4da6525448fcebfdaa527436ba6833c61`（与 1.3.0 / 1.4.0 一致，可直接覆盖安装）
- 宣传视频：`docs/promo/HexauraLauncher-1.4.1-Promo.mp4`（1920×1080，30fps，42 秒，模拟器实录 + 暗色像素排版）
- GitHub Release：https://github.com/HGSpace-Studio/HexauraLauncher/releases/tag/v1.4.1

## 1.4.0 已有内容（暗夜暖阳）

- 默认主题「暗夜暖阳」：背景 `#0B0A09`、卡片 `#12100E`、描边 `#2E2822`、主色 `#B8935A`、辅助色 `#7E9B7A`、文字 `#E8E0D4`；五套主题仍可在设置中切换。
- 启动按钮、资源中心分类 Chip、默认背景与共享 Material 颜色全部收暗。
- 像素 × 圆角 UI、暖色像素图标、自定义背景图片、游戏鼠标指针。
- 快速加入哈蟹岛（在线人数 / 延迟，点击直接启动进服）、快速加入存档。
- 资源中心 Modrinth 四分类：模组 / 资源包 / 光影 / 整合包。
- FCL / ZL2 键位 JSON 自动导入转换；MobileGlues / Kopper Zink / 系统 GLES / ANGLE 渲染器。
- 内置小蟹优化-1.0、Java 8/17/21/25（arm64）、JNA 5.19.1 AAR 修复、默认忽略刘海屏。

## 注意

本应用与 Microsoft / Mojang 无关；Minecraft 是 Microsoft 的商标。首次启动需授予通知与所有文件访问权限；首次进入游戏需联网下载基础文件。

## 宣传片配乐

安雪璃、小敢、MACE —《准备出发！》，来自服主个人收藏，仅用于本项目宣传片，版权归原作者及权利人所有。
