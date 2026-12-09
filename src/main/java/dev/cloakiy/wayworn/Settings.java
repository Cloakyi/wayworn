// SPDX-License-Identifier: LicenseRef-Cloaki
// Copyright (c) 2026 Cloaki (https://cloaki.de). See LICENSE and NOTICE.md.

package dev.cloakiy.wayworn;

import java.io.IOException;
import java.io.Reader;
import java.io.Writer;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Properties;
import net.fabricmc.loader.api.FabricLoader;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/** Everything the player can change, stored in config/wayworn.properties. */
public final class Settings {
    private static final Logger LOGGER = LoggerFactory.getLogger(Wayworn.MOD_ID);
    private static final Path FILE = FabricLoader.getInstance().getConfigDir().resolve(Wayworn.MOD_ID + ".properties");

    /** A colour set the player switches between with a key. */
    public record Profile(String name, int color) {}

    /**
     * Default profiles. Earth brown blends in like real tracks, the two bright ones stand out
     * in dark caves and look best when glowing.
     */
    public static final Profile[] DEFAULT_PROFILES = {
            new Profile("Earth", 0x3A2614),
            new Profile("Ice", 0x48B4FF),
            new Profile("Ember", 0xFF8A2A),
    };

    // Read by the render thread, written by the main thread.
    public static volatile boolean visible = true;
    public static volatile boolean glowing = false;
    public static volatile boolean recording = true;
    public static volatile int profile = 0;
    public static volatile int radius = 64;
    /**
     * How strongly glowing prints shine, in percent (10 to 300). Up to 100 it scales how much the
     * glow covers the ground, so low values are a faint shimmer. Above 100 the prints also add
     * light to the ground below, so they stand out by day as well.
     */
    public static volatile int glowStrength = 100;
    /**
     * How much of the profile colour the glow keeps, in percent (0 to 100). The rest goes
     * toward white, the way a bright light looks pale. 75 is the look of version 1.0.0.
     */
    public static volatile int glowColour = 75;
    public static final Profile[] profiles = DEFAULT_PROFILES.clone();
    /** Radius choices in blocks. 64 is the default, 128 and more for large cave systems. */
    public static final java.util.List<Integer> RADII = java.util.List.of(32, 64, 96, 128, 192, 256);

    private Settings() {}

    public static Profile currentProfile() {
        return profiles[Math.floorMod(profile, profiles.length)];
    }

    public static void load() {
        if (!Files.exists(FILE)) return;
        Properties props = new Properties();
        try (Reader reader = Files.newBufferedReader(FILE)) {
            props.load(reader);
        } catch (IOException e) {
            LOGGER.warn("Could not read {}", FILE, e);
            return;
        }
        visible = bool(props, "visible", visible);
        glowing = bool(props, "glowing", glowing);
        recording = bool(props, "recording", recording);
        profile = integer(props, "profile", profile, 0, profiles.length - 1);
        radius = nearestRadius(integer(props, "radius", radius, 16, 256));
        glowStrength = integer(props, "glow.strength", glowStrength, 10, 300);
        glowColour = integer(props, "glow.colour", glowColour, 0, 100);
        for (int i = 0; i < profiles.length; i++) {
            String name = props.getProperty("profile" + (i + 1) + ".name", profiles[i].name());
            int color = profiles[i].color();
            String hex = props.getProperty("profile" + (i + 1) + ".color");
            if (hex != null) {
                try {
                    color = Integer.parseInt(hex.replace("#", "").trim(), 16) & 0xFFFFFF;
                } catch (NumberFormatException e) {
                    LOGGER.warn("Ignoring colour '{}' for profile {}", hex, i + 1);
                }
            }
            profiles[i] = new Profile(name, color);
        }
    }

    public static void save() {
        Properties props = new Properties();
        props.setProperty("visible", Boolean.toString(visible));
        props.setProperty("glowing", Boolean.toString(glowing));
        props.setProperty("recording", Boolean.toString(recording));
        props.setProperty("profile", Integer.toString(profile));
        props.setProperty("radius", Integer.toString(radius));
        props.setProperty("glow.strength", Integer.toString(glowStrength));
        props.setProperty("glow.colour", Integer.toString(glowColour));
        for (int i = 0; i < profiles.length; i++) {
            props.setProperty("profile" + (i + 1) + ".name", profiles[i].name());
            props.setProperty("profile" + (i + 1) + ".color", String.format("#%06X", profiles[i].color()));
        }
        Path temp = FILE.resolveSibling(FILE.getFileName() + ".tmp");
        try {
            try (Writer writer = Files.newBufferedWriter(temp)) {
                props.store(writer, "Wayworn. Colours are hex, radius is in blocks: 32, 64, 96, 128, 192 or 256."
                        + " glow.strength is 10 to 300 percent, glow.colour 0 (white) to 100 (pure colour).");
            }
            Files.move(temp, FILE, java.nio.file.StandardCopyOption.REPLACE_EXISTING, java.nio.file.StandardCopyOption.ATOMIC_MOVE);
        } catch (IOException e) {
            LOGGER.warn("Could not write {}", FILE, e);
        }
    }

    /** Snaps a radius from the file to the closest choice the settings screen offers. */
    static int nearestRadius(int value) {
        int best = RADII.get(0);
        for (int r : RADII) if (Math.abs(r - value) < Math.abs(best - value)) best = r;
        return best;
    }

    private static boolean bool(Properties props, String key, boolean fallback) {
        String value = props.getProperty(key);
        return value == null ? fallback : Boolean.parseBoolean(value.trim());
    }

    private static int integer(Properties props, String key, int fallback, int min, int max) {
        try {
            String value = props.getProperty(key);
            return value == null ? fallback : Math.clamp(Integer.parseInt(value.trim()), min, max);
        } catch (NumberFormatException e) {
            return fallback;
        }
    }
}
