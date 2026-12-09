// SPDX-License-Identifier: LicenseRef-Cloaki
// Copyright (c) 2026 Cloaki (https://cloaki.de). See LICENSE and NOTICE.md.

package dev.cloakiy.wayworn.test;

import dev.cloakiy.wayworn.Settings;
import dev.cloakiy.wayworn.TrackStore;
import dev.cloakiy.wayworn.Wayworn;
import it.unimi.dsi.fastutil.longs.Long2ObjectOpenHashMap;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.minecraft.client.CameraType;

/**
 * Walks back and forth on one path and once on a side path, then checks the recorded
 * footprints, saving and loading, and takes screenshots in each look.
 */
public class WaywornClientGameTest implements FabricClientGameTest {
    @Override
    public void runTest(ClientGameTestContext context) {
        // The test window may lose focus while it runs; it must not open the pause menu then.
        context.runOnClient(client -> client.options.pauseOnLostFocus = false);
        try (TestSingleplayerContext world = context.worldBuilder().create()) {
            world.getServer().runCommand("time set noon");
            world.getServer().runCommand("weather clear");
            world.getServer().runCommand("gamemode survival @a");
            world.getServer().runCommand("tp @a 0 ~ 0 0 0");
            waitForChunksRender(world);
            context.runOnClient(client -> client.options.setCameraType(CameraType.FIRST_PERSON));
            context.waitTicks(20);

            // Main path: three times south and back.
            for (int i = 0; i < 3; i++) {
                context.getInput().holdKeyFor(options -> options.keyUp, 40);
                context.waitTicks(70); // let the 3 s revisit window pass
                context.getInput().holdKeyFor(options -> options.keyDown, 40);
                context.waitTicks(70);
            }
            // Side path, walked once.
            context.getInput().holdKeyFor(options -> options.keyLeft, 30);
            context.waitTicks(5);

            int[] stats = context.computeOnClient(client -> {
                TrackStore store = Wayworn.store();
                if (store == null) throw new AssertionError("No footprint store for the test world");
                int max = 0, min = Integer.MAX_VALUE;
                for (int x = -2; x <= 2; x++) for (int z = -2; z <= 2; z++) {
                    Long2ObjectOpenHashMap<TrackStore.Track> chunk = store.chunk(x, z);
                    if (chunk != null) for (TrackStore.Track t : chunk.values()) {
                        max = Math.max(max, t.visits);
                        min = Math.min(min, t.visits);
                    }
                }
                return new int[] {store.size(), max, min};
            });
            if (stats[0] < 10) throw new AssertionError("Too few footprints: " + stats[0]);
            // Six passes over the main path, 70 ticks apart: the busiest blocks count every pass.
            if (stats[1] < 6) throw new AssertionError("The main path should count six visits, max " + stats[1]);
            if (stats[2] < 1) throw new AssertionError("Every mark needs at least one visit, min " + stats[2]);

            // Saving and loading keeps every footprint.
            context.runOnClient(client -> Wayworn.closeStore());
            context.waitTicks(2);
            int reloaded = context.computeOnClient(client -> Wayworn.store() == null ? -1 : Wayworn.store().size());
            if (reloaded != stats[0]) throw new AssertionError("Reloaded " + reloaded + " of " + stats[0] + " footprints");

            // Look at the paths from above.
            world.getServer().runCommand("tp @a 0 ~ -1 0 62");
            context.waitTicks(10);
            Settings.glowing = false;
            Settings.profile = 0;
            // Screenshots for the mod pages: no hotbar, health or hand, like after pressing F1.
            context.getInput().pressKey(options -> options.keyToggleGui);
            context.waitTicks(2);
            context.takeScreenshot("wayworn-earth");
            Settings.profile = 1;
            context.waitTicks(2);
            context.takeScreenshot("wayworn-ice");
            Settings.glowing = true;
            context.waitTicks(2);
            context.takeScreenshot("wayworn-ice-glow");
            // Over 100 % the marks add light, so they stand out by day.
            Settings.glowStrength = 200;
            context.waitTicks(2);
            context.takeScreenshot("wayworn-glow-day-200");
            Settings.glowStrength = 300;
            context.waitTicks(2);
            context.takeScreenshot("wayworn-glow-day-300");
            Settings.glowStrength = 100;
            world.getServer().runCommand("time set midnight");
            context.waitTicks(5);
            context.takeScreenshot("wayworn-ice-glow-night");
            // Glow strength and glow colour: a faint shimmer, then full white light.
            Settings.glowStrength = 30;
            context.waitTicks(2);
            context.takeScreenshot("wayworn-glow-faint");
            Settings.glowStrength = 100;
            Settings.glowColour = 0;
            context.waitTicks(2);
            context.takeScreenshot("wayworn-glow-white");
            Settings.glowColour = 75;
            Settings.glowStrength = 300;
            context.waitTicks(2);
            context.takeScreenshot("wayworn-glow-night-300");
            Settings.glowStrength = 100;
            Settings.visible = false;
            context.waitTicks(2);
            context.takeScreenshot("wayworn-hidden");
            Settings.visible = true;
            Settings.glowing = false;
            Settings.profile = 0;

            context.getInput().pressKey(options -> options.keyToggleGui);
            context.setScreen(() -> new dev.cloakiy.wayworn.WaywornScreen(null));
            context.waitTick();
            context.takeScreenshot("wayworn-settings");
            // With glow on, the two glow sliders are active.
            Settings.glowing = true;
            context.setScreen(() -> new dev.cloakiy.wayworn.WaywornScreen(null));
            context.waitTick();
            context.takeScreenshot("wayworn-settings-glow");
            Settings.glowing = false;
            context.setScreen(() -> new dev.cloakiy.wayworn.WaywornKeyBindsScreen(null,
                    net.minecraft.client.Minecraft.getInstance().options));
            context.waitTick();
            context.takeScreenshot("wayworn-keybinds");
            context.setScreen(() -> null);
        }
    }

    /** getConnection() since Fabric API for 26.2, getClientLevel() before. */
    private static void waitForChunksRender(TestSingleplayerContext world) {
        for (String getter : new String[] {"getConnection", "getClientLevel", "getClientWorld"}) {
            try {
                java.lang.reflect.Method get = TestSingleplayerContext.class.getMethod(getter);
                get.getReturnType().getMethod("waitForChunksRender").invoke(get.invoke(world));
                return;
            } catch (NoSuchMethodException e) {
                // try the next one
            } catch (ReflectiveOperationException e) {
                throw new RuntimeException(e);
            }
        }
        throw new AssertionError("No way to wait for chunks to render");
    }
}
