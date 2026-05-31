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
