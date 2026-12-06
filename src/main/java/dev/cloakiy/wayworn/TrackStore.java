// SPDX-License-Identifier: LicenseRef-Wayworn
// Copyright (c) 2026 Cloaki (https://cloaki.de). See LICENSE and NOTICE.md.

package dev.cloakiy.wayworn;

import it.unimi.dsi.fastutil.longs.Long2ObjectMap;
import it.unimi.dsi.fastutil.longs.Long2ObjectOpenHashMap;
import java.io.BufferedInputStream;
import java.io.BufferedOutputStream;
import java.io.DataInputStream;
import java.io.DataOutputStream;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.Iterator;
import net.minecraft.core.BlockPos;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * All footprints of one dimension in one world or on one server, grouped by chunk so the
 * renderer only looks at chunks near the camera. Saved as a small binary file.
 */
public final class TrackStore {
    private static final Logger LOGGER = LoggerFactory.getLogger(Wayworn.MOD_ID);
    private static final int MAGIC = 0x57415957; // "WAYW"
    private static final int FORMAT = 1;
    /**
     * Upper limit per dimension, about 6 MB of memory. Reaching it takes hundreds of hours
     * of walking. Past it, single visits far from the player are dropped first.
     */
    public static final int MAX_TRACKS = 150_000;
    /** Highest walkable top inside a block: fences and walls are 1.5 blocks tall. */
    public static final float MAX_TOP = 1.5f;
    /** Steps between two trims, so a full store does not sort its chunks on every step. */
    private static final int TRIM_COOLDOWN = 200;

    /** One footprint: the last step on a block and how often the player stepped there. */
    public static final class Track {
        public int visits;
        /** Foot position inside the block, 0 to 1. */
        public float x, z;
        /** Height of the block's top surface above the block's bottom, 0 to {@link #MAX_TOP}. */
        public float top;
        /** Walking direction in degrees, Minecraft's yaw. */
        public float yaw;
        public boolean right;
        /** Game tick of the last step, not saved. Stops one walk over a block counting twice. Far in the past at first. */
        public long lastTick = Long.MIN_VALUE / 2;
    }

    private final Path file;
    private final Long2ObjectOpenHashMap<Long2ObjectOpenHashMap<Track>> chunks = new Long2ObjectOpenHashMap<>();
    private int size;
    private boolean dirty;
    private int trimCooldown;

    public TrackStore(Path file) {
        this.file = file;
    }

    public static long chunkKey(int chunkX, int chunkZ) {
        return ((long) chunkX & 0xFFFFFFFFL) | (((long) chunkZ & 0xFFFFFFFFL) << 32);
    }

    public Track getOrCreate(BlockPos pos) {
        Long2ObjectOpenHashMap<Track> chunk = chunks.computeIfAbsent(chunkKey(pos.getX() >> 4, pos.getZ() >> 4),
                key -> new Long2ObjectOpenHashMap<>());
        Track track = chunk.get(pos.asLong());
        if (track == null) {
            track = new Track();
            chunk.put(pos.asLong(), track);
            size++;
        }
        dirty = true;
        return track;
    }

    public Long2ObjectOpenHashMap<Track> chunk(int chunkX, int chunkZ) {
        return chunks.get(chunkKey(chunkX, chunkZ));
    }

    public int size() {
        return size;
    }

    public void clear() {
        chunks.clear();
        size = 0;
        dirty = true;
    }

