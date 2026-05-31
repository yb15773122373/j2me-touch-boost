# 统一容器 App Implementation Plan

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development (recommended) or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** 构建统一容器 App 首版，让用户可以导入 `.jar` 和可选 `.jad`，保存到游戏库，并从列表进入占位运行页。

**Architecture:** `j2me-core` 保持纯 Java，负责 JAD/JAR 元数据解析、稳定 ID 和导入归一化；`app` 负责 Android 文件选择、私有存储、JSON 索引、列表 UI 和占位游戏会话。真实 J2ME runtime 不在本计划内，但启动路径继续保留 `J2meRuntimeBridge` 边界。

**Tech Stack:** Java 8, Android SDK 35, Gradle Kotlin DSL, Android Storage Access Framework, `org.json`, JUnit 4.

---

## 文件结构

- Modify: `j2me-core/build.gradle.kts`
  - 加入 JUnit 4 单元测试依赖。
- Modify: `j2me-core/src/main/java/com/touchboost/core/J2mePackage.java`
  - 扩展已导入游戏模型，新增 `mainMidletClass`。
- Create: `j2me-core/src/main/java/com/touchboost/core/JadParser.java`
  - 解析 JAD 文本元数据。
- Create: `j2me-core/src/main/java/com/touchboost/core/JarManifestReader.java`
  - 从 JAR 读取 `META-INF/MANIFEST.MF`。
- Create: `j2me-core/src/main/java/com/touchboost/core/GameIdGenerator.java`
  - 基于 JAR 字节生成 `sha256-<hex>` ID。
- Create: `j2me-core/src/main/java/com/touchboost/core/ImportError.java`
  - 定义导入错误类型。
- Create: `j2me-core/src/main/java/com/touchboost/core/ImportResult.java`
  - 表达导入成功或失败。
- Create: `j2me-core/src/main/java/com/touchboost/core/J2mePackageDraft.java`
  - 表达核心层生成、尚未落盘的包草稿。
- Create: `j2me-core/src/main/java/com/touchboost/core/J2mePackageImporter.java`
  - 合并 JAD、manifest、文件名和 ID。
- Create: `j2me-core/src/test/java/com/touchboost/core/*Test.java`
  - 核心解析、ID、导入合并测试。
- Create: `app/src/main/java/com/touchboost/j2me/GameLibraryEntry.java`
  - Android 层游戏库条目，包含导入时间、profile/runtime 预留字段。
- Create: `app/src/main/java/com/touchboost/j2me/GameLibraryRepository.java`
  - 管理 `files/game-library.json` 和 `files/games/<id>/`。
- Create: `app/src/main/java/com/touchboost/j2me/GameLibraryView.java`
  - 纯 Android View 游戏库列表。
- Modify: `app/src/main/java/com/touchboost/j2me/MainActivity.java`
  - 从直接进入运行页改为显示游戏库、处理文件选择和启动游戏。
- Modify: `app/src/main/java/com/touchboost/j2me/GameSurfaceView.java`
  - 接收可选 `J2mePackage`，显示游戏元数据。
- Modify: `app/src/main/java/com/touchboost/j2me/TouchControlOverlay.java`
  - 保持现有行为，不做功能扩展；只在需要时适配构造调用。
- Modify: `app/src/main/res/values/strings.xml`
  - 增加导入、空库、错误提示字符串。

---

### Task 1: 核心测试基础和包模型

**Files:**
- Modify: `j2me-core/build.gradle.kts`
- Modify: `j2me-core/src/main/java/com/touchboost/core/J2mePackage.java`
- Test: `j2me-core/src/test/java/com/touchboost/core/J2mePackageTest.java`

- [ ] **Step 1: 写失败测试**

Create `j2me-core/src/test/java/com/touchboost/core/J2mePackageTest.java`:

```java
package com.touchboost.core;

import org.junit.Test;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNull;

public class J2mePackageTest {
    @Test
    public void storesImportedGameMetadata() {
        J2mePackage pkg = new J2mePackage(
                "sha256-abc",
                "Snake",
                "Nokia",
                "1.0",
                "games/sha256-abc/game.jar",
                "games/sha256-abc/game.jad",
                "com.example.SnakeMidlet"
        );

        assertEquals("sha256-abc", pkg.id);
        assertEquals("Snake", pkg.name);
        assertEquals("Nokia", pkg.vendor);
        assertEquals("1.0", pkg.version);
        assertEquals("games/sha256-abc/game.jar", pkg.jarPath);
        assertEquals("games/sha256-abc/game.jad", pkg.jadPath);
        assertEquals("com.example.SnakeMidlet", pkg.mainMidletClass);
    }

    @Test
    public void allowsMissingJadAndMidletClass() {
        J2mePackage pkg = new J2mePackage(
                "sha256-def",
                "Game",
                "Unknown",
                "Unknown",
                "games/sha256-def/game.jar",
                null,
                null
        );

        assertNull(pkg.jadPath);
        assertNull(pkg.mainMidletClass);
    }
}
```

- [ ] **Step 2: 运行测试确认失败**

Run: `gradle :j2me-core:test --tests com.touchboost.core.J2mePackageTest`

Expected: FAIL because JUnit dependency or the new constructor is missing.

- [ ] **Step 3: 添加 JUnit 依赖**

Modify `j2me-core/build.gradle.kts`:

```kotlin
plugins {
    `java-library`
}

java {
    sourceCompatibility = JavaVersion.VERSION_1_8
    targetCompatibility = JavaVersion.VERSION_1_8
}

dependencies {
    testImplementation("junit:junit:4.13.2")
}
```

- [ ] **Step 4: 扩展包模型**

Replace `j2me-core/src/main/java/com/touchboost/core/J2mePackage.java`:

```java
package com.touchboost.core;

public class J2mePackage {
    public final String id;
    public final String name;
    public final String vendor;
    public final String version;
    public final String jarPath;
    public final String jadPath;
    public final String mainMidletClass;

    public J2mePackage(
            String id,
            String name,
            String vendor,
            String version,
            String jarPath,
            String jadPath,
            String mainMidletClass
    ) {
        this.id = id;
        this.name = name;
        this.vendor = vendor;
        this.version = version;
        this.jarPath = jarPath;
        this.jadPath = jadPath;
        this.mainMidletClass = mainMidletClass;
    }
}
```

- [ ] **Step 5: 运行测试确认通过**

Run: `gradle :j2me-core:test --tests com.touchboost.core.J2mePackageTest`

Expected: PASS.

- [ ] **Step 6: 提交**

```bash
git add j2me-core/build.gradle.kts j2me-core/src/main/java/com/touchboost/core/J2mePackage.java j2me-core/src/test/java/com/touchboost/core/J2mePackageTest.java
git commit -m "feat: expand j2me package model"
```

If this directory is still not a git repository, skip the commit and record the skipped commit in the implementation notes.

---

### Task 2: JAD 解析器

**Files:**
- Create: `j2me-core/src/main/java/com/touchboost/core/JadParser.java`
- Test: `j2me-core/src/test/java/com/touchboost/core/JadParserTest.java`

- [ ] **Step 1: 写失败测试**

Create `j2me-core/src/test/java/com/touchboost/core/JadParserTest.java`:

```java
package com.touchboost.core;

import org.junit.Test;

import java.io.ByteArrayInputStream;
import java.nio.charset.StandardCharsets;
import java.util.Map;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;

public class JadParserTest {
    @Test
    public void parsesCommonMidletFieldsCaseInsensitively() throws Exception {
        String jad = ""
                + "MIDlet-Name: Bounce\n"
                + "midlet-vendor: Nokia\n"
                + "MIDlet-Version: 1.2\n"
                + "MIDlet-1: Bounce, /icon.png, com.nokia.Bounce\n";

        Map<String, String> metadata = new JadParser().parse(stream(jad));

        assertEquals("Bounce", metadata.get("midlet-name"));
        assertEquals("Nokia", metadata.get("midlet-vendor"));
        assertEquals("1.2", metadata.get("midlet-version"));
        assertEquals("Bounce, /icon.png, com.nokia.Bounce", metadata.get("midlet-1"));
    }

    @Test
    public void ignoresBlankAndInvalidLines() throws Exception {
        String jad = "\n"
                + "MIDlet-Name: Space Impact\n"
                + "not a key value line\n"
                + "MIDlet-Version: 2.0\n";

        Map<String, String> metadata = new JadParser().parse(stream(jad));

        assertEquals("Space Impact", metadata.get("midlet-name"));
        assertEquals("2.0", metadata.get("midlet-version"));
        assertFalse(metadata.containsKey("not a key value line"));
    }

    @Test
    public void joinsContinuationLinesWithSpaces() throws Exception {
        String jad = ""
                + "MIDlet-Description: First line\n"
                + " second line\n";

        Map<String, String> metadata = new JadParser().parse(stream(jad));

        assertEquals("First line second line", metadata.get("midlet-description"));
    }

    private ByteArrayInputStream stream(String text) {
        return new ByteArrayInputStream(text.getBytes(StandardCharsets.UTF_8));
    }
}
```

- [ ] **Step 2: 运行测试确认失败**

Run: `gradle :j2me-core:test --tests com.touchboost.core.JadParserTest`

Expected: FAIL with `cannot find symbol: class JadParser`.

- [ ] **Step 3: 实现 JAD 解析器**

Create `j2me-core/src/main/java/com/touchboost/core/JadParser.java`:

```java
package com.touchboost.core;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.LinkedHashMap;
import java.util.Locale;
import java.util.Map;

public class JadParser {
    public Map<String, String> parse(InputStream inputStream) throws IOException {
        Map<String, String> metadata = new LinkedHashMap<>();
        BufferedReader reader = new BufferedReader(new InputStreamReader(inputStream, StandardCharsets.UTF_8));
        String currentKey = null;
        String line;

        while ((line = reader.readLine()) != null) {
            if (line.trim().isEmpty()) {
                currentKey = null;
                continue;
            }

            if ((line.startsWith(" ") || line.startsWith("\t")) && currentKey != null) {
                String currentValue = metadata.get(currentKey);
                metadata.put(currentKey, currentValue + " " + line.trim());
                continue;
            }

            int colonIndex = line.indexOf(':');
            if (colonIndex <= 0) {
                currentKey = null;
                continue;
            }

            String key = line.substring(0, colonIndex).trim().toLowerCase(Locale.US);
            String value = line.substring(colonIndex + 1).trim();
            metadata.put(key, value);
            currentKey = key;
        }

        return metadata;
    }
}
```

- [ ] **Step 4: 运行测试确认通过**

Run: `gradle :j2me-core:test --tests com.touchboost.core.JadParserTest`

Expected: PASS.

- [ ] **Step 5: 提交**

```bash
git add j2me-core/src/main/java/com/touchboost/core/JadParser.java j2me-core/src/test/java/com/touchboost/core/JadParserTest.java
git commit -m "feat: parse jad metadata"
```

If this directory is still not a git repository, skip the commit and record the skipped commit in the implementation notes.

---

### Task 3: JAR manifest 读取和游戏 ID

**Files:**
- Create: `j2me-core/src/main/java/com/touchboost/core/JarManifestReader.java`
- Create: `j2me-core/src/main/java/com/touchboost/core/GameIdGenerator.java`
- Test: `j2me-core/src/test/java/com/touchboost/core/JarManifestReaderTest.java`
- Test: `j2me-core/src/test/java/com/touchboost/core/GameIdGeneratorTest.java`

- [ ] **Step 1: 写 manifest 失败测试**

Create `j2me-core/src/test/java/com/touchboost/core/JarManifestReaderTest.java`:

```java
package com.touchboost.core;

import org.junit.Test;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.util.Map;
import java.util.jar.Attributes;
import java.util.jar.JarEntry;
import java.util.jar.JarOutputStream;
import java.util.jar.Manifest;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

public class JarManifestReaderTest {
    @Test
    public void readsMidletFieldsFromManifest() throws Exception {
        Manifest manifest = new Manifest();
        Attributes attrs = manifest.getMainAttributes();
        attrs.put(Attributes.Name.MANIFEST_VERSION, "1.0");
        attrs.putValue("MIDlet-Name", "Racing");
        attrs.putValue("MIDlet-Vendor", "Vendor");
        attrs.putValue("MIDlet-Version", "3.0");
        attrs.putValue("MIDlet-1", "Racing, /icon.png, game.Main");

        Map<String, String> metadata = new JarManifestReader().read(new ByteArrayInputStream(jarWithManifest(manifest)));

        assertEquals("Racing", metadata.get("midlet-name"));
        assertEquals("Vendor", metadata.get("midlet-vendor"));
        assertEquals("3.0", metadata.get("midlet-version"));
        assertEquals("Racing, /icon.png, game.Main", metadata.get("midlet-1"));
    }

    @Test
    public void returnsEmptyMetadataWhenManifestIsMissing() throws Exception {
        Map<String, String> metadata = new JarManifestReader().read(new ByteArrayInputStream(jarWithoutManifest()));

        assertTrue(metadata.isEmpty());
    }

    private byte[] jarWithManifest(Manifest manifest) throws Exception {
        ByteArrayOutputStream output = new ByteArrayOutputStream();
        JarOutputStream jar = new JarOutputStream(output, manifest);
        jar.putNextEntry(new JarEntry("game/Main.class"));
        jar.write(new byte[] {1, 2, 3});
        jar.closeEntry();
        jar.close();
        return output.toByteArray();
    }

    private byte[] jarWithoutManifest() throws Exception {
        ByteArrayOutputStream output = new ByteArrayOutputStream();
        JarOutputStream jar = new JarOutputStream(output);
        jar.putNextEntry(new JarEntry("game/Main.class"));
        jar.write(new byte[] {1, 2, 3});
        jar.closeEntry();
        jar.close();
        return output.toByteArray();
    }
}
```

- [ ] **Step 2: 写 ID 失败测试**

Create `j2me-core/src/test/java/com/touchboost/core/GameIdGeneratorTest.java`:

```java
package com.touchboost.core;

import org.junit.Test;

import java.io.ByteArrayInputStream;
import java.nio.charset.StandardCharsets;

import static org.junit.Assert.assertNotEquals;
import static org.junit.Assert.assertTrue;
import static org.junit.Assert.assertEquals;

public class GameIdGeneratorTest {
    @Test
    public void generatesStableSha256Id() throws Exception {
        GameIdGenerator generator = new GameIdGenerator();

        String first = generator.generate(new ByteArrayInputStream(bytes("same jar")));
        String second = generator.generate(new ByteArrayInputStream(bytes("same jar")));

        assertEquals(first, second);
        assertTrue(first.startsWith("sha256-"));
        assertEquals("sha256-".length() + 64, first.length());
    }

    @Test
    public void differentContentGeneratesDifferentIds() throws Exception {
        GameIdGenerator generator = new GameIdGenerator();

        String first = generator.generate(new ByteArrayInputStream(bytes("one")));
        String second = generator.generate(new ByteArrayInputStream(bytes("two")));

        assertNotEquals(first, second);
    }

    private byte[] bytes(String text) {
        return text.getBytes(StandardCharsets.UTF_8);
    }
}
```

- [ ] **Step 3: 运行测试确认失败**

Run: `gradle :j2me-core:test --tests com.touchboost.core.JarManifestReaderTest --tests com.touchboost.core.GameIdGeneratorTest`

Expected: FAIL because `JarManifestReader` and `GameIdGenerator` do not exist.

- [ ] **Step 4: 实现 manifest 读取器**

Create `j2me-core/src/main/java/com/touchboost/core/JarManifestReader.java`:

```java
package com.touchboost.core;

import java.io.IOException;
import java.io.InputStream;
import java.util.LinkedHashMap;
import java.util.Locale;
import java.util.Map;
import java.util.jar.Attributes;
import java.util.jar.JarInputStream;
import java.util.jar.Manifest;

public class JarManifestReader {
    public Map<String, String> read(InputStream jarInputStream) throws IOException {
        JarInputStream jar = new JarInputStream(jarInputStream);
        Manifest manifest = jar.getManifest();
        Map<String, String> metadata = new LinkedHashMap<>();
        if (manifest == null) {
            return metadata;
        }

        Attributes attributes = manifest.getMainAttributes();
        for (Map.Entry<Object, Object> entry : attributes.entrySet()) {
            String key = entry.getKey().toString().toLowerCase(Locale.US);
            String value = entry.getValue().toString();
            metadata.put(key, value);
        }
        return metadata;
    }
}
```

- [ ] **Step 5: 实现 ID 生成器**

Create `j2me-core/src/main/java/com/touchboost/core/GameIdGenerator.java`:

```java
package com.touchboost.core;

import java.io.IOException;
import java.io.InputStream;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;

public class GameIdGenerator {
    public String generate(InputStream inputStream) throws IOException {
        MessageDigest digest = sha256();
        byte[] buffer = new byte[8192];
        int read;
        while ((read = inputStream.read(buffer)) != -1) {
            digest.update(buffer, 0, read);
        }
        return "sha256-" + toHex(digest.digest());
    }

    private MessageDigest sha256() {
        try {
            return MessageDigest.getInstance("SHA-256");
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException("SHA-256 is not available", e);
        }
    }

    private String toHex(byte[] bytes) {
        StringBuilder builder = new StringBuilder(bytes.length * 2);
        for (byte value : bytes) {
            builder.append(String.format("%02x", value & 0xff));
        }
        return builder.toString();
    }
}
```

- [ ] **Step 6: 运行测试确认通过**

Run: `gradle :j2me-core:test --tests com.touchboost.core.JarManifestReaderTest --tests com.touchboost.core.GameIdGeneratorTest`

Expected: PASS.

- [ ] **Step 7: 提交**

```bash
git add j2me-core/src/main/java/com/touchboost/core/JarManifestReader.java j2me-core/src/main/java/com/touchboost/core/GameIdGenerator.java j2me-core/src/test/java/com/touchboost/core/JarManifestReaderTest.java j2me-core/src/test/java/com/touchboost/core/GameIdGeneratorTest.java
git commit -m "feat: read jar metadata and generate game ids"
```

If this directory is still not a git repository, skip the commit and record the skipped commit in the implementation notes.

---

### Task 4: 导入归一化

**Files:**
- Create: `j2me-core/src/main/java/com/touchboost/core/ImportError.java`
- Create: `j2me-core/src/main/java/com/touchboost/core/ImportResult.java`
- Create: `j2me-core/src/main/java/com/touchboost/core/J2mePackageDraft.java`
- Create: `j2me-core/src/main/java/com/touchboost/core/J2mePackageImporter.java`
- Test: `j2me-core/src/test/java/com/touchboost/core/J2mePackageImporterTest.java`

- [ ] **Step 1: 写失败测试**

Create `j2me-core/src/test/java/com/touchboost/core/J2mePackageImporterTest.java`:

```java
package com.touchboost.core;

import org.junit.Test;

import java.io.ByteArrayInputStream;
import java.nio.charset.StandardCharsets;
import java.util.LinkedHashMap;
import java.util.Map;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

public class J2mePackageImporterTest {
    @Test
    public void jadMetadataWinsOverManifest() {
        Map<String, String> manifest = new LinkedHashMap<>();
        manifest.put("midlet-name", "Manifest Name");
        manifest.put("midlet-vendor", "Manifest Vendor");
        manifest.put("midlet-version", "1.0");
        manifest.put("midlet-1", "Manifest, /icon.png, manifest.Main");

        Map<String, String> jad = new LinkedHashMap<>();
        jad.put("midlet-name", "Jad Name");
        jad.put("midlet-vendor", "Jad Vendor");

        ImportResult result = new J2mePackageImporter().importPackage(
                "sha256-abc",
                "game.jar",
                manifest,
                jad
        );

        assertTrue(result.isSuccess());
        assertEquals("Jad Name", result.packageDraft.name);
        assertEquals("Jad Vendor", result.packageDraft.vendor);
        assertEquals("1.0", result.packageDraft.version);
        assertEquals("manifest.Main", result.packageDraft.mainMidletClass);
    }

    @Test
    public void usesFilenameAndUnknownFallbacks() {
        ImportResult result = new J2mePackageImporter().importPackage(
                "sha256-def",
                "space-impact.jar",
                new LinkedHashMap<String, String>(),
                null
        );

        assertTrue(result.isSuccess());
        assertEquals("space-impact", result.packageDraft.name);
        assertEquals("Unknown", result.packageDraft.vendor);
        assertEquals("Unknown", result.packageDraft.version);
        assertNull(result.packageDraft.mainMidletClass);
    }

    @Test
    public void rejectsEmptyId() {
        ImportResult result = new J2mePackageImporter().importPackage(
                "",
                "game.jar",
                new LinkedHashMap<String, String>(),
                null
        );

        assertEquals(ImportError.INVALID_PACKAGE, result.error);
    }
}
```

- [ ] **Step 2: 运行测试确认失败**

Run: `gradle :j2me-core:test --tests com.touchboost.core.J2mePackageImporterTest`

Expected: FAIL because importer types do not exist.

- [ ] **Step 3: 定义错误枚举**

Create `j2me-core/src/main/java/com/touchboost/core/ImportError.java`:

