package dev.rdh.sarcio.util;

import it.unimi.dsi.fastutil.longs.LongArrayList;
import it.unimi.dsi.fastutil.longs.LongIterator;
import it.unimi.dsi.fastutil.longs.LongIterators;
import it.unimi.dsi.fastutil.longs.LongOpenHashSet;
import java.util.Arrays;
import java.util.List;
import net.minecraft.server.ChunkMap;
import net.minecraft.server.entity.living.player.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.math.ChunkPos;

public final class ChunkLoadQueue {
	public interface Holder {
		ChunkLoadQueue sarcio$loadQueue();

		int sarcio$viewDistance();
	}

	public static final int IMMEDIATE_DISTANCE = 10;
	private static final long BUDGET_NANOS = 25_000_000L;

	private final ChunkMap map;
	private final ServerWorld world;
	private final LongOpenHashSet queued = new LongOpenHashSet();
	private LongArrayList order;
	private int next;
	private boolean changed;

	public ChunkLoadQueue(ChunkMap map, ServerWorld world) {
		this.map = map;
		this.world = world;
	}

	public void request(ServerPlayerEntity player, int chunkX, int chunkZ) {
		if (this.world.chunkCache.hasChunk(chunkX, chunkZ)) {
			return;
		}

		int distanceX = Math.abs(chunkX - ((int) player.x >> 4));
		int distanceZ = Math.abs(chunkZ - ((int) player.z >> 4));
		if (Math.max(distanceX, distanceZ) <= IMMEDIATE_DISTANCE) {
			this.world.chunkCache.loadChunk(chunkX, chunkZ);
		} else {
			this.queued.add(ChunkPos.toLong(chunkX, chunkZ));
			this.changed = true;
		}
	}

	public boolean isBesideQueued(int chunkX, int chunkZ) {
		if (this.queued.isEmpty()) {
			return false;
		}

		for (int x = chunkX - 1; x <= chunkX + 1; x++) {
			for (int z = chunkZ - 1; z <= chunkZ + 1; z++) {
				if (this.queued.contains(ChunkPos.toLong(x, z))) {
					return true;
				}
			}
		}

		return false;
	}

	public void onPlayerMoved(ServerPlayerEntity player) {
		if (this.queued.isEmpty()) {
			return;
		}

		this.changed = true;
		int chunkX = (int) player.x >> 4;
		int chunkZ = (int) player.z >> 4;
		int distance = Math.min(IMMEDIATE_DISTANCE, ((Holder) this.map).sarcio$viewDistance());
		for (int x = chunkX - distance; x <= chunkX + distance; x++) {
			for (int z = chunkZ - distance; z <= chunkZ + distance; z++) {
				if (this.queued.remove(ChunkPos.toLong(x, z))) {
					this.load(x, z);
				}
			}
		}
	}

	public void tick(List<ServerPlayerEntity> players) {
		if (this.queued.isEmpty()) {
			if (this.order != null) {
				TerrainPrefetcher.backlog(this.world, LongIterators.EMPTY_ITERATOR, null);
				this.order = null;
			}

			return;
		}

		if (this.changed) {
			this.changed = false;
			this.sort(players);
			TerrainPrefetcher.backlog(this.world, this.order.iterator(), this.queued::contains);
		}

		long start = System.nanoTime();
		while (this.next < this.order.size() && System.nanoTime() - start < BUDGET_NANOS) {
			long pos = this.order.getLong(this.next++);
			if (this.queued.remove(pos)) {
				this.load((int) pos, (int) (pos >> 32));
			}
		}

	}

	private void load(int chunkX, int chunkZ) {
		if (this.map.hasChunk(chunkX, chunkZ)) {
			this.world.chunkCache.loadChunk(chunkX, chunkZ);
		}
	}

	private void sort(List<ServerPlayerEntity> players) {
		long[] positions = new long[this.queued.size()];
		long[] keys = new long[positions.length];
		int count = 0;
		LongIterator iterator = this.queued.iterator();
		while (iterator.hasNext()) {
			long pos = iterator.nextLong();
			int chunkX = (int) pos;
			int chunkZ = (int) (pos >> 32);
			if (!this.map.hasChunk(chunkX, chunkZ) || this.world.chunkCache.hasChunk(chunkX, chunkZ)) {
				iterator.remove();
				continue;
			}

			long distance = Integer.MAX_VALUE;
			for (int i = 0; i < players.size(); i++) {
				ServerPlayerEntity player = players.get(i);
				long distanceX = chunkX - ((int) player.x >> 4);
				long distanceZ = chunkZ - ((int) player.z >> 4);
				distance = Math.min(distance, distanceX * distanceX + distanceZ * distanceZ);
			}

			positions[count] = pos;
			keys[count] = distance << 32 | count;
			count++;
		}

		Arrays.sort(keys, 0, count);
		this.order = new LongArrayList(count);
		this.next = 0;
		for (int i = 0; i < count; i++) {
			this.order.add(positions[(int) keys[i]]);
		}
	}
}
