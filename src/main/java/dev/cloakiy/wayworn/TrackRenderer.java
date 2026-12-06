package dev.cloakiy.wayworn;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import it.unimi.dsi.fastutil.longs.Long2ObjectMap;
import it.unimi.dsi.fastutil.longs.Long2ObjectOpenHashMap;
import net.fabricmc.fabric.api.client.rendering.v1.level.LevelRenderContext;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.Identifier;
import net.minecraft.util.LightCoordsUtil;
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

    public static void collect(LevelRenderContext context) {
        TrackStore store = Wayworn.store();
        Minecraft client = Minecraft.getInstance();
        ClientLevel level = client.level;
        if (store == null || level == null || !Settings.visible || store.size() == 0) return;

        Vec3 camera = context.levelState().cameraRenderState.pos;
        boolean glowing = Settings.glowing;
        int color = Settings.currentProfile().color();
        RenderType type = glowing ? RenderTypes.eyes(TEXTURE) : RenderTypes.entityTranslucent(TEXTURE);
        int radius = Settings.radius;

        PoseStack poseStack = context.poseStack();
        context.submitNodeCollector().submitCustomGeometry(poseStack, type, (pose, consumer) -> {
            Matrix4f matrix = pose.pose();
            Vector3f normal = pose.transformNormal(0, 1, 0, new Vector3f());
            Vector3f corner = new Vector3f();
            BlockPos.MutableBlockPos above = new BlockPos.MutableBlockPos();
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
                        if (level.getBlockState(above.set(bx, by, bz)).isAir()) continue;
                        TrackStore.Track track = entry.getValue();
                        int light = glowing ? LightCoordsUtil.FULL_BRIGHT : lightAbove(level, above.set(bx, by + 1, bz));
                        quad(consumer, matrix, normal, corner, track,
                                (float) (bx - camera.x), (float) (by - camera.y), (float) (bz - camera.z),
                                argb(color, track.visits, glowing), light);
                    }
                }
            }
        });
    }

    private static int lightAbove(ClientLevel level, BlockPos pos) {
        return LightCoordsUtil.pack(level.getBrightness(LightLayer.BLOCK, pos), level.getBrightness(LightLayer.SKY, pos));
    }

    /**
     * Colour with strength from the visits. One visit is a faint print, {@link #FULL_VISITS} and
     * more a solid one. In glowing mode the eyes type adds light instead of blending, so the
     * strength goes into the brightness of the colour.
     */
    static int argb(int rgb, int visits, boolean glowing) {
        float strength = 0.4f + 0.6f * Math.min(visits, FULL_VISITS) / FULL_VISITS;
        if (glowing) {
            // A quarter of the way to white, so even dark colours read as light.
            int r = lighten((rgb >> 16) & 0xFF), g = lighten((rgb >> 8) & 0xFF), b = lighten(rgb & 0xFF);
            return Math.round(strength * 255) << 24 | r << 16 | g << 8 | b;
        }
        return Math.round(strength * 230) << 24 | (rgb & 0xFFFFFF);
    }

    private static int lighten(int channel) {
        return channel + (255 - channel) / 4;
    }

    private static void quad(VertexConsumer consumer, Matrix4f matrix, Vector3f normal, Vector3f corner,
                             TrackStore.Track track, float bx, float by, float bz, int color, int light) {
        float half = SIZE / 2;
        // Centred on the last foot position, kept inside the block, lined up with the block grid.
        float x = bx + Math.clamp(track.x, half, 1 - half);
        float z = bz + Math.clamp(track.z, half, 1 - half);
        float y = by + track.top + LIFT;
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
