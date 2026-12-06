// SPDX-License-Identifier: LicenseRef-Wayworn
// Copyright (c) 2026 Cloaki (https://cloaki.de). See LICENSE and NOTICE.md.

package dev.cloakiy.wayworn.compat;

import dev.cloakiy.wayworn.TrackRenderer;
import net.fabricmc.fabric.api.client.keymapping.v1.KeyMappingHelper;
import net.fabricmc.fabric.api.client.rendering.v1.level.LevelRenderEvents;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.network.chat.Component;
import net.minecraft.util.LightCoordsUtil;

/** The calls that differ between Minecraft versions. This is the 26.x side. */
public final class Platform {
    public static final int FULL_BRIGHT = LightCoordsUtil.FULL_BRIGHT;

    private Platform() {}

    public static KeyMapping registerKey(KeyMapping key) {
        return KeyMappingHelper.registerKeyMapping(key);
    }

    public static void registerRenderer() {
        LevelRenderEvents.COLLECT_SUBMITS.register(context -> TrackRenderer.draw(
                context.levelState().cameraRenderState.pos, context.poseStack(), context.submitNodeCollector()));
    }

    public static int packLight(int block, int sky) {
        return LightCoordsUtil.pack(block, sky);
    }

    public static void overlay(LocalPlayer player, Component message) {
        player.sendOverlayMessage(message);
    }
}