```java
package com.touchboost.core;

public enum ImportError {
    NOT_A_JAR,
    UNREADABLE_JAR,
    INVALID_PACKAGE
}
```

- [ ] **Step 4: 定义导入结果**

Create `j2me-core/src/main/java/com/touchboost/core/ImportResult.java`:

```java
package com.touchboost.core;

public class ImportResult {
    public final J2mePackageDraft packageDraft;
    public final ImportError error;

    private ImportResult(J2mePackageDraft packageDraft, ImportError error) {
        this.packageDraft = packageDraft;
        this.error = error;
    }

    public static ImportResult success(J2mePackageDraft packageDraft) {
        return new ImportResult(packageDraft, null);
    }

    public static ImportResult failure(ImportError error) {
        return new ImportResult(null, error);
    }

    public boolean isSuccess() {
        return packageDraft != null;
    }
}
```

- [ ] **Step 5: 定义包草稿**

Create `j2me-core/src/main/java/com/touchboost/core/J2mePackageDraft.java`:

```java
package com.touchboost.core;

public class J2mePackageDraft {
    public final String id;
    public final String name;
    public final String vendor;
    public final String version;
    public final String mainMidletClass;

    public J2mePackageDraft(String id, String name, String vendor, String version, String mainMidletClass) {
        this.id = id;
        this.name = name;
        this.vendor = vendor;
        this.version = version;
        this.mainMidletClass = mainMidletClass;
    }
}
```

- [ ] **Step 6: 实现导入合并器**

Create `j2me-core/src/main/java/com/touchboost/core/J2mePackageImporter.java`:

```java
package com.touchboost.core;

import java.util.Locale;
import java.util.Map;

public class J2mePackageImporter {
    public ImportResult importPackage(
            String id,
            String jarFileName,
            Map<String, String> manifestMetadata,
            Map<String, String> jadMetadata
    ) {
        if (id == null || id.trim().isEmpty()) {
            return ImportResult.failure(ImportError.INVALID_PACKAGE);
        }

        String name = firstNonEmpty(
                value(jadMetadata, "midlet-name"),
                value(manifestMetadata, "midlet-name"),
                stripJarExtension(jarFileName)
        );
        String vendor = firstNonEmpty(
                value(jadMetadata, "midlet-vendor"),
                value(manifestMetadata, "midlet-vendor"),
                "Unknown"
        );
        String version = firstNonEmpty(
                value(jadMetadata, "midlet-version"),
                value(manifestMetadata, "midlet-version"),
                "Unknown"
        );
        String midletClass = parseMidletClass(firstNonEmpty(
                value(jadMetadata, "midlet-1"),
                value(manifestMetadata, "midlet-1"),
                null
        ));

        return ImportResult.success(new J2mePackageDraft(id, name, vendor, version, midletClass));
    }

    private String value(Map<String, String> metadata, String key) {
        if (metadata == null) {
            return null;
        }
        return metadata.get(key.toLowerCase(Locale.US));
    }

    private String firstNonEmpty(String first, String second, String third) {
        if (first != null && !first.trim().isEmpty()) {
            return first.trim();
        }
        if (second != null && !second.trim().isEmpty()) {
            return second.trim();
        }
        if (third != null && !third.trim().isEmpty()) {
            return third.trim();
        }
        return null;
    }

    private String stripJarExtension(String fileName) {
        if (fileName == null || fileName.trim().isEmpty()) {
            return "Unknown";
        }
        String trimmed = fileName.trim();
        if (trimmed.toLowerCase(Locale.US).endsWith(".jar")) {
            return trimmed.substring(0, trimmed.length() - 4);
        }
        return trimmed;
    }

    private String parseMidletClass(String midlet1) {
        if (midlet1 == null) {
            return null;
        }
        String[] parts = midlet1.split(",");
        if (parts.length < 3) {
            return null;
        }
        String className = parts[2].trim();
        return className.isEmpty() ? null : className;
    }
}
```

- [ ] **Step 7: 运行测试确认通过**

Run: `gradle :j2me-core:test --tests com.touchboost.core.J2mePackageImporterTest`

Expected: PASS.

- [ ] **Step 8: 提交**

```bash
git add j2me-core/src/main/java/com/touchboost/core/ImportError.java j2me-core/src/main/java/com/touchboost/core/ImportResult.java j2me-core/src/main/java/com/touchboost/core/J2mePackageDraft.java j2me-core/src/main/java/com/touchboost/core/J2mePackageImporter.java j2me-core/src/test/java/com/touchboost/core/J2mePackageImporterTest.java
git commit -m "feat: normalize imported j2me package metadata"
```

If this directory is still not a git repository, skip the commit and record the skipped commit in the implementation notes.

---

### Task 5: 游戏库 JSON Repository

**Files:**
- Create: `app/src/main/java/com/touchboost/j2me/GameLibraryEntry.java`
- Create: `app/src/main/java/com/touchboost/j2me/GameLibraryRepository.java`
- Modify: `app/build.gradle.kts`

- [ ] **Step 1: 定义库条目模型**

Create `app/src/main/java/com/touchboost/j2me/GameLibraryEntry.java`:

```java
package com.touchboost.j2me;

import com.touchboost.core.J2mePackage;

public class GameLibraryEntry {
    public final J2mePackage j2mePackage;
    public final String importedAt;
    public final String profileId;
    public final String runtimeStatus;

    public GameLibraryEntry(
            J2mePackage j2mePackage,
            String importedAt,
            String profileId,
            String runtimeStatus
    ) {
        this.j2mePackage = j2mePackage;
        this.importedAt = importedAt;
        this.profileId = profileId;
        this.runtimeStatus = runtimeStatus;
    }
}
```

- [ ] **Step 2: 实现 JSON Repository**

Create `app/src/main/java/com/touchboost/j2me/GameLibraryRepository.java`:

