// SPDX-License-Identifier: LicenseRef-Cloaki
// Copyright (c) 2026 Cloaki (https://cloaki.de). See LICENSE and NOTICE.md.

package dev.cloakiy.wayworn;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import it.unimi.dsi.fastutil.longs.Long2ObjectMap;
import it.unimi.dsi.fastutil.longs.Long2ObjectOpenHashMap;
import dev.cloakiy.wayworn.compat.Platform;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.Identifier;
import net.minecraft.world.level.LightLayer;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix4f;
import org.joml.Vector3f;

/**
 * Draws the footprints near the camera as small flat squares on top of their blocks.
 *
 * Normal mode uses the translucent entity type with the world's light, so the prints darken
 * the ground like real tracks. Glowing mode uses the type vanilla draws spider eyes with:
 * always fully bright, and shader packs give it their own emissive treatment, so the prints
 * shine like a torch with shaders as well.
 */
public final class TrackRenderer {
    private static final Identifier TEXTURE = Identifier.fromNamespaceAndPath(Wayworn.MOD_ID, "textures/mark.png");
    /** Side length of a mark in blocks, about the size of a foot. */
    private static final float SIZE = 0.3f;
    /** Lifts the print off the surface so it never flickers with the block face. */
    private static final float LIFT = 0.004f;
    /** Visits at which a print reaches full strength. */
    static final int FULL_VISITS = 10;

    private TrackRenderer() {}

    public static void draw(Vec3 camera, PoseStack poseStack, SubmitNodeCollector collector) {
        TrackStore store = Wayworn.store();
        Minecraft client = Minecraft.getInstance();
        ClientLevel level = client.level;
        if (store == null || level == null || !Settings.visible || store.size() == 0) return;

        boolean glowing = Settings.glowing;
        int color = Settings.currentProfile().color();
        RenderType type = glowing ? RenderTypes.eyes(TEXTURE) : RenderTypes.entityTranslucent(TEXTURE);
        int radius = Settings.radius;
        int glowStrength = Settings.glowStrength;
        int glowColour = Settings.glowColour;

        collector.submitCustomGeometry(poseStack, type, (pose, consumer) -> {
            Matrix4f matrix = pose.pose();
            Vector3f normal = pose.transformNormal(0, 1, 0, new Vector3f());
            Vector3f corner = new Vector3f();
            BlockPos.MutableBlockPos above = new BlockPos.MutableBlockPos();
            forEachVisible(store, level, camera, radius, (track, bx, by, bz) -> {
                int light = glowing ? Platform.FULL_BRIGHT : lightAbove(level, above.set(bx, by + 1, bz));
                quad(consumer, matrix, normal, corner, track,
                        (float) (bx - camera.x), (float) (by - camera.y), (float) (bz - camera.z), LIFT,
                        argb(color, track.visits, glowing, glowStrength, glowColour), light);
            });
        });

        // Above 100 % the glow also adds light, the way vanilla draws a charged creeper's aura:
        // the colour is added to what is already on screen, so the marks stand out by day too.
        if (glowing && glowStrength > 100) {
            collector.submitCustomGeometry(poseStack, RenderTypes.energySwirl(TEXTURE, 0, 0), (pose, consumer) -> {
                Matrix4f matrix = pose.pose();
                Vector3f normal = pose.transformNormal(0, 1, 0, new Vector3f());
                Vector3f corner = new Vector3f();
                forEachVisible(store, level, camera, radius, (track, bx, by, bz) ->
                        // Just under the coloured print, so the two never hide each other.
                        quad(consumer, matrix, normal, corner, track,
                                (float) (bx - camera.x), (float) (by - camera.y), (float) (bz - camera.z), LIFT / 2,
                                addedLight(color, track.visits, glowStrength, glowColour), Platform.FULL_BRIGHT));
            });
        }
    }

    private interface MarkVisitor {
        void visit(TrackStore.Track track, int bx, int by, int bz);
    }

    /** Calls the visitor for every mark within the radius whose block is still there. */
    private static void forEachVisible(TrackStore store, ClientLevel level, Vec3 camera, int radius, MarkVisitor visitor) {
        BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();
        int cx = (int) Math.floor(camera.x) >> 4;
        int cz = (int) Math.floor(camera.z) >> 4;
        int chunkRadius = (radius >> 4) + 1;
        double radiusSq = (double) radius * radius;
        for (int x = cx - chunkRadius; x <= cx + chunkRadius; x++) {
            for (int z = cz - chunkRadius; z <= cz + chunkRadius; z++) {
                Long2ObjectOpenHashMap<TrackStore.Track> chunk = store.chunk(x, z);
                if (chunk == null) continue;
                // Skip whole chunks whose nearest edge is already out of range.
                double ex = Math.max(Math.max(x * 16 - camera.x, camera.x - (x * 16 + 16)), 0);
                double ez = Math.max(Math.max(z * 16 - camera.z, camera.z - (z * 16 + 16)), 0);
                if (ex * ex + ez * ez > radiusSq) continue;
                for (Long2ObjectMap.Entry<TrackStore.Track> entry : chunk.long2ObjectEntrySet()) {
                    long packed = entry.getLongKey();
                    int bx = BlockPos.getX(packed), by = BlockPos.getY(packed), bz = BlockPos.getZ(packed);
                    double px = bx + 0.5 - camera.x, py = by + 0.5 - camera.y, pz = bz + 0.5 - camera.z;
                    if (px * px + py * py + pz * pz > radiusSq) continue;
                    // The block was broken or replaced since: nothing to stand on, nothing to draw.
                    if (level.getBlockState(pos.set(bx, by, bz)).isAir()) continue;
                    visitor.visit(entry.getValue(), bx, by, bz);
                }
            }
        }
    }

