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
