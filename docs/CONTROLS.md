# 操作与键位文件兼容

## Hexaura 默认游戏内布局

- 右上角 More 抽屉（点击展开 9 个便捷按钮：切换视角、调试、副手、鼠标模式、聊天、键盘、HUD、丢弃、玩家列表）。
- 保留系统自带设置小圆点。
- 默认鼠标指针为透明（基岩触控手感）；可在 设置 → 外观与主题 → 游戏鼠标指针 切换像素小蟹/像素箭头。

## 导入 FCL / ZL2 键位

JSON 控制布局可通过以下方式导入：

1. 文件管理器中选择 JSON → 打开方式 → Hexaura Launcher 控制布局导入；
2. 直接把 JSON 放进 `controlmap/` 后在自定义控制编辑器加载。

系统自动识别：

- **ZL2**：`editorVersion` + `layers`（`normalButtons`、`textBoxes`、`joystickButtons`、`styles`、`joystickStyles`）。
- **FCL**：`controllerVersion` + `viewGroups`（`viewData.buttonList`、`directionList`、`buttonStyles`、`directionStyles`）。

### 映射说明

| 项目 | 支持情况 |
| --- | --- |
| 按钮文字/位置/尺寸 | 支持；百分比/绝对/估算 wrap_content |
| 颜色/描边/圆角 | 支持基础填充、描边、圆角 |
| GLFW 键名 / FCL 键码 | 支持常见按键、字母数字、F1-F24、小键盘、方向键、Shift/Ctrl/Alt/Super |
| 鼠标 左/中/右、滚轮 | 支持 |
| 输入法切换、菜单 | 支持映射为 Pojav 特殊按钮 |
| 开关按钮 | 支持 |
| 装饰文本 | 转为透明背景的穿透按钮 |
| 摇杆/方向键 | 转为 Pojav 摇杆（方向键固定 WASD） |
| 隐藏图层 | 不导入 |
| 跨图层显示切换/复杂动画 | 忽略/简化 |
| 自定义摇杆键位 | 不保留（固定 WASD） |

## 已知限制

FCL/ZL2 的图层事件与 FCL `autoClick` 等高级行为无法一一映射到 Pojav 控制模型；导出后的布局可在 Hexaura 控制编辑器中继续微调。
