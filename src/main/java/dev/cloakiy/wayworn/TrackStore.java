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

    /** One footprint: the last step on a block and how often the player stepped there. */
    public static final class Track {
        public int visits;
        /** Foot position inside the block, 0 to 1. */
        public float x, z;
        /** Height of the block's top surface inside the block, 0 to 1. */
        public float top;
        /** Walking direction in degrees, Minecraft's yaw. */
        public float yaw;
        public boolean right;
        /** Game tick of the last step, not saved. Stops one walk over a block counting twice. */
        public transient long lastTick = Long.MIN_VALUE;
    }

    private final Path file;
    private final Long2ObjectOpenHashMap<Long2ObjectOpenHashMap<Track>> chunks = new Long2ObjectOpenHashMap<>();
    private int size;
    private boolean dirty;

    public TrackStore(Path file) {
        this.file = file;
    }

    public static long chunkKey(int chunkX, int chunkZ) {
        return ((long) chunkX & 0xFFFFFFFFL) | (((long) chunkZ & 0xFFFFFFFFL) << 32);
    }

    public Track get(BlockPos pos) {
        Long2ObjectOpenHashMap<Track> chunk = chunks.get(chunkKey(pos.getX() >> 4, pos.getZ() >> 4));
        return chunk == null ? null : chunk.get(pos.asLong());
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

    /** Drops single-visit footprints in the chunks farthest from the player until there is room again. */
    public void trim(int playerChunkX, int playerChunkZ) {
        if (size <= MAX_TRACKS) return;
        int target = MAX_TRACKS * 9 / 10;
        long[] keys = chunks.keySet().toLongArray();
        java.util.Arrays.sort(keys); // stable order before sorting by distance
        Long[] boxed = new Long[keys.length];
        for (int i = 0; i < keys.length; i++) boxed[i] = keys[i];
        java.util.Arrays.sort(boxed, (a, b) -> Long.compare(distance(b, playerChunkX, playerChunkZ), distance(a, playerChunkX, playerChunkZ)));
        for (Long key : boxed) {
            Long2ObjectOpenHashMap<Track> chunk = chunks.get(key.longValue());
            for (Iterator<Long2ObjectMap.Entry<Track>> it = chunk.long2ObjectEntrySet().fastIterator(); it.hasNext(); ) {
                if (it.next().getValue().visits <= 1) {
                    it.remove();
                    size--;
                }
            }
            if (chunk.isEmpty()) chunks.remove(key.longValue());
            if (size <= target) break;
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
                track.top = in.readUnsignedByte() / 255f;
                int packed = in.readUnsignedByte();
                track.yaw = (packed & 0x7F) * (360f / 128f);
                track.right = (packed & 0x80) != 0;
            }
            dirty = false;
        } catch (IOException e) {
            LOGGER.warn("Could not read footprints from {}, starting fresh", file, e);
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
                        out.writeByte(Math.round(track.top * 255));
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
