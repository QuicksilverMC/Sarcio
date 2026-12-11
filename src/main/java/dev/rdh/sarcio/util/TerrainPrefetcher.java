package dev.rdh.sarcio.util;

import it.unimi.dsi.fastutil.PriorityQueue;
import it.unimi.dsi.fastutil.PriorityQueues;
import it.unimi.dsi.fastutil.longs.Long2ObjectMap;
import it.unimi.dsi.fastutil.longs.Long2ObjectOpenHashMap;
import it.unimi.dsi.fastutil.longs.LongIterator;
import it.unimi.dsi.fastutil.longs.LongIterators;
import it.unimi.dsi.fastutil.objects.ObjectIterator;
import it.unimi.dsi.fastutil.objects.ObjectArrayFIFOQueue;
import java.io.DataInputStream;
import java.io.File;
import java.io.IOException;
import java.util.Random;
import java.util.concurrent.Callable;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.FutureTask;
import java.util.concurrent.LinkedBlockingQueue;
import java.util.concurrent.ThreadPoolExecutor;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.function.LongPredicate;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.nbt.NbtIo;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.server.world.chunk.ServerChunkCache;
import net.minecraft.util.math.ChunkPos;
import net.minecraft.world.World;
import net.minecraft.world.biome.Biome;
import net.minecraft.world.biome.ExtremeHillsBiome;
import net.minecraft.world.biome.MesaBiome;
import net.minecraft.world.biome.MutatedBiome;
import net.minecraft.world.biome.TaigaBiome;
import net.minecraft.world.biome.source.BiomeSource;
import net.minecraft.world.chunk.ChunkSource;
import net.minecraft.world.chunk.WorldChunk;
import net.minecraft.world.chunk.WorldChunkSection;
import net.minecraft.world.chunk.storage.AnvilChunkStorage;
import net.minecraft.world.chunk.storage.ChunkStorage;
import net.minecraft.world.chunk.storage.RegionIo;
import net.minecraft.world.gen.chunk.NetherChunkGenerator;
import net.minecraft.world.gen.chunk.OverworldChunkGenerator;
import net.ornithemc.feather.constants.NbtTypes;

public final class TerrainPrefetcher {
	public interface Holder {
		TerrainPrefetcher sarcio$terrainPrefetcher();
	}

	public interface Loader {
		boolean sarcio$isSaving(int chunkX, int chunkZ);

		WorldChunk sarcio$readChunk(World world, NbtCompound level);
	}

	public interface Prefetchable {
		ChunkSource sarcio$workerCopy();

		// on a worker copy after getChunk: the random population goes on to use, if it isn't reseeded first
		Random sarcio$takeRandom();

		void sarcio$finish(WorldChunk chunk, int chunkX, int chunkZ, Random random);
	}

	private static final int WORKERS = Math.clamp(Runtime.getRuntime().availableProcessors() - 2, 1, 4);
	// enough for a whole edge of the view, so the strip a player walks into next can be ready before they reach it
	private static final int WINDOW = Math.max(WORKERS * 4, 64);
	private static final ExecutorService EXECUTOR = createExecutor();

	// biomes that rewrite their own surface blocks for every column are only safe on one thread at a time
	public static final Object STATEFUL_BIOMES = new Object();

	public static final ThreadLocal<Biome[][]> BIOMES = new ThreadLocal<>();

	private final ServerChunkCache cache;
	private final ServerWorld world;
	private final File dir;
	private final Prefetchable generator;
	private final Loader loader;
	private final boolean sampleBiomes;
	private final PriorityQueue<ChunkSource> workerGenerators = PriorityQueues.synchronize(new ObjectArrayFIFOQueue<>());
	private int workerGeneratorCount;
	private final Long2ObjectOpenHashMap<Task> tasks = new Long2ObjectOpenHashMap<>();
	// the area around a player is prefetched first, then the backlog of distant chunks waiting to load
	private int minX, minZ, maxX = Integer.MIN_VALUE, maxZ, nextX, nextZ;
	private LongIterator backlog = LongIterators.EMPTY_ITERATOR;
	private LongPredicate inBacklog;

	private TerrainPrefetcher(ServerChunkCache cache, ServerWorld world, AnvilChunkStorage storage, Prefetchable generator) {
		this.cache = cache;
		this.world = world;
		this.dir = storage.dir;
		this.generator = generator;
		this.loader = storage instanceof Loader ? (Loader) storage : null;
		this.sampleBiomes = generator instanceof OverworldChunkGenerator;
	}

