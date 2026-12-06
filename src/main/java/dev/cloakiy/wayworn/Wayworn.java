// SPDX-License-Identifier: LicenseRef-Wayworn
// Copyright (c) 2026 Cloaki (https://cloaki.de). See LICENSE and NOTICE.md.

package dev.cloakiy.wayworn;

import com.mojang.blaze3d.platform.InputConstants;
import dev.cloakiy.wayworn.compat.Platform;
import dev.cloakiy.wayworn.compat.Screens;
import java.nio.file.Path;
import java.util.Locale;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientLifecycleEvents;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.minecraft.ChatFormatting;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ServerData;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.world.level.storage.LevelResource;
import org.jspecify.annotations.Nullable;

public class Wayworn implements ClientModInitializer {
    public static final String MOD_ID = "wayworn";
    /** Ticks between automatic saves while playing: one minute. Leaving the world always saves. */
    private static final int SAVE_INTERVAL_TICKS = 20 * 60;

    private static final TrackRecorder recorder = new TrackRecorder();
    private static @Nullable TrackStore store;
    private static @Nullable String storeKey;
    private static int ticksSinceSave;

    static KeyMapping toggleVisible;
    static KeyMapping toggleGlow;
    static KeyMapping nextProfile;
    private static KeyMapping toggleRecording;
    private static KeyMapping openSettings;
    /** One key per colour profile, to jump straight to it. Unbound until the player picks keys. */
    private static final KeyMapping[] profileKeys = new KeyMapping[Settings.profiles.length];

    /** The Wayworn key category, used to find it in the key binds list. */
    public static KeyMapping.Category category() {
        return toggleGlow.getCategory();
    }

    public static @Nullable TrackStore store() {
        return store;
    }

    @Override
    public void onInitializeClient() {
        Settings.load();

        // G, H and J are free in vanilla and sit next to each other. All keys can be changed
        // under Options > Controls > Key Binds > Wayworn.
        KeyMapping.Category category = KeyMapping.Category.register(Identifier.fromNamespaceAndPath(MOD_ID, MOD_ID));
        int unbound = InputConstants.UNKNOWN.getValue();
        toggleGlow = Platform.registerKey(new KeyMapping("key.wayworn.glow", InputConstants.KEY_G, category));
        toggleVisible = Platform.registerKey(new KeyMapping("key.wayworn.visible", InputConstants.KEY_H, category));
        nextProfile = Platform.registerKey(new KeyMapping("key.wayworn.profile", InputConstants.KEY_J, category));
        for (int i = 0; i < profileKeys.length; i++) {
            profileKeys[i] = Platform.registerKey(new KeyMapping("key.wayworn.profile." + (i + 1), unbound, category));
        }
        toggleRecording = Platform.registerKey(new KeyMapping("key.wayworn.recording", unbound, category));
        openSettings = Platform.registerKey(new KeyMapping("key.wayworn.settings", unbound, category));

        ClientTickEvents.END_CLIENT_TICK.register(Wayworn::tick);
        ClientPlayConnectionEvents.DISCONNECT.register((handler, client) -> closeStore());
        ClientLifecycleEvents.CLIENT_STOPPING.register(client -> closeStore());
        Platform.registerRenderer();
    }

    private static void tick(Minecraft client) {
        handleKeys(client);
        if (client.level == null || client.player == null) {
            closeStore();
            return;
        }
        String key = storeKey(client);
        if (!key.equals(storeKey)) {
            closeStore();
            storeKey = key;
            store = new TrackStore(dataDir(client).resolve(key + ".bin"));
            store.load();
            recorder.reset();
        }
        recorder.tick(client, store);
        if (++ticksSinceSave >= SAVE_INTERVAL_TICKS) {
            ticksSinceSave = 0;
            store.saveIfDirty();
        }
    }

    private static void handleKeys(Minecraft client) {
        while (toggleGlow.consumeClick()) {
            Settings.glowing = !Settings.glowing;
            Settings.save();
            notify(client, Component.translatable(Settings.glowing ? "message.wayworn.glow.on" : "message.wayworn.glow.off"));
        }
        while (toggleVisible.consumeClick()) {
            Settings.visible = !Settings.visible;
            Settings.save();
            notify(client, Component.translatable(Settings.visible ? "message.wayworn.visible.on" : "message.wayworn.visible.off"));
        }
        while (nextProfile.consumeClick()) {
            Settings.profile = (Settings.profile + 1) % Settings.profiles.length;
            Settings.save();
            notify(client, Component.translatable("message.wayworn.profile", Settings.currentProfile().name()));
        }
        for (int i = 0; i < profileKeys.length; i++) {
            while (profileKeys[i].consumeClick()) {
                Settings.profile = i;
                Settings.save();
                notify(client, Component.translatable("message.wayworn.profile", Settings.currentProfile().name()));
            }
        }
        while (toggleRecording.consumeClick()) {
            Settings.recording = !Settings.recording;
            Settings.save();
            notify(client, Component.translatable(Settings.recording ? "message.wayworn.recording.on" : "message.wayworn.recording.off"));
        }
        while (openSettings.consumeClick()) {
            if (Screens.current(client) == null) Screens.open(client, new WaywornScreen(null));
        }
    }

    private static void notify(Minecraft client, Component message) {
        if (client.player != null) Platform.overlay(client.player, message.copy().withStyle(ChatFormatting.GOLD));
    }

    /** Saves and forgets the current world's footprints. */
    public static void closeStore() {
        if (store != null) store.saveIfDirty();
        store = null;
        storeKey = null;
        ticksSinceSave = 0;
        recorder.reset();
    }

    /** Throws away every footprint of the current world and dimension. */
    static void forgetHere() {
        if (store != null) {
            store.clear();
            store.saveIfDirty();
        }
    }

    private static Path dataDir(Minecraft client) {
        return client.gameDirectory.toPath().resolve(MOD_ID);
    }

    /**
     * One file per world and dimension: the save folder name in singleplayer, the address on
     * servers. A server's address is the only name that stays the same between sessions.
     */
    private static String storeKey(Minecraft client) {
        String world;
        if (client.hasSingleplayerServer() && client.getSingleplayerServer() != null) {
            Path root = client.getSingleplayerServer().getWorldPath(LevelResource.ROOT).normalize();
            world = "world-" + root.getFileName();
        } else {
            ServerData server = client.getCurrentServer();
            String address = server != null ? server.ip
                    : client.getConnection() != null ? String.valueOf(client.getConnection().getConnection().getRemoteAddress())
                    : "unknown";
            world = "server-" + address;
        }
        Identifier dimension = client.level.dimension().identifier();
        return unique(world) + "/" + safe(dimension.getNamespace() + "-" + dimension.getPath());
    }

    /** Readable file name plus a short hash of the raw name, so "My World" and "My_World" stay apart. */
    private static String unique(String name) {
        return safe(name) + "-" + String.format("%08x", name.hashCode());
    }

    private static String safe(String name) {
        return name.toLowerCase(Locale.ROOT).replaceAll("[^a-z0-9._-]", "_");
    }
}
