# 统一容器 App 设计方案

## 目标

实现 J2ME Touch Boost 的第一版统一容器 App。Android App 负责导入和管理多个 J2ME 游戏，`j2me-core` 负责 J2ME 包解析、元数据归一化、稳定 ID、触控和按键规则。

首版重点是“导入管理闭环”，暂不接入真实 J2ME runtime。用户点击游戏后进入现有占位运行页，占位页展示所选游戏的元数据，并继续保留触控叠层。

## 范围

首版包含：

- 导入必选 `.jar` 文件。
- 可选导入匹配的 `.jad` 文件。
- 解析 JAD 元数据和 JAR manifest 元数据。
- 合并元数据，生成规范化的 `J2mePackage`。
- 基于 JAR 内容生成稳定游戏 ID。
- 将导入文件复制到 Android app 私有目录。
- 使用 JSON 保存游戏库索引。
- 展示 Android 游戏库列表。
- 点击游戏后进入占位游戏会话。

首版不包含：

- 真实 MIDlet 执行。
- CLDC/MIDP runtime 集成。
- 单游戏 APK 封装生成。
- 完整触控配置编辑器。
- 搜索、分类、封面图和云同步。

## 架构

项目继续分为两层：

- `j2me-core`：纯 Java 核心逻辑，不依赖 Android API。
- `app`：Android 容器界面、文件选择、私有存储、JSON 持久化和游戏会话页面。

最终安装到安卓手机上的仍然是 `app` 模块。`app` 依赖 `j2me-core`，并复用其中的 J2ME 包处理能力。

这样拆分后，同一套核心导入逻辑以后也能服务于“单游戏 APK 封装”模式。

## 核心模块设计

`j2me-core` 新增导入相关能力：

- `JadParser`：解析 `.jad` 文本，输出元数据字段。需要兼容空行、常见大小写差异、缺失字段和基础续行。
- `JarManifestReader`：从 JAR 中读取 `META-INF/MANIFEST.MF`，提取 `MIDlet-Name`、`MIDlet-Vendor`、`MIDlet-Version`、`MIDlet-1` 等字段。
- `GameIdGenerator`：对 JAR 内容做 hash，生成类似 `sha256-<hex>` 的稳定 ID。
- `J2mePackageImporter`：合并 JAD 元数据、manifest 元数据、文件名兜底信息和生成的 ID，输出包草稿。
- `ImportResult` 和 `ImportError`：表达可预期的导入结果，避免 Android 层直接处理零散底层异常。

现有触控类继续保留在 `j2me-core`，包括 `TouchAdaptationEngine`、`TouchGestureEngine` 和 `J2meRuntimeBridge`。

## Android App 设计

`app` 模块成为一个简单游戏容器：

- 主界面展示空状态或游戏列表。
- 导入按钮调用 Android Storage Access Framework 选择 `.jar`。
- 选择 JAR 后，App 提供一个可跳过的 `.jad` 选择步骤。
- `GameLibraryRepository` 将文件复制到 `files/games/<gameId>/`。
- `GameLibraryRepository` 维护 `files/game-library.json`。
- 点击游戏后打开当前的 `GameSurfaceView`。
- 占位游戏画面显示所选游戏的名称、厂商和版本，不再只显示通用占位文字。

Android 层负责所有平台相关工作：URI 权限、打开输入流、复制文件、私有路径、JSON 文件读写、Activity/View 组织和用户提示。

## 数据模型

`J2mePackage` 扩展为稳定的已导入游戏模型：

```java
J2mePackage {
    String id;
    String name;
    String vendor;
    String version;
    String jarPath;
    String jadPath;
    String mainMidletClass;
}
```

字段规则：

- `id`：由 JAR 内容 hash 生成。
- `name`：优先使用 JAD，其次 manifest，最后用文件名兜底。
- `vendor`：优先使用 JAD，其次 manifest，最后使用 `Unknown`。
- `version`：优先使用 JAD，其次 manifest，最后使用 `Unknown`。
- `jarPath`：app 私有目录内的相对路径，例如 `games/<id>/game.jar`。
- `jadPath`：app 私有目录内的相对路径；未导入 JAD 时为空。
- `mainMidletClass`：能从 `MIDlet-1` 解析时填写，否则为空。