	public static TerrainPrefetcher create(ServerChunkCache cache, ServerWorld world, ChunkStorage storage, ChunkSource generator) {
		if (generator == null || !(storage instanceof AnvilChunkStorage)) {
			return null;
		}

		Class<?> type = generator.getClass();
		if (type != OverworldChunkGenerator.class && type != NetherChunkGenerator.class) {
			return null;
		}

		return new TerrainPrefetcher(cache, world, (AnvilChunkStorage) storage, (Prefetchable) generator);
	}

	public static void begin(ServerWorld world, int minX, int minZ, int maxX, int maxZ) {
		TerrainPrefetcher prefetcher = get(world);
		if (prefetcher != null) {
			prefetcher.nextX = prefetcher.minX = minX;
			prefetcher.nextZ = prefetcher.minZ = minZ;
			prefetcher.maxX = maxX;
			prefetcher.maxZ = maxZ;
			prefetcher.retain(true);
			prefetcher.submit();
		}
	}

	// stops prefetching around players, but keeps the backlog going
	public static void end(ServerWorld world) {
		TerrainPrefetcher prefetcher = get(world);
		if (prefetcher != null) {
			prefetcher.maxX = Integer.MIN_VALUE;
			prefetcher.retain(false);
		}
	}

	// chunks to prefetch once the area around players is done, nearest first; contains says which are still wanted
	public static void backlog(ServerWorld world, LongIterator chunks, LongPredicate contains) {
		TerrainPrefetcher prefetcher = get(world);
		if (prefetcher != null) {
			prefetcher.backlog = chunks;
			prefetcher.inBacklog = contains;
			prefetcher.retain(false);
			prefetcher.submit();
		}
	}

	private static TerrainPrefetcher get(ServerWorld world) {
		return world.chunkCache instanceof Holder ? ((Holder) world.chunkCache).sarcio$terrainPrefetcher() : null;
	}

	private void retain(boolean cancelPendingBacklog) {
		ObjectIterator<Long2ObjectMap.Entry<Task>> it = this.tasks.long2ObjectEntrySet().fastIterator();
		while (it.hasNext()) {
			Long2ObjectMap.Entry<Task> entry = it.next();
			long key = entry.getLongKey();
			int x = (int) key;
			int z = (int) (key >>> 32);
			if (x >= this.minX && x <= this.maxX && z >= this.minZ && z <= this.maxZ) {
				continue;
			}

			Task task = entry.getValue();
			boolean queued = this.inBacklog != null && this.inBacklog.test(key);
			if (!queued || cancelPendingBacklog && task.claimed.compareAndSet(false, true)) {
				task.claimed.set(true);
				it.remove();
			}
		}
	}

	private void submit() {
		BiomeSource biomeSource = this.world.getBiomeSource();
		int backlogChecks = WINDOW;
		while (this.tasks.size() < WINDOW) {
			int x;
			int z;
			if (this.nextX <= this.maxX) {
				x = this.nextX;
				z = this.nextZ;
				if (++this.nextZ > this.maxZ) {
					this.nextZ = this.minZ;
					this.nextX++;
				}
			} else if (this.tasks.size() < WINDOW / 2 && backlogChecks-- > 0 && this.backlog.hasNext()) {
				long pos = this.backlog.nextLong();
				if (!this.inBacklog.test(pos)) {
					continue;
				}

				x = (int) pos;
				z = (int) (pos >>> 32);
			} else {
				break;
			}

			if (this.cache.hasChunk(x, z) || this.tasks.containsKey(ChunkPos.toLong(x, z))) {
				continue;
			}

			if (RegionIo.getRegionFile(this.dir, x, z).hasChunkData(x & 31, z & 31)) {
				// a chunk waiting to be saved is newer than what's on disk, and the server thread reads it from memory
				if (this.loader != null && !this.loader.sarcio$isSaving(x, z)) {
					this.execute(x, z, new Task(true, () -> this.read(x, z)));
				}

				continue;
			}

			Biome[] biomes = this.sampleBiomes ? biomeSource.getBiomes(null, x * 16, z * 16, 16, 16) : null;
			Biome[] noiseBiomes = this.sampleBiomes ? biomeSource.getNoiseBiomes(null, x * 4 - 2, z * 4 - 2, 10, 10) : null;

			if (this.workerGeneratorCount < WORKERS) {
				this.workerGeneratorCount++;
				this.workerGenerators.enqueue(this.generator.sarcio$workerCopy());
			}

			this.execute(x, z, new Task(false, () -> this.generate(x, z, noiseBiomes, biomes)));
		}
	}