    /**
     * Keeps the store under {@link #MAX_TRACKS}. Starts with the chunks farthest from the player and
     * drops the least visited marks first: single visits, then two, and so on. If that is not
     * enough, the farthest chunks go entirely, so the limit always holds.
     */
    public void trim(int playerChunkX, int playerChunkZ) {
        if (size <= MAX_TRACKS || trimCooldown-- > 0) return;
        trimCooldown = TRIM_COOLDOWN;
        int target = MAX_TRACKS * 9 / 10;
        long[] keys = chunks.keySet().toLongArray();
        long[] distances = new long[keys.length];
        int[] order = new int[keys.length];
        for (int i = 0; i < keys.length; i++) {
            distances[i] = distance(keys[i], playerChunkX, playerChunkZ);
            order[i] = i;
        }
        it.unimi.dsi.fastutil.ints.IntArrays.quickSort(order, (a, b) -> Long.compare(distances[b], distances[a]));
        for (int maxVisits = 1; maxVisits <= TrackRenderer.FULL_VISITS && size > target; maxVisits++) {
            for (int index : order) {
                if (size <= target) break;
                Long2ObjectOpenHashMap<Track> chunk = chunks.get(keys[index]);
                if (chunk == null) continue;
                for (Iterator<Long2ObjectMap.Entry<Track>> it = chunk.long2ObjectEntrySet().fastIterator(); it.hasNext(); ) {
                    if (it.next().getValue().visits <= maxVisits) {
                        it.remove();
                        size--;
                    }
                }
                if (chunk.isEmpty()) chunks.remove(keys[index]);
            }
        }
        for (int index : order) {
            if (size <= target) break;
            Long2ObjectOpenHashMap<Track> chunk = chunks.remove(keys[index]);
            if (chunk != null) size -= chunk.size();
        }
        dirty = true;
    }

    private static long distance(long key, int x, int z) {
        long dx = (int) key - x;
        long dz = (int) (key >>> 32) - z;
        return dx * dx + dz * dz;
    }

    public void load() {
        if (!Files.exists(file)) return;
        try (DataInputStream in = new DataInputStream(new BufferedInputStream(Files.newInputStream(file)))) {
            if (in.readInt() != MAGIC) throw new IOException("not a Wayworn file");
            int format = in.readInt();
            if (format != FORMAT) throw new IOException("unknown format " + format);
            int count = in.readInt();
            for (int i = 0; i < count; i++) {
                BlockPos pos = BlockPos.of(in.readLong());
                Track track = getOrCreate(pos);
                track.visits = in.readUnsignedShort();
                track.x = in.readUnsignedByte() / 255f;
                track.z = in.readUnsignedByte() / 255f;
                track.top = in.readUnsignedByte() / 255f * MAX_TOP;
                int packed = in.readUnsignedByte();
                track.yaw = (packed & 0x7F) * (360f / 128f);
                track.right = (packed & 0x80) != 0;
            }
            dirty = false;
        } catch (IOException e) {
            // Keep the broken file next to it instead of overwriting it with the next save.
            Path backup = file.resolveSibling(file.getFileName() + "." + System.currentTimeMillis() + ".bad");
            LOGGER.warn("Could not read footprints from {}, moved it to {} and starting fresh", file, backup, e);
            try {
                Files.move(file, backup, StandardCopyOption.REPLACE_EXISTING);
            } catch (IOException moveError) {
                LOGGER.warn("Could not move {} aside", file, moveError);
            }
            clear();
            dirty = false;
        }
    }

    public void saveIfDirty() {
        if (!dirty) return;
        try {
            Files.createDirectories(file.getParent());
            Path temp = file.resolveSibling(file.getFileName() + ".tmp");
            try (DataOutputStream out = new DataOutputStream(new BufferedOutputStream(Files.newOutputStream(temp)))) {
                out.writeInt(MAGIC);
                out.writeInt(FORMAT);
                out.writeInt(size);
                for (Long2ObjectOpenHashMap<Track> chunk : chunks.values()) {
                    for (Long2ObjectMap.Entry<Track> entry : chunk.long2ObjectEntrySet()) {
                        Track track = entry.getValue();
                        out.writeLong(entry.getLongKey());
                        out.writeShort(Math.min(track.visits, 0xFFFF));
                        out.writeByte(Math.round(track.x * 255));
                        out.writeByte(Math.round(track.z * 255));
                        out.writeByte(Math.round(Math.clamp(track.top, 0f, MAX_TOP) / MAX_TOP * 255));
                        int yaw = Math.round(Math.floorMod(Math.round(track.yaw), 360) / (360f / 128f)) & 0x7F;
                        out.writeByte(yaw | (track.right ? 0x80 : 0));
                    }
                }
            }
            Files.move(temp, file, StandardCopyOption.REPLACE_EXISTING, StandardCopyOption.ATOMIC_MOVE);
            dirty = false;
        } catch (IOException e) {
            LOGGER.warn("Could not save footprints to {}", file, e);
        }
    }
}