JSON 索引使用 schema version：

```json
{
  "schemaVersion": 1,
  "games": [
    {
      "id": "sha256-...",
      "name": "Example Game",
      "vendor": "Vendor",
      "version": "1.0",
      "jarPath": "games/<id>/game.jar",
      "jadPath": "games/<id>/game.jad",
      "mainMidletClass": "com.example.MainMidlet",
      "importedAt": "2026-05-31T00:00:00Z",
      "profileId": null,
      "runtimeStatus": "placeholder"
    }
  ]
}
```

`profileId` 和 `runtimeStatus` 是给后续触控配置和真实 runtime 预留的字段。

## 导入流程

1. 用户点击导入。
2. Android 文件选择器选择 `.jar`。
3. App 询问是否选择可选 `.jad`。
4. App 为所选 URI 打开输入流。
5. `j2me-core` 读取 JAR manifest、可选 JAD 元数据和 JAR hash。
6. `j2me-core` 返回规范化包草稿或类型化导入错误。
7. App 根据生成的 ID 检查 `game-library.json` 是否已有该游戏。
8. 如果是新游戏，App 将文件复制到 `files/games/<id>/`。
9. App 将包条目写入 `files/game-library.json`。
10. 主界面刷新，并选中新导入游戏。

解析和元数据合并归 `j2me-core`。URI 处理、文件复制和 JSON 持久化归 `app`。

## 错误处理

可预期错误需要映射成清楚的用户提示：

- 非 JAR 文件：提示用户选择 J2ME `.jar` 游戏文件。
- JAR 无法读取或不是合法压缩包：提示游戏包无法读取。
- 缺少 manifest 或 JAD 元数据：允许导入，并用文件名兜底。
- JAD 与 manifest 元数据冲突：JAD 优先，manifest 作为补充。
- JAR hash 重复：提示游戏已在库中，并跳转或高亮已有条目。
- 文件复制失败：不写 JSON 索引，并清理已复制的半成品目录。
- JSON 索引损坏：备份为 `.bak`，重建空库，并提示用户。

## 界面行为

首版界面保持简单：

- 空库：显示导入按钮和一句短提示。
- 游戏列表：显示名称、厂商、版本和导入时间。
- 点击游戏：打开占位运行页。
- 游戏菜单或长按：删除游戏。
- 导入成功：回到列表并高亮新游戏。
- 占位运行页：显示所选游戏元数据，并保留现有触控叠层。

首版不做搜索、分类、封面图或完整 profile 编辑器。

## Runtime 边界

首版不执行 MIDlet，但要保留未来 runtime 接入路径：

- 启动游戏应经过会话边界，不要把占位 UI 写死到所有流程里。
- 输入继续通过 `J2meRuntimeBridge`。
- Android UI 不直接了解 MIDlet 内部实现。

以后接入真实 runtime 时，可以在同一会话边界后替换占位 bridge。

## 测试方案

`j2me-core` 单元测试：

- JAD parser 覆盖正常字段、空行、大小写差异和缺字段。
- JAR manifest reader 覆盖正常 JAR、无 manifest JAR 和损坏 JAR。
- importer 覆盖 JAD 优先、manifest 补充和文件名兜底。
- ID generator 覆盖同一 JAR 稳定、不同 JAR 不同。
- 现有触控引擎继续覆盖按下、移动、抬起、取消和多指行为。

`app` 验证：

- Repository 能读写 `game-library.json`。
- 能检测重复导入。
- 删除游戏时同时删除文件和索引条目。
- 用 Android 模拟器或真机手动验证文件选择、导入、列表刷新和占位启动页。

## 验收标准

- 用户可以导入带 JAD 或不带 JAD 的 JAR。
- 导入文件保存到 app 私有目录 `files/games/<id>/`。
- `files/game-library.json` 保存稳定游戏库条目。
- 重复导入同一个 JAR 不会创建第二个条目。
- 游戏列表在 App 重启后仍然存在。
- 选择游戏后打开占位会话，并展示该游戏的元数据。
- `j2me-core` 不引入 Android API import。