```java
package com.touchboost.j2me;

import android.content.Context;
import android.net.Uri;

import com.touchboost.core.J2mePackage;
import com.touchboost.core.J2mePackageDraft;

import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import java.util.Locale;
import java.util.TimeZone;

public class GameLibraryRepository {
    private static final String LIBRARY_FILE = "game-library.json";
    private static final int SCHEMA_VERSION = 1;

    private final Context context;

    public GameLibraryRepository(Context context) {
        this.context = context.getApplicationContext();
    }

    public List<GameLibraryEntry> load() throws IOException {
        File file = libraryFile();
        if (!file.exists()) {
            return new ArrayList<>();
        }

        try {
            JSONObject root = new JSONObject(readUtf8(file));
            JSONArray games = root.optJSONArray("games");
            List<GameLibraryEntry> entries = new ArrayList<>();
            if (games == null) {
                return entries;
            }
            for (int i = 0; i < games.length(); i++) {
                entries.add(fromJson(games.getJSONObject(i)));
            }
            return entries;
        } catch (JSONException e) {
            backupCorruptLibrary(file);
            save(new ArrayList<GameLibraryEntry>());
            return new ArrayList<>();
        }
    }

    public boolean contains(String id) throws IOException {
        for (GameLibraryEntry entry : load()) {
            if (entry.j2mePackage.id.equals(id)) {
                return true;
            }
        }
        return false;
    }

    public GameLibraryEntry importGame(
            J2mePackageDraft draft,
            Uri jarUri,
            Uri jadUri
    ) throws IOException {
        if (contains(draft.id)) {
            return findById(draft.id);
        }

        File gameDir = new File(context.getFilesDir(), "games/" + draft.id);
        if (!gameDir.exists() && !gameDir.mkdirs()) {
            throw new IOException("Unable to create game directory: " + gameDir);
        }

        File jarFile = new File(gameDir, "game.jar");
        File jadFile = jadUri == null ? null : new File(gameDir, "game.jad");
        try {
            copyUri(jarUri, jarFile);
            if (jadUri != null) {
                copyUri(jadUri, jadFile);
            }

            String jarPath = "games/" + draft.id + "/game.jar";
            String jadPath = jadUri == null ? null : "games/" + draft.id + "/game.jad";
            J2mePackage pkg = new J2mePackage(
                    draft.id,
                    draft.name,
                    draft.vendor,
                    draft.version,
                    jarPath,
                    jadPath,
                    draft.mainMidletClass
            );
            GameLibraryEntry entry = new GameLibraryEntry(pkg, nowIso8601(), null, "placeholder");
            List<GameLibraryEntry> entries = load();
            entries.add(entry);
            save(entries);
            return entry;
        } catch (IOException e) {
            deleteRecursively(gameDir);
            throw e;
        }
    }

    public GameLibraryEntry findById(String id) throws IOException {
        for (GameLibraryEntry entry : load()) {
            if (entry.j2mePackage.id.equals(id)) {
                return entry;
            }
        }
        return null;
    }

    public void delete(String id) throws IOException {
        List<GameLibraryEntry> kept = new ArrayList<>();
        for (GameLibraryEntry entry : load()) {
            if (!entry.j2mePackage.id.equals(id)) {
                kept.add(entry);
            }
        }
        deleteRecursively(new File(context.getFilesDir(), "games/" + id));
        save(kept);
    }

    private void save(List<GameLibraryEntry> entries) throws IOException {
        try {
            JSONObject root = new JSONObject();
            root.put("schemaVersion", SCHEMA_VERSION);
            JSONArray games = new JSONArray();
            for (GameLibraryEntry entry : entries) {
                games.put(toJson(entry));
            }
            root.put("games", games);
            writeUtf8(libraryFile(), root.toString(2));
        } catch (JSONException e) {
            throw new IOException("Unable to write game library JSON", e);
        }
    }

    private JSONObject toJson(GameLibraryEntry entry) throws JSONException {
        J2mePackage pkg = entry.j2mePackage;
        JSONObject object = new JSONObject();
        object.put("id", pkg.id);
        object.put("name", pkg.name);
        object.put("vendor", pkg.vendor);
        object.put("version", pkg.version);
        object.put("jarPath", pkg.jarPath);
        object.put("jadPath", pkg.jadPath == null ? JSONObject.NULL : pkg.jadPath);
        object.put("mainMidletClass", pkg.mainMidletClass == null ? JSONObject.NULL : pkg.mainMidletClass);
        object.put("importedAt", entry.importedAt);
        object.put("profileId", entry.profileId == null ? JSONObject.NULL : entry.profileId);
        object.put("runtimeStatus", entry.runtimeStatus);
        return object;
    }

    private GameLibraryEntry fromJson(JSONObject object) {
        J2mePackage pkg = new J2mePackage(
                object.optString("id"),
                object.optString("name", "Unknown"),
                object.optString("vendor", "Unknown"),
                object.optString("version", "Unknown"),
                object.optString("jarPath"),
                object.isNull("jadPath") ? null : object.optString("jadPath"),
                object.isNull("mainMidletClass") ? null : object.optString("mainMidletClass")
        );
        return new GameLibraryEntry(
                pkg,
                object.optString("importedAt"),
                object.isNull("profileId") ? null : object.optString("profileId"),
                object.optString("runtimeStatus", "placeholder")
        );
    }

    private void copyUri(Uri uri, File target) throws IOException {
        InputStream input = context.getContentResolver().openInputStream(uri);
        if (input == null) {
            throw new IOException("Unable to open input stream: " + uri);
        }
        try {
            FileOutputStream output = new FileOutputStream(target);
            try {
                byte[] buffer = new byte[8192];
                int read;
                while ((read = input.read(buffer)) != -1) {
                    output.write(buffer, 0, read);
                }
            } finally {
                output.close();
            }
        } finally {
            input.close();
        }
    }

    private File libraryFile() {
        return new File(context.getFilesDir(), LIBRARY_FILE);
    }

    private String readUtf8(File file) throws IOException {
        FileInputStream input = new FileInputStream(file);
        try {
            ByteArrayOutputStream output = new ByteArrayOutputStream();
            byte[] buffer = new byte[4096];
            int read;
            while ((read = input.read(buffer)) != -1) {
                output.write(buffer, 0, read);
            }
            return new String(output.toByteArray(), StandardCharsets.UTF_8);
        } finally {
            input.close();
        }
    }

    private void writeUtf8(File file, String text) throws IOException {
        FileOutputStream output = new FileOutputStream(file);
        try {
            output.write(text.getBytes(StandardCharsets.UTF_8));
        } finally {
            output.close();
        }
    }

    private void backupCorruptLibrary(File file) {
        File backup = new File(file.getParentFile(), LIBRARY_FILE + ".bak");
        if (backup.exists()) {
            backup.delete();
        }
        file.renameTo(backup);
    }

    private void deleteRecursively(File file) {
        if (!file.exists()) {
            return;
        }
        if (file.isDirectory()) {
            File[] children = file.listFiles();
            if (children != null) {
                for (File child : children) {
                    deleteRecursively(child);
                }
            }
        }
        file.delete();
    }

    private String nowIso8601() {
        SimpleDateFormat format = new SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss'Z'", Locale.US);
        format.setTimeZone(TimeZone.getTimeZone("UTC"));
        return format.format(new Date());
    }
}
```

- [ ] **Step 3: 确认无需新增外部 JSON 依赖**

`org.json` is available from Android SDK for app code. Do not add a JSON dependency unless compilation proves it is needed.

- [ ] **Step 4: 编译 app 确认 Repository 类型通过**

Run: `gradle :app:compileDebugJavaWithJavac`

Expected: PASS or only failures from later missing UI wiring if this task is implemented together with Task 6. If it fails on `org.json`, add no dependency yet; first confirm the command is compiling Android app code, not plain JVM tests.

- [ ] **Step 5: 提交**

```bash
git add app/src/main/java/com/touchboost/j2me/GameLibraryEntry.java app/src/main/java/com/touchboost/j2me/GameLibraryRepository.java
git commit -m "feat: add game library repository"
```

If this directory is still not a git repository, skip the commit and record the skipped commit in the implementation notes.

---

### Task 6: 游戏库界面

**Files:**
- Create: `app/src/main/java/com/touchboost/j2me/GameLibraryView.java`
- Modify: `app/src/main/res/values/strings.xml`

- [ ] **Step 1: 增加字符串资源**

Modify `app/src/main/res/values/strings.xml`:

