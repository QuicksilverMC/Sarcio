package dev.rdh.sarcio.mixin.opt.worldgen;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import dev.rdh.sarcio.Feature;
import dev.rdh.sarcio.util.ChunkLoadQueue;
import net.minecraft.server.ChunkMap;
import net.minecraft.server.entity.living.player.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.server.world.chunk.ServerChunkCache;
import net.minecraft.util.math.ChunkPos;
import net.minecraft.world.chunk.WorldChunk;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Feature("opt.worldgen.deferred_chunk_loading")
@Mixin(targets = "net.minecraft.server.ChunkMap$ChunkHolder")
abstract class ChunkHolderMixin {
	@Shadow @Final private ChunkPos pos;

	@Unique private ChunkMap sarcio$map;

	@Inject(method = "<init>", at = @At("TAIL"))
	private void sarcio$storeMap(ChunkMap map, int chunkX, int chunkZ, CallbackInfo ci) {
		this.sarcio$map = map;
	}

	@WrapOperation(method = "<init>", at = @At(value = "INVOKE", target = "Lnet/minecraft/server/world/chunk/ServerChunkCache;loadChunk(II)Lnet/minecraft/world/chunk/WorldChunk;"))
	private WorldChunk sarcio$deferLoad(ServerChunkCache cache, int chunkX, int chunkZ, Operation<WorldChunk> original) {
		return cache.hasChunk(chunkX, chunkZ) ? original.call(cache, chunkX, chunkZ) : null;
	}

	@Inject(method = "addPlayer", at = @At("TAIL"))
	private void sarcio$requestLoad(ServerPlayerEntity player, CallbackInfo ci) {
		((ChunkLoadQueue.Holder) this.sarcio$map).sarcio$loadQueue().request(player, this.pos.x, this.pos.z);
	}

	@WrapOperation(method = {"removePlayer", "updateInhabitedTime()V"}, at = @At(value = "INVOKE", target = "Lnet/minecraft/server/world/ServerWorld;getChunkAt(II)Lnet/minecraft/world/chunk/WorldChunk;"))
	private WorldChunk sarcio$skipUnloaded(ServerWorld world, int chunkX, int chunkZ, Operation<WorldChunk> original) {
		return world.chunkCache.hasChunk(chunkX, chunkZ) ? original.call(world, chunkX, chunkZ) : null;
	}

	@WrapOperation(method = "removePlayer", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/chunk/WorldChunk;isPopulated()Z"))
	private boolean sarcio$unloadedNotPopulated(WorldChunk chunk, Operation<Boolean> original) {
		return chunk != null && original.call(chunk);
	}

	@Inject(method = "updateInhabitedTime(Lnet/minecraft/world/chunk/WorldChunk;)V", at = @At("HEAD"), cancellable = true)
	private void sarcio$skipInhabitedTime(WorldChunk chunk, CallbackInfo ci) {
		if (chunk == null) {
			ci.cancel();
		}
	}

	@WrapOperation(method = "removePlayer", at = @At(value = "INVOKE", target = "Lnet/minecraft/server/world/chunk/ServerChunkCache;unloadChunk(II)V"))
	private void sarcio$dequeue(ServerChunkCache cache, int chunkX, int chunkZ, Operation<Void> original) {
		((ChunkLoadQueue.Holder) this.sarcio$map).sarcio$loadQueue().cancel(chunkX, chunkZ);
		if (cache.hasChunk(chunkX, chunkZ)) {
			original.call(cache, chunkX, chunkZ);
		}
	}
}
