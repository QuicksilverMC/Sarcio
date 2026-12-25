package dev.rdh.sarcio.util;

import it.unimi.dsi.fastutil.longs.LongArrayList;
import it.unimi.dsi.fastutil.longs.LongIterator;
import it.unimi.dsi.fastutil.longs.LongIterators;
import it.unimi.dsi.fastutil.longs.LongOpenHashSet;
import java.util.Arrays;
import java.util.List;
import net.minecraft.server.entity.living.player.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.math.ChunkPos;

public final class ChunkLoadQueue {
	public interface Holder {
		ChunkLoadQueue sarcio$loadQueue();
	}

	public static final int IMMEDIATE_DISTANCE = 10;
	private static final long BUDGET_NANOS = 25_000_000L;

	private static int budgetTick = -1;
	private static long deadline;

	private final ServerWorld world;
	private final LongOpenHashSet queued = new LongOpenHashSet();
	private LongArrayList order;
	private int next;
	private boolean changed;

	public ChunkLoadQueue(ServerWorld world) {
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

	public void cancel(int chunkX, int chunkZ) {
		if (this.queued.remove(ChunkPos.toLong(chunkX, chunkZ))) {
			this.changed = true;
		}
	}

	public void onPlayerMoved(ServerPlayerEntity player) {
		if (this.queued.isEmpty()) {
			return;
		}

		this.changed = true;
		int chunkX = (int) player.x >> 4;
		int chunkZ = (int) player.z >> 4;
		int distance = IMMEDIATE_DISTANCE;
		for (int x = chunkX - distance; x <= chunkX + distance; x++) {
			for (int z = chunkZ - distance; z <= chunkZ + distance; z++) {
				if (this.queued.remove(ChunkPos.toLong(x, z))) {
					this.world.chunkCache.loadChunk(x, z);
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

		int tick = this.world.getServer().getTicks();
		if (tick != budgetTick) {
			budgetTick = tick;
			deadline = System.nanoTime() + BUDGET_NANOS;
		}

		if (this.changed) {
			this.changed = false;
			this.sort(players);
			TerrainPrefetcher.backlog(this.world, this.order.iterator(), this.queued::contains);
		}

		boolean loaded = false;
		while (this.next < this.order.size() && (!loaded || System.nanoTime() - deadline < 0)) {
			long pos = this.order.getLong(this.next++);
			if (this.queued.remove(pos)) {
				this.world.chunkCache.loadChunk((int) pos, (int) (pos >> 32));
				loaded = true;
			}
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
			if (this.world.chunkCache.hasChunk(chunkX, chunkZ)) {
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
