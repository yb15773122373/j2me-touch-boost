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