    private static int lightAbove(ClientLevel level, BlockPos pos) {
        return Platform.packLight(level.getBrightness(LightLayer.BLOCK, pos), level.getBrightness(LightLayer.SKY, pos));
    }

    /**
     * Colour with strength from the visits. One visit is a faint print, {@link #FULL_VISITS} and
     * more a solid one. In glowing mode the player's glow strength scales this further, and the
     * colour moves toward white by the part the player did not keep (glow colour).
     *
     * @param glowStrength 10 to 300 percent, see {@link Settings#glowStrength}; above 100 the
     *                     print itself stays at full strength and {@link #addedLight} does the rest
     * @param glowColour 0 to 100 percent of the profile colour, see {@link Settings#glowColour}
     */
    static int argb(int rgb, int visits, boolean glowing, int glowStrength, int glowColour) {
        float strength = 0.4f + 0.6f * Math.min(visits, FULL_VISITS) / FULL_VISITS;
        if (glowing) {
            int keep = Math.clamp(glowColour, 0, 100);
            int r = towardWhite((rgb >> 16) & 0xFF, keep), g = towardWhite((rgb >> 8) & 0xFF, keep), b = towardWhite(rgb & 0xFF, keep);
            float glow = strength * Math.clamp(glowStrength, 10, 100) / 100f;
            return Math.round(glow * 255) << 24 | r << 16 | g << 8 | b;
        }
        return Math.round(strength * 230) << 24 | (rgb & 0xFFFFFF);
    }

    /** Keeps {@code keep} percent of the channel and fills the rest up toward white. */
    private static int towardWhite(int channel, int keep) {
        return channel + (255 - channel) * (100 - keep) / 100;
    }

    /**
     * Colour of the light layer above 100 % glow strength. It is added to the screen, so black adds
     * nothing and the colour of the glow adds up to twice its own brightness at 300 %.
     */
    static int addedLight(int rgb, int visits, int glowStrength, int glowColour) {
        float strength = 0.4f + 0.6f * Math.min(visits, FULL_VISITS) / FULL_VISITS;
        float boost = strength * (Math.clamp(glowStrength, 100, 300) - 100) / 100f;
        int keep = Math.clamp(glowColour, 0, 100);
        int r = towardWhite((rgb >> 16) & 0xFF, keep), g = towardWhite((rgb >> 8) & 0xFF, keep), b = towardWhite(rgb & 0xFF, keep);
        return 0xFF000000 | added(r, boost) << 16 | added(g, boost) << 8 | added(b, boost);
    }

    private static int added(int channel, float boost) {
        return Math.min(255, Math.round(channel * boost));
    }

    private static void quad(VertexConsumer consumer, Matrix4f matrix, Vector3f normal, Vector3f corner,
                             TrackStore.Track track, float bx, float by, float bz, float lift, int color, int light) {
        float half = SIZE / 2;
        // Centred on the last foot position, kept inside the block, lined up with the block grid.
        float x = bx + Math.clamp(track.x, half, 1 - half);
        float z = bz + Math.clamp(track.z, half, 1 - half);
        float y = by + track.top + lift;
        // Counter-clockwise seen from above, so the face points up.
        vertex(consumer, matrix, normal, corner, x - half, y, z - half, 0, 0, color, light);
        vertex(consumer, matrix, normal, corner, x - half, y, z + half, 0, 1, color, light);
        vertex(consumer, matrix, normal, corner, x + half, y, z + half, 1, 1, color, light);
        vertex(consumer, matrix, normal, corner, x + half, y, z - half, 1, 0, color, light);
    }

    private static void vertex(VertexConsumer consumer, Matrix4f matrix, Vector3f normal, Vector3f corner,
                               float x, float y, float z, float u, float v, int color, int light) {
        matrix.transformPosition(x, y, z, corner);
        consumer.addVertex(corner.x, corner.y, corner.z, color, u, v, OverlayTexture.NO_OVERLAY, light,
                normal.x, normal.y, normal.z);
    }
}
