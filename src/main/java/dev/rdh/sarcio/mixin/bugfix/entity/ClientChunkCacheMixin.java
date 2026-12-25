package dev.rdh.sarcio.mixin.bugfix.entity;

import dev.rdh.sarcio.Feature;
import net.minecraft.client.world.chunk.ClientChunkCache;
import net.minecraft.entity.Entity;
import net.minecraft.world.World;
import net.minecraft.world.chunk.WorldChunk;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import java.util.List;

@Feature("bugfix.entity.missing_from_chunk")
@Mixin(ClientChunkCache.class)
abstract class ClientChunkCacheMixin {
	@Shadow private World world;
	@Shadow private List<WorldChunk> chunks;

	@Shadow public abstract WorldChunk getChunk(int x, int z);

	// the new chunk has no entities yet, so make the ones that were already here get added again on their next tick
	@Inject(method = "loadChunk", at = @At("HEAD"))
	private void sarcio$forgetChunk(int x, int z, CallbackInfoReturnable<WorldChunk> cir) {
		// the replaced chunk still lists its entities, and Argentum renders every chunk in here
		this.chunks.remove(this.getChunk(x, z));

		List<Entity> entities = this.world.entities;
		for (int i = 0; i < entities.size(); i++) {
			Entity entity = entities.get(i);
			if (entity.chunkX != x || entity.chunkZ != z) continue;
			// vanilla adds a passenger from an unloaded chunk back itself, but its vehicle can tick and add it before that
			if (entity.vehicle != null && this.world.entitiesToRemove.contains(entity)) continue;
			entity.chunkX = Integer.MIN_VALUE;
		}
	}
}