```xml
<resources>
    <string name="app_name">J2ME Touch Boost</string>
    <string name="import_game">导入游戏</string>
    <string name="empty_library">还没有导入 J2ME 游戏</string>
    <string name="delete_game">删除</string>
    <string name="unknown_vendor">Unknown</string>
</resources>
```

- [ ] **Step 2: 创建游戏库 View**

Create `app/src/main/java/com/touchboost/j2me/GameLibraryView.java`:

```java
package com.touchboost.j2me;

import android.content.Context;
import android.graphics.Color;
import android.view.Gravity;
import android.view.View;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

import java.util.List;

public class GameLibraryView extends LinearLayout {
    public interface Listener {
        void onImportClicked();

        void onGameClicked(GameLibraryEntry entry);

        void onGameDeleteRequested(GameLibraryEntry entry);
    }

    private final Listener listener;

    public GameLibraryView(Context context, Listener listener) {
        super(context);
        this.listener = listener;
        setOrientation(VERTICAL);
        setBackgroundColor(Color.rgb(18, 25, 33));
        setPadding(dp(20), dp(24), dp(20), dp(20));
    }

    public void render(List<GameLibraryEntry> entries) {
        removeAllViews();
        addHeader();
        if (entries.isEmpty()) {
            addEmptyState();
            return;
        }
        addGameList(entries);
    }

    private void addHeader() {
        LinearLayout header = new LinearLayout(getContext());
        header.setOrientation(HORIZONTAL);
        header.setGravity(Gravity.CENTER_VERTICAL);

        TextView title = text("J2ME Touch Boost", 24, Color.rgb(235, 241, 245));
        LinearLayout.LayoutParams titleParams = new LinearLayout.LayoutParams(0, LayoutParams.WRAP_CONTENT, 1f);
        header.addView(title, titleParams);

        Button importButton = new Button(getContext());
        importButton.setText("导入游戏");
        importButton.setOnClickListener(new OnClickListener() {
            @Override
            public void onClick(View v) {
                listener.onImportClicked();
            }
        });
        header.addView(importButton);
        addView(header, new LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.WRAP_CONTENT));
    }

    private void addEmptyState() {
        TextView empty = text("还没有导入 J2ME 游戏", 18, Color.rgb(190, 202, 214));
        empty.setGravity(Gravity.CENTER);
        addView(empty, new LayoutParams(LayoutParams.MATCH_PARENT, 0, 1f));
    }

    private void addGameList(List<GameLibraryEntry> entries) {
        ScrollView scrollView = new ScrollView(getContext());
        LinearLayout list = new LinearLayout(getContext());
        list.setOrientation(VERTICAL);
        list.setPadding(0, dp(18), 0, 0);
        scrollView.addView(list);

        for (final GameLibraryEntry entry : entries) {
            list.addView(gameRow(entry));
        }
        addView(scrollView, new LayoutParams(LayoutParams.MATCH_PARENT, 0, 1f));
    }

    private View gameRow(final GameLibraryEntry entry) {
        LinearLayout row = new LinearLayout(getContext());
        row.setOrientation(VERTICAL);
        row.setPadding(dp(16), dp(14), dp(16), dp(14));
        row.setBackgroundColor(Color.rgb(29, 39, 50));
        row.setClickable(true);
        row.setOnClickListener(new OnClickListener() {
            @Override
            public void onClick(View v) {
                listener.onGameClicked(entry);
            }
        });
        row.setOnLongClickListener(new OnLongClickListener() {
            @Override
            public boolean onLongClick(View v) {
                listener.onGameDeleteRequested(entry);
                return true;
            }
        });

        row.addView(text(entry.j2mePackage.name, 20, Color.WHITE));
        row.addView(text(entry.j2mePackage.vendor + " · " + entry.j2mePackage.version, 14, Color.rgb(170, 184, 198)));
        row.addView(text("导入时间 " + entry.importedAt, 12, Color.rgb(126, 142, 158)));

        LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.WRAP_CONTENT);
        params.setMargins(0, 0, 0, dp(10));
        row.setLayoutParams(params);
        return row;
    }

    private TextView text(String value, int sp, int color) {
        TextView textView = new TextView(getContext());
        textView.setText(value);
        textView.setTextSize(sp);
        textView.setTextColor(color);
        return textView;
    }

    private int dp(int value) {
        return (int) (value * getResources().getDisplayMetrics().density + 0.5f);
    }
}
```

- [ ] **Step 3: 编译确认 View 通过**

Run: `gradle :app:compileDebugJavaWithJavac`

Expected: PASS if Task 5 and this task are implemented together.

- [ ] **Step 4: 提交**

```bash
git add app/src/main/java/com/touchboost/j2me/GameLibraryView.java app/src/main/res/values/strings.xml
git commit -m "feat: add game library view"
```

If this directory is still not a git repository, skip the commit and record the skipped commit in the implementation notes.

---

### Task 7: MainActivity 导入流程

**Files:**
- Modify: `app/src/main/java/com/touchboost/j2me/MainActivity.java`

- [ ] **Step 1: 替换 MainActivity**

Replace `app/src/main/java/com/touchboost/j2me/MainActivity.java`:

```java
package com.touchboost.j2me;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.DialogInterface;
import android.content.Intent;
import android.net.Uri;
import android.os.Bundle;
import android.provider.OpenableColumns;
import android.database.Cursor;
import android.view.Window;
import android.view.WindowInsets;
import android.view.WindowInsetsController;
import android.view.WindowManager;
import android.widget.Toast;

import com.touchboost.core.GameIdGenerator;
import com.touchboost.core.ImportResult;
import com.touchboost.core.J2mePackageDraft;
import com.touchboost.core.J2mePackageImporter;
import com.touchboost.core.JadParser;
import com.touchboost.core.JarManifestReader;
import com.touchboost.core.J2meRuntimeBridge;

import java.io.InputStream;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

public class MainActivity extends Activity implements GameLibraryView.Listener {
    private static final int REQUEST_JAR = 1001;
    private static final int REQUEST_JAD = 1002;

    private GameLibraryRepository repository;
    private GameLibraryView libraryView;
    private Uri pendingJarUri;
    private J2mePackageDraft pendingDraft;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        requestWindowFeature(Window.FEATURE_NO_TITLE);
        getWindow().setFlags(
                WindowManager.LayoutParams.FLAG_FULLSCREEN,
                WindowManager.LayoutParams.FLAG_FULLSCREEN
        );

        repository = new GameLibraryRepository(this);
        libraryView = new GameLibraryView(this, this);
        setContentView(libraryView);
        refreshLibrary();
    }

    @Override
    public void onImportClicked() {
        Intent intent = new Intent(Intent.ACTION_OPEN_DOCUMENT);
        intent.addCategory(Intent.CATEGORY_OPENABLE);
        intent.setType("*/*");
        startActivityForResult(intent, REQUEST_JAR);
    }

    @Override
    public void onGameClicked(GameLibraryEntry entry) {
        J2meRuntimeBridge runtimeBridge = new LoggingRuntimeBridge();
        setContentView(new GameSurfaceView(this, runtimeBridge, entry.j2mePackage));
    }

    @Override
    public void onGameDeleteRequested(final GameLibraryEntry entry) {
        new AlertDialog.Builder(this)
                .setTitle("删除游戏")
                .setMessage("确定删除 " + entry.j2mePackage.name + "？")
                .setPositiveButton("删除", new DialogInterface.OnClickListener() {
                    @Override
                    public void onClick(DialogInterface dialog, int which) {
                        try {
                            repository.delete(entry.j2mePackage.id);
                            refreshLibrary();
                        } catch (Exception e) {
                            showError("删除失败");
                        }
                    }
                })
                .setNegativeButton("取消", null)
                .show();
    }

    @Override
    protected void onActivityResult(int requestCode, int resultCode, Intent data) {
        super.onActivityResult(requestCode, resultCode, data);
        if (resultCode != RESULT_OK || data == null || data.getData() == null) {
            return;
        }

        if (requestCode == REQUEST_JAR) {
            handleJarSelected(data.getData());
        } else if (requestCode == REQUEST_JAD) {
            handleJadSelected(data.getData());
        }
    }

    private void handleJarSelected(Uri jarUri) {
        try {
            String fileName = displayName(jarUri);
            if (fileName == null || !fileName.toLowerCase().endsWith(".jar")) {
                showError("请选择 J2ME .jar 游戏文件");
                return;
            }

            String id = generateId(jarUri);
            Map<String, String> manifest = readManifest(jarUri);
            pendingDraft = new J2mePackageImporter().importPackage(
                    id,
                    fileName,
                    manifest,
                    null
            ).packageDraft;
            pendingJarUri = jarUri;

            if (repository.contains(id)) {
                showError("游戏已在库中");
                refreshLibrary();
                return;
            }

            askForOptionalJad();
        } catch (Exception e) {
            showError("游戏包无法读取");
        }
    }

    private void handleJadSelected(Uri jadUri) {
        try {
            Map<String, String> manifest = readManifest(pendingJarUri);
            Map<String, String> jad = new JadParser().parse(getContentResolver().openInputStream(jadUri));
            ImportResult result = new J2mePackageImporter().importPackage(
                    pendingDraft.id,
                    displayName(pendingJarUri),
                    manifest,
                    jad
            );
            if (!result.isSuccess()) {
                showError("导入失败");
                return;
            }
            repository.importGame(result.packageDraft, pendingJarUri, jadUri);
            clearPendingImport();
            refreshLibrary();
        } catch (Exception e) {
            showError("JAD 无法读取");
        }
    }

    private void askForOptionalJad() {
        new AlertDialog.Builder(this)
                .setTitle("选择 JAD")
                .setMessage("是否选择可选的 .jad 元数据文件？")
                .setPositiveButton("选择", new DialogInterface.OnClickListener() {
                    @Override
                    public void onClick(DialogInterface dialog, int which) {
                        Intent intent = new Intent(Intent.ACTION_OPEN_DOCUMENT);
                        intent.addCategory(Intent.CATEGORY_OPENABLE);
                        intent.setType("*/*");
                        startActivityForResult(intent, REQUEST_JAD);
                    }
                })
                .setNegativeButton("跳过", new DialogInterface.OnClickListener() {
                    @Override
                    public void onClick(DialogInterface dialog, int which) {
                        importWithoutJad();
                    }
                })
                .show();
    }

    private void importWithoutJad() {
        try {
            repository.importGame(pendingDraft, pendingJarUri, null);
            clearPendingImport();
            refreshLibrary();
        } catch (Exception e) {
            showError("导入失败");
        }
    }

    private String generateId(Uri uri) throws Exception {
        InputStream input = getContentResolver().openInputStream(uri);
        if (input == null) {
            throw new IllegalStateException("Unable to open JAR");
        }
        try {
            return new GameIdGenerator().generate(input);
        } finally {
            input.close();
        }
    }

    private Map<String, String> readManifest(Uri uri) throws Exception {
        InputStream input = getContentResolver().openInputStream(uri);
        if (input == null) {
            return new LinkedHashMap<>();
        }
        try {
            return new JarManifestReader().read(input);
        } finally {
            input.close();
        }
    }

    private void refreshLibrary() {
        try {
            List<GameLibraryEntry> entries = repository.load();
            libraryView.render(entries);
        } catch (Exception e) {
            showError("游戏库无法读取");
            libraryView.render(new java.util.ArrayList<GameLibraryEntry>());
        }
    }

    private String displayName(Uri uri) {
        Cursor cursor = getContentResolver().query(uri, null, null, null, null);
        if (cursor != null) {
            try {
                int index = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME);
                if (index >= 0 && cursor.moveToFirst()) {
                    return cursor.getString(index);
                }
            } finally {
                cursor.close();
            }
        }
        String path = uri.getLastPathSegment();
        return path == null ? "game.jar" : path;
    }

    private void clearPendingImport() {
        pendingJarUri = null;
        pendingDraft = null;
    }

    private void showError(String message) {
        Toast.makeText(this, message, Toast.LENGTH_SHORT).show();
    }

    @Override
    public void onBackPressed() {
        if (!(getWindow().getDecorView() instanceof GameLibraryView)) {
            setContentView(libraryView);
            refreshLibrary();
            return;
        }
        super.onBackPressed();
    }

    @Override
    public void onWindowFocusChanged(boolean hasFocus) {
        super.onWindowFocusChanged(hasFocus);
        if (hasFocus) {
            hideSystemBars();
        }
    }

    private void hideSystemBars() {
        if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.R) {
            WindowInsetsController controller = getWindow().getInsetsController();
            if (controller != null) {
                controller.hide(WindowInsets.Type.statusBars() | WindowInsets.Type.navigationBars());
                controller.setSystemBarsBehavior(
                        WindowInsetsController.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
                );
            }
        } else {
            getWindow().getDecorView().setSystemUiVisibility(
                    android.view.View.SYSTEM_UI_FLAG_FULLSCREEN
                            | android.view.View.SYSTEM_UI_FLAG_HIDE_NAVIGATION
                            | android.view.View.SYSTEM_UI_FLAG_IMMERSIVE_STICKY
                            | android.view.View.SYSTEM_UI_FLAG_LAYOUT_FULLSCREEN
                            | android.view.View.SYSTEM_UI_FLAG_LAYOUT_HIDE_NAVIGATION
                            | android.view.View.SYSTEM_UI_FLAG_LAYOUT_STABLE
            );
        }
    }
}
```

- [ ] **Step 2: 修正 back 判断**

The `onBackPressed` implementation above uses decor view incorrectly. Replace only `onGameClicked` and `onBackPressed` state tracking with this field and methods:

```java
private boolean showingGame;

@Override
public void onGameClicked(GameLibraryEntry entry) {
    J2meRuntimeBridge runtimeBridge = new LoggingRuntimeBridge();
    showingGame = true;
    setContentView(new GameSurfaceView(this, runtimeBridge, entry.j2mePackage));
}

@Override
public void onBackPressed() {
    if (showingGame) {
        showingGame = false;
        setContentView(libraryView);
        refreshLibrary();
        return;
    }
    super.onBackPressed();
}
```

- [ ] **Step 3: 编译确认导入流程通过**

Run: `gradle :app:compileDebugJavaWithJavac`

