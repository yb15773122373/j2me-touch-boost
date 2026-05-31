package com.touchboost.core;

import org.junit.Test;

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
