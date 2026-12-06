// SPDX-License-Identifier: LicenseRef-Wayworn
// Copyright (c) 2026 Cloaki (https://cloaki.de). See LICENSE and NOTICE.md.

package dev.cloakiy.wayworn.compat;

import dev.cloakiy.wayworn.TrackRenderer;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.fabricmc.fabric.api.client.rendering.v1.world.WorldRenderEvents;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.network.chat.Component;

/** The calls that differ between Minecraft versions. This is the 1.21.11 side. */
public final class Platform {
    public static final int FULL_BRIGHT = LightTexture.FULL_BRIGHT;

    private Platform() {}

    public static KeyMapping registerKey(KeyMapping key) {
        return KeyBindingHelper.registerKeyBinding(key);
    }

    public static void registerRenderer() {
        // Fires right before the entities are queued, so the prints go into the same frame's queue.
        WorldRenderEvents.BEFORE_ENTITIES.register(context -> TrackRenderer.draw(
                context.worldState().cameraRenderState.pos, context.matrices(), context.commandQueue()));
    }

    public static int packLight(int block, int sky) {
        return LightTexture.pack(block, sky);
    }

    public static void overlay(LocalPlayer player, Component message) {
        player.displayClientMessage(message, true);
    }
}