Expected: FAIL only because `GameSurfaceView` does not yet have the `(Context, J2meRuntimeBridge, J2mePackage)` constructor. That constructor is added in Task 8.

- [ ] **Step 4: 提交**

```bash
git add app/src/main/java/com/touchboost/j2me/MainActivity.java
git commit -m "feat: wire game import flow"
```

If this directory is still not a git repository, skip the commit and record the skipped commit in the implementation notes.

---

### Task 8: 占位运行页显示游戏元数据

**Files:**
- Modify: `app/src/main/java/com/touchboost/j2me/GameSurfaceView.java`

- [ ] **Step 1: 替换 GameSurfaceView**

Replace `app/src/main/java/com/touchboost/j2me/GameSurfaceView.java`:

```java
package com.touchboost.j2me;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.RectF;
import android.view.MotionEvent;
import android.view.View;

import com.touchboost.core.J2meKeyMapper;
import com.touchboost.core.J2mePackage;
import com.touchboost.core.J2meRuntimeBridge;

public class GameSurfaceView extends View {
    private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final TouchControlOverlay overlay;
    private final J2mePackage j2mePackage;
    private final RectF gameFrame = new RectF();

    public GameSurfaceView(Context context, J2meRuntimeBridge runtimeBridge) {
        this(context, runtimeBridge, null);
    }

    public GameSurfaceView(Context context, J2meRuntimeBridge runtimeBridge, J2mePackage j2mePackage) {
        super(context);
        this.j2mePackage = j2mePackage;
        this.overlay = new TouchControlOverlay(new J2meKeyMapper(), runtimeBridge);
        setFocusable(true);
        setKeepScreenOn(true);
    }

    @Override
    protected void onSizeChanged(int width, int height, int oldWidth, int oldHeight) {
        super.onSizeChanged(width, height, oldWidth, oldHeight);
        float targetAspect = 240f / 320f;
        float frameHeight = height * 0.92f;
        float frameWidth = frameHeight * targetAspect;

        if (frameWidth > width * 0.52f) {
            frameWidth = width * 0.52f;
            frameHeight = frameWidth / targetAspect;
        }

        float left = (width - frameWidth) / 2f;
        float top = (height - frameHeight) / 2f;
        gameFrame.set(left, top, left + frameWidth, top + frameHeight);
        overlay.layout(width, height, gameFrame);
    }

    @Override
    protected void onDraw(Canvas canvas) {
        super.onDraw(canvas);
        drawBackdrop(canvas);
        drawGamePlaceholder(canvas);
        overlay.draw(canvas);
    }

    @Override
    public boolean onTouchEvent(MotionEvent event) {
        boolean handled = overlay.onTouch(event);
        if (handled) {
            invalidate();
            return true;
        }
        return super.onTouchEvent(event);
    }

    private void drawBackdrop(Canvas canvas) {
        canvas.drawColor(Color.rgb(6, 8, 12));

        paint.setStyle(Paint.Style.FILL);
        paint.setColor(Color.rgb(18, 25, 33));
        canvas.drawRect(0, 0, getWidth(), getHeight(), paint);
    }

    private void drawGamePlaceholder(Canvas canvas) {
        paint.setStyle(Paint.Style.FILL);
        paint.setColor(Color.rgb(8, 10, 13));
        canvas.drawRoundRect(gameFrame, 6f, 6f, paint);

        paint.setStyle(Paint.Style.STROKE);
        paint.setStrokeWidth(3f);
        paint.setColor(Color.rgb(67, 78, 92));
        canvas.drawRoundRect(gameFrame, 6f, 6f, paint);

        paint.setStyle(Paint.Style.FILL);
        paint.setTextAlign(Paint.Align.CENTER);
        paint.setColor(Color.rgb(220, 230, 238));
        paint.setTextSize(26f);
        canvas.drawText(title(), gameFrame.centerX(), gameFrame.centerY() - 30f, paint);

        paint.setTextSize(16f);
        paint.setColor(Color.rgb(138, 151, 166));
        canvas.drawText(subtitle(), gameFrame.centerX(), gameFrame.centerY() + 2f, paint);

        paint.setTextSize(14f);
        canvas.drawText("runtime bridge placeholder", gameFrame.centerX(), gameFrame.centerY() + 30f, paint);
    }

    private String title() {
        return j2mePackage == null ? "J2ME SCREEN" : j2mePackage.name;
    }

    private String subtitle() {
        if (j2mePackage == null) {
            return "no game selected";
        }
        return j2mePackage.vendor + " · " + j2mePackage.version;
    }
}
```

- [ ] **Step 2: 编译确认通过**

Run: `gradle :app:compileDebugJavaWithJavac`

Expected: PASS.

- [ ] **Step 3: 提交**

```bash
git add app/src/main/java/com/touchboost/j2me/GameSurfaceView.java
git commit -m "feat: show game metadata on placeholder session"
```

If this directory is still not a git repository, skip the commit and record the skipped commit in the implementation notes.

---

### Task 9: 全量验证

**Files:**
- No new files.

- [ ] **Step 1: 运行核心测试**

Run: `gradle :j2me-core:test`

Expected: PASS.

- [ ] **Step 2: 编译 Android app**

Run: `gradle :app:assembleDebug`

Expected: PASS and debug APK generated under `app/build/outputs/apk/debug/`.

- [ ] **Step 3: 手动验证导入流程**

Use Android Studio, emulator, or device:

1. Install/run the debug app.
2. Confirm the first screen is the empty game library.
3. Tap `导入游戏`.
4. Select a `.jar`.
5. Skip `.jad`.
6. Confirm the game appears in the list with filename fallback, `Unknown` vendor, and `Unknown` version if metadata is absent.
7. Tap the game.
8. Confirm the placeholder session shows the selected game name and touch overlay.
9. Press back.
10. Confirm the library list returns.
11. Long-press the game, delete it, and confirm it disappears.

- [ ] **Step 4: 手动验证重复导入**

1. Import the same `.jar` once.
2. Import the same `.jar` again.
3. Expected: app shows `游戏已在库中` and does not add a duplicate row.

- [ ] **Step 5: 检查核心层没有 Android import**

Run: `rg "android\\." j2me-core/src/main/java`

Expected: no matches.

- [ ] **Step 6: 提交最终验证记录**

```bash
git status --short
git add .
git commit -m "test: verify container app import flow"
```

If this directory is still not a git repository, skip the commit and record the skipped commit in the implementation notes.

---

## 自检结果

- Spec coverage:
  - `.jar` 必选、`.jad` 可选：Task 7.
  - JAD 解析：Task 2.
  - JAR manifest 解析：Task 3.
  - 稳定 ID：Task 3.
  - 元数据合并：Task 4.
  - app 私有目录和 JSON 索引：Task 5.
  - 游戏库列表：Task 6.
  - 占位运行页展示元数据：Task 8.
  - runtime 边界保留：Task 8 继续使用 `J2meRuntimeBridge`.
  - 核心层不依赖 Android：Task 9 验证.
- Placeholder scan:
  - 没有 `TBD`、`TODO` 或“以后实现”作为任务内容。
- Type consistency:
  - `J2mePackage`、`J2mePackageDraft`、`ImportResult`、`GameLibraryEntry` 字段在各任务中保持一致。
