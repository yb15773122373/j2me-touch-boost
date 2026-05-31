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
