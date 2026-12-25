package dev.rdh.sarcio.mixin.opt.worldgen;

import dev.rdh.sarcio.Feature;
import dev.rdh.sarcio.Features;
import dev.rdh.sarcio.util.ChunkLoadQueue;
import dev.rdh.sarcio.util.TerrainPrefetcher;
import net.minecraft.server.ChunkMap;
import net.minecraft.server.entity.living.player.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Feature("opt.worldgen.terrain_prefetch")
@Mixin(ChunkMap.class)
abstract class ChunkMapMixin {
	@Shadow @Final private ServerWorld world;
	@Shadow private int chunkViewDistance;
	@Unique private boolean sarcio$moved;
	@Unique private int sarcio$aheadX, sarcio$aheadZ;

	@Inject(method = "addPlayer", at = @At("HEAD"))
	private void sarcio$prefetchOnJoin(ServerPlayerEntity player, CallbackInfo ci) {
		this.sarcio$prefetchAround((int) player.x >> 4, (int) player.z >> 4);
	}

	@Inject(method = "movePlayer", at = @At("HEAD"))
	private void sarcio$prefetchOnMove(ServerPlayerEntity player, CallbackInfo ci) {
		int chunkX = (int) player.x >> 4;
		int chunkZ = (int) player.z >> 4;
		int oldChunkX = (int) player.trackedX >> 4;
		int oldChunkZ = (int) player.trackedZ >> 4;
		double dx = player.trackedX - player.x;
		double dz = player.trackedZ - player.z;
		if (dx * dx + dz * dz >= 64.0 && (chunkX != oldChunkX || chunkZ != oldChunkZ)) {
			this.sarcio$prefetchAround(chunkX, chunkZ);
			this.sarcio$aheadX = chunkX + Integer.signum(chunkX - oldChunkX);
			this.sarcio$aheadZ = chunkZ + Integer.signum(chunkZ - oldChunkZ);
			this.sarcio$moved = true;
		}
	}

	// once this move's chunks are in, start on the ones the next chunk over in the same direction will want
	@Inject(method = "movePlayer", at = @At("RETURN"))
	private void sarcio$prefetchAhead(ServerPlayerEntity player, CallbackInfo ci) {
		if (this.sarcio$moved) {
			this.sarcio$moved = false;
			this.sarcio$prefetchAround(this.sarcio$aheadX, this.sarcio$aheadZ);
		}
	}

	@Inject(method = {"addPlayer", "removePlayer"}, at = @At("RETURN"))
	private void sarcio$endPrefetch(ServerPlayerEntity player, CallbackInfo ci) {
		TerrainPrefetcher.end(this.world);
	}

	@Unique
	private void sarcio$prefetchAround(int chunkX, int chunkZ) {
		int distance = this.chunkViewDistance;
		if (Features.isEnabled("opt.worldgen.deferred_chunk_loading")) {
			distance = Math.min(distance, ChunkLoadQueue.IMMEDIATE_DISTANCE);
		}

		TerrainPrefetcher.begin(this.world, chunkX - distance, chunkZ - distance, chunkX + distance, chunkZ + distance);
	}
}
