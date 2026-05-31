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
