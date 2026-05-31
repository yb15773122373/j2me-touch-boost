# J2ME Touch Boost

这是一个“以 J2ME 为基础，适配 Android 安装和触屏操作”的项目骨架。

重点不是把游戏重新写成 Android 游戏，也不是只做一个 Android 壳；核心思路是：

1. 保留 J2ME/MIDlet 的运行模型和按键模型。
2. 把触屏、安卓生命周期、文件安装、横竖屏等能力做成适配层。
3. 最终让老 `.jar` / `.jad` Java 游戏可以安装到安卓手机里运行，并获得更好的触屏体验。

## 项目结构

- `j2me-core`
  - 纯 Java 核心层
  - 放 J2ME 按键、触控映射、安装包描述、平台适配接口
  - 不直接依赖 Android

- `app`
  - Android 适配层
  - 负责全屏显示、触摸输入、权限、文件导入和 APK 安装形态
  - 调用 `j2me-core`，不把核心规则写死在 Android 里

## 当前已经有的内容

- J2ME 风格按键定义：`J2meKey`
- J2ME 按键码映射：`J2meKeyMapper`
- 触屏到 J2ME 按键的转换核心：`TouchAdaptationEngine`
- 控制布局模型：`ControlLayout` / `ControlButton`
- Android 全屏显示原型
- 虚拟方向键、A/B 键、左右软键
- Android 到 J2ME 核心的桥接接口：`J2meRuntimeBridge`

## 后续路线

1. 先完善 `j2me-core`，把 J2ME 游戏安装、识别、配置保存做成独立核心。
2. 再在 `app` 中接 Android 文件选择器，导入 `.jar` / `.jad`。
3. 接入真实 J2ME runtime，把 MIDlet 生命周期、Canvas 绘制、按键事件打通。
4. 做每个游戏独立的触屏按键方案。
5. 支持把某个 J2ME 游戏封装成可安装的 Android APK，或在统一容器中安装运行。

## 两种成品形态

### 统一容器模式

做一个 Android App，用户在里面导入多个 J2ME 游戏。

优点：开发快，管理方便。  
缺点：每个游戏不是独立 APK。

### 单游戏封装模式

选择一个 J2ME `.jar` / `.jad`，自动生成一个安卓 APK。

优点：每个游戏像普通安卓应用一样安装和启动。  
缺点：需要做打包模板、签名、资源生成和安装流程。

这两个模式可以共用同一个 `j2me-core`，区别只在 Android 打包层。
