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

	// the new chunk has no entities yet, so make the ones that were already here get added again on their next tick
	@Inject(method = "loadChunk", at = @At("RETURN"))
	private void sarcio$forgetSections(int x, int z, CallbackInfoReturnable<WorldChunk> cir) {
		List<Entity> entities = this.world.entities;
		for (int i = 0; i < entities.size(); i++) {
			Entity entity = entities.get(i);
			if (entity.chunkX == x && entity.chunkZ == z) entity.chunkY = Integer.MIN_VALUE;
		}
	}
}
