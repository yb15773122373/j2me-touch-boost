package com.touchboost.core;

import org.junit.Test;

import java.io.ByteArrayInputStream;
import java.nio.charset.StandardCharsets;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotEquals;
import static org.junit.Assert.assertTrue;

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
