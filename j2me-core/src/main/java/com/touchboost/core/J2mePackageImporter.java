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
