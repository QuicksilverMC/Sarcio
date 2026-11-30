package dev.rdh.sarcio.mixin.opt.worldgen;

import com.google.common.collect.Iterators;
import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import dev.rdh.sarcio.Feature;
import dev.rdh.sarcio.util.ChunkLoadQueue;
import java.util.Iterator;
import net.minecraft.server.ChunkMap;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.server.world.chunk.ServerChunkCache;
import net.minecraft.util.math.ChunkPos;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;

@Feature("opt.worldgen.deferred_chunk_loading")
@Mixin(ServerWorld.class)
abstract class ServerWorldMixin {
	@Shadow @Final private ChunkMap chunkMap;
	@Shadow public ServerChunkCache chunkCache;

	@ModifyReturnValue(method = "getChunkViewDistance", at = @At("RETURN"))
	private int sarcio$useLoadedDistance(int viewDistance) {
		return ((ChunkLoadQueue.Holder) this.chunkMap).sarcio$viewDistance();
	}

	@ModifyExpressionValue(method = "tickChunks", at = @At(value = "INVOKE", target = "Ljava/util/Set;iterator()Ljava/util/Iterator;", remap = false))
	private Iterator<ChunkPos> sarcio$tickLoaded(Iterator<ChunkPos> chunks) {
		ChunkLoadQueue queue = ((ChunkLoadQueue.Holder) this.chunkMap).sarcio$loadQueue();
		return Iterators.filter(chunks, pos -> this.chunkCache.hasChunk(pos.x, pos.z) && !queue.isBesideQueued(pos.x, pos.z));
	}
}
