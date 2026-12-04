package dev.rdh.sarcio.mixin.opt.worldgen;

import com.google.common.collect.Iterators;
import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import dev.rdh.sarcio.Feature;
import java.util.Iterator;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.server.world.chunk.ServerChunkCache;
import net.minecraft.util.math.ChunkPos;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;

@Feature("opt.worldgen.deferred_chunk_loading")
@Mixin(ServerWorld.class)
abstract class ServerWorldMixin {
	@Shadow public ServerChunkCache chunkCache;

	// ticking a chunk that's still queued would load it right away
	@ModifyExpressionValue(method = "tickChunks", at = @At(value = "INVOKE", target = "Ljava/util/Set;iterator()Ljava/util/Iterator;", remap = false))
	private Iterator<ChunkPos> sarcio$tickLoaded(Iterator<ChunkPos> chunks) {
		return Iterators.filter(chunks, pos -> this.chunkCache.hasChunk(pos.x, pos.z));
	}
}
