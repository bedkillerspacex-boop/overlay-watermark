# Overlay Watermark

独立的 Fabric 1.21.4 图片 / GIF Overlay 模组。

这个项目只保留 Overlay 功能，不包含任何 Island HUD、歌词、通知、Killsay、SMTC 或其他 Dynamic Island 逻辑。

## 功能

- 拖拽导入 `png / jpg / jpeg / gif`
- 屏幕 Overlay 渲染
- 位置拖拽
- 滚轮缩放
- 右下角拖拽缩放
- 右键菜单
- 路径点移动
- 随机反弹移动
- 随机跳点移动
- 按键绑定显隐
- 本地配置持久化

## 环境

- Minecraft `1.21.4`
- Fabric Loader `0.16+`
- Fabric API
- Java `21`

## 使用方法

### 1. 打开管理界面

默认热键是：

- `` ` `` 反引号

按下后会打开 Overlay 管理界面。

### 2. 导入图片

把以下文件直接拖进游戏窗口：

- `.png`
- `.jpg`
- `.jpeg`
- `.gif`

导入成功后会自动显示在屏幕上。

### 3. 编辑 Overlay

打开管理界面后可以操作：

- 左键拖动：移动 overlay
- 滚轮：缩放当前选中的 overlay
- 拖拽右下角：缩放尺寸
- 右键 overlay：打开功能菜单

### 4. 右键菜单

- `Waypoint movement`
  进入路径点模式
- `Random movement`
  随机反弹移动
- `Random position`
  随机位置跳点
- `Reset movement`
  停止移动
- `Bind hotkey`
  绑定显隐快捷键
- `Delete`
  删除当前 overlay

## 路径点模式

选择 `Waypoint movement` 后：

- 左键：添加路径点
- 右键：撤销上一个路径点
- `Enter`：确认路径
- `Esc`：取消

## 热键绑定

选择 `Bind hotkey` 后：

- 按任意键：绑定
- `Backspace`：清除绑定
- `Esc`：取消

绑定完成后，在普通游戏状态下可直接切换该 overlay 的显示 / 隐藏。

## 配置目录

运行后会在 Fabric 配置目录生成：

- `config/overlay-watermark/overlays.json`
- `config/overlay-watermark/images/`

说明：

- `overlays.json` 保存 overlay 位置、缩放、移动模式、绑定键等信息
- `images/` 保存导入后的图片副本

## 构建

Windows:

```powershell
.\gradlew.bat build
```

构建产物输出到：

```text
build/libs/overlay-watermark-1.0.0.jar
```

## 许可证

本项目使用 [MIT](./LICENSE) 协议。