	private void execute(int x, int z, Task task) {
		this.tasks.put(ChunkPos.toLong(x, z), task);
		EXECUTOR.execute(task);
	}

	private static boolean hasStatefulBiome(Biome[] biomes) {
		for (Biome biome : biomes) {
			if (biome instanceof ExtremeHillsBiome || biome instanceof MesaBiome || biome instanceof MutatedBiome
				|| biome instanceof TaigaBiome && ((TaigaBiome) biome).variant != 0) {
				return true;
			}
		}

		return false;
	}

	private Prefetched generate(int x, int z, Biome[] noiseBiomes, Biome[] biomes) {
		// never empty: at most WORKERS tasks run at once, and there is a generator for each
		ChunkSource generator = this.workerGenerators.dequeue();
		if (biomes != null) {
			BIOMES.set(new Biome[][] {noiseBiomes, biomes});
		}

		try {
			WorldChunk chunk;
			if (biomes != null && hasStatefulBiome(biomes)) {
				synchronized (STATEFUL_BIOMES) {
					chunk = generator.getChunk(x, z);
				}
			} else {
				chunk = generator.getChunk(x, z);
			}

			return new Prefetched(chunk, ((Prefetchable) generator).sarcio$takeRandom(), null, null);
		} finally {
			BIOMES.remove();
			this.workerGenerators.enqueue(generator);
		}
	}

	private Prefetched read(int x, int z) throws IOException {
		NbtCompound nbt;
		try (DataInputStream stream = RegionIo.getChunkInputStream(this.dir, x, z)) {
			if (stream == null) {
				return null;
			}

			nbt = NbtIo.read(stream);
		}

		NbtCompound level = nbt.getCompound("Level");
		if (!level.contains("Sections", NbtTypes.LIST)) {
			return new Prefetched(null, null, nbt, null);
		}

		NbtCompound blocks = new NbtCompound();
		for (String key : level.getKeys()) {
			if (!key.equals("Entities") && !key.equals("TileEntities") && !key.equals("TileTicks")) {
				blocks.put(key, level.get(key));
			}
		}

		return new Prefetched(null, null, nbt, this.loader.sarcio$readChunk(this.world, blocks).getSections());
	}

	private Prefetched claim(int x, int z, boolean read) {
		long key = ChunkPos.toLong(x, z);
		Task task = this.tasks.isEmpty() ? null : this.tasks.get(key);
		if (task != null && task.read != read) {
			return null;
		}

		if (task != null) {
			this.tasks.remove(key);
		}

		Prefetched prefetched = null;
		if (task != null && !task.claimed.compareAndSet(false, true)) {
			try {
				prefetched = task.get();
			} catch (InterruptedException e) {
				Thread.currentThread().interrupt();
			} catch (ExecutionException e) {
				// doing it again on this thread reports the failure like vanilla
			}
		}

		this.submit();
		return prefetched;
	}

	public WorldChunk take(int x, int z) {
		Prefetched prefetched = this.claim(x, z, false);
		if (prefetched == null || prefetched.chunk == null) {
			return null;
		}

		this.generator.sarcio$finish(prefetched.chunk, x, z, prefetched.random);
		return prefetched.chunk;
	}

	public Prefetched takeRead(int x, int z) {
		Prefetched prefetched = this.claim(x, z, true);
		return prefetched == null || prefetched.nbt == null ? null : prefetched;
	}

	private static ExecutorService createExecutor() {
		ThreadPoolExecutor executor = new ThreadPoolExecutor(WORKERS, WORKERS, 30, TimeUnit.SECONDS, new LinkedBlockingQueue<>(), runnable -> {
			Thread thread = new Thread(runnable, "Sarcio terrain worker");
			thread.setDaemon(true);
			return thread;
		});
		executor.allowCoreThreadTimeOut(true);
		return executor;
	}

	public static final class Prefetched {
		final WorldChunk chunk;
		final Random random;
		public final NbtCompound nbt;
		public final WorldChunkSection[] sections;

		Prefetched(WorldChunk chunk, Random random, NbtCompound nbt, WorldChunkSection[] sections) {
			this.chunk = chunk;
			this.random = random;
			this.nbt = nbt;
			this.sections = sections;
		}
	}

	private static final class Task extends FutureTask<Prefetched> {
		final AtomicBoolean claimed = new AtomicBoolean();
		final boolean read;

		Task(boolean read, Callable<Prefetched> work) {
			super(work);
			this.read = read;
		}

		@Override
		public void run() {
			if (this.claimed.compareAndSet(false, true)) {
				super.run();
			}
		}
	}
}
