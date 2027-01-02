# 构建指南

## 环境

- Linux x86_64，JDK 21（`JAVA_HOME=/usr/lib/jvm/java-21-openjdk`）
- Android SDK：platform 37、build-tools 37.0.0、NDK 27.3.13750724、CMake 3.22.1；`:androidnsbypass` 需要 platform 36.1 与 NDK 28.2.13676358
- Gradle 9.6.1（项目内 wrapper；如下载慢可替换 `~/.gradle/wrapper/dists` 缓存）
- 可用内存 16 GB 以上，磁盘 10 GB 空闲

## 本地依赖

仓库不包含以下大文件（超过 GitHub 单文件/仓库预算），首次构建前放入对应目录：

| 文件 | 放置位置 | 说明 |
| --- | --- | --- |
| `runtime-arm64.tar.xz`（Java 8/17/21/25） | `app_pojavlauncher/src/main/assets/components/jre*/` | 来自 AngelAuraMC openjdk builds，arm64 |
| `xiaoxie-1.0.mrpack` | `app_pojavlauncher/src/main/assets/hlauncher/` | 小蟹优化整合包（公开服过滤器） |
| `app_pojavlauncher/libs/*.aar` | `app_pojavlauncher/libs/` | Amethyst/Pojav 预编译 AAR（MobileGlues、ANGLE、Zink、SDL 等） |
| `keystore/hlauncher.jks` | `keystore/` | 仅发布签名使用，不提交 |

> 发布签名：`build.gradle` 中 `customRelease` 通过环境变量 `HLAUNCHER_STORE_PASSWORD` / `HLAUNCHER_KEY_PASSWORD` 读取密码；本地没有 Keystore 时可改用自己的签名。

## 构建

```bash
export JAVA_HOME=/usr/lib/jvm/java-21-openjdk
export PATH=$JAVA_HOME/bin:$PATH
./gradlew --no-daemon :app_pojavlauncher:assembleRelease
```

产物：`app_pojavlauncher/build/outputs/apk/release/app_pojavlauncher-release.apk`。

当前发布文件：`HexauraLauncher-2.4.0.apk`（363,182,106 字节，SHA-256 `9425ae233e9acbb10b006b6f09a8d65e31c00aa72aa9398bcf012ea88a9e17f1`）。默认 ABIs：armeabi-v7a、arm64-v8a、x86_64。

## 测试

- 模拟器（Android 15 x86_64）：安装、首次权限、内置包导入、主界面、服务器状态、主题切换、背景图片、鼠标指针设置、资源中心分类与下载、关于页、键盘布局导入（FCL/ZL2 样例）。
- 控制布局转换：样例输出验证 v8 JSON，按钮键码（Space/T/输入法）与摇杆 WASD 正确。
- 真机（iQOO Neo10 / 安卓 17）：JNA 下载修复、正版登录回调修复、快捷启动流程。

## 发布

GitHub Release 由仓库 `.github/workflows/release.yml` 在推送 `main` 时自动创建：下载 `HexauraLauncher-1.4.0.apk` 并校验 SHA-256 后发布 `v1.4.0`。也可手动执行工作流。
