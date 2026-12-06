// SPDX-License-Identifier: LicenseRef-Wayworn
// Copyright (c) 2026 Cloaki (https://cloaki.de). See LICENSE and NOTICE.md.

package dev.cloakiy.wayworn;

import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.Mth;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * Turns the player's movement into steps. Every {@link #STRIDE} blocks of walking one foot
 * touches the ground, left and right in turn, a little to the side of the player's centre.
 * The block under that foot gets the footprint.
 */
public final class TrackRecorder {
    /** Blocks walked per step. A walking stride in Minecraft is about this long. */
    static final double STRIDE = 0.75;
    /** Half the distance between the feet. */
    static final double FOOT_OFFSET = 0.14;
    /** Ticks before stepping on the same block again counts as a new visit: 3 seconds. */
    static final int REVISIT_TICKS = 60;
    /** A jump this far in one tick is a teleport, not walking. */
    private static final double TELEPORT = 4.0;

    private double lastX, lastZ;
    private boolean hasLast;
    private boolean rightFoot;
    private long tick;

    public void reset() {
        hasLast = false;
    }

    public void tick(Minecraft client, TrackStore store) {
        tick++;
        LocalPlayer player = client.player;
        if (player == null || store == null || !Settings.recording || !canLeaveTracks(player)) {
            hasLast = false;
            return;
        }
        double x = player.getX();
        double z = player.getZ();
        if (!hasLast) {
            lastX = x;
            lastZ = z;
            hasLast = true;
            return;
        }
        double dx = x - lastX;
        double dz = z - lastZ;
        double distance = Math.sqrt(dx * dx + dz * dz);
        if (distance > TELEPORT) {
            lastX = x;
            lastZ = z;
            return;
        }
        if (distance < STRIDE) return;

        // Footprints point the way the player walks, which differs from the view when walking sideways or back.
        float yaw = (float) Math.toDegrees(Math.atan2(-dx, dz));
        rightFoot = !rightFoot;
        double side = rightFoot ? FOOT_OFFSET : -FOOT_OFFSET;
        double rad = Math.toRadians(yaw);
        // Unit vector to the walker's right: facing south (+Z), the right hand points west (-X).
        double footX = x - Math.cos(rad) * side;
        double footZ = z - Math.sin(rad) * side;
        step(player.level(), store, footX, player.getY(), footZ, yaw, rightFoot, player.getOnPos());

        lastX = x;
        lastZ = z;
        store.trim(Mth.floor(x) >> 4, Mth.floor(z) >> 4);
    }

    private static boolean canLeaveTracks(LocalPlayer player) {
        return player.onGround() && !player.isPassenger() && !player.isSpectator()
                && !player.isInWater() && !player.getAbilities().flying;
    }

    private void step(Level level, TrackStore store, double footX, double feetY, double footZ, float yaw,
                      boolean right, BlockPos fallback) {
        // Just below the soles: the block itself for slabs, snow layers and carpets, the one beneath otherwise.
        BlockPos pos = BlockPos.containing(footX, feetY - 0.01, footZ);
        double top = surface(level, pos);
        if (top < 0) {
            // That foot hangs over an edge; the block the player stands on carries it.
            pos = fallback;
            top = surface(level, pos);
            if (top < 0) return;
        }
        TrackStore.Track track = store.getOrCreate(pos);
        if (tick - track.lastTick > REVISIT_TICKS) track.visits++;
        track.lastTick = tick;
        track.x = (float) Mth.clamp(footX - pos.getX(), 0.0, 1.0);
        track.z = (float) Mth.clamp(footZ - pos.getZ(), 0.0, 1.0);
        track.top = (float) top;
        track.yaw = yaw;
        track.right = right;
    }

    /** Height of the walkable top inside the block, or -1 if nothing there carries a foot. */
    static double surface(Level level, BlockPos pos) {
        BlockState state = level.getBlockState(pos);
        if (state.isAir()) return -1;
        VoxelShape shape = state.getCollisionShape(level, pos);
        if (shape.isEmpty()) return -1;
        return Math.min(shape.max(Direction.Axis.Y), TrackStore.MAX_TOP);
    }
}
