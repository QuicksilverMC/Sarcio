package dev.rdh.sarcio.mixin.bugfix.entity;

import dev.rdh.sarcio.Feature;
import net.minecraft.client.world.chunk.ClientChunkCache;
import net.minecraft.entity.Entity;
import net.minecraft.util.math.MathHelper;
import net.minecraft.world.World;
import net.minecraft.world.chunk.WorldChunk;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import java.util.ArrayList;
import java.util.Collection;

@Feature("bugfix.entity.missing_from_chunk")
@Mixin(ClientChunkCache.class)
abstract class ClientChunkCacheMixin {
	@Shadow private World world;

	@Shadow public abstract WorldChunk getChunk(int x, int z);

	@Shadow public abstract void unloadChunk(int x, int z);

	@Inject(method = "loadChunk", at = @At("HEAD"))
	private void sarcio$unloadReplacedChunk(int x, int z, CallbackInfoReturnable<WorldChunk> cir) {
		if (!this.getChunk(x, z).isEmpty()) this.unloadChunk(x, z);
	}

	@Inject(method = "loadChunk", at = @At("RETURN"))
	private void sarcio$addWaitingEntities(int x, int z, CallbackInfoReturnable<WorldChunk> cir) {
		for (Entity entity : this.world.entities) {
			if (entity.chunkX == Integer.MIN_VALUE && MathHelper.floor(entity.x / 16) == x && MathHelper.floor(entity.z / 16) == z) {
				cir.getReturnValue().addEntity(entity);
			}
		}
	}

	// leave removing entities to the server
	@Inject(method = "unloadChunk", at = @At("HEAD"))
	private void sarcio$keepEntities(int x, int z, CallbackInfo ci) {
		WorldChunk chunk = this.getChunk(x, z);
		for (Collection<Entity> entities : chunk.getEntities()) {
			for (Entity entity : new ArrayList<>(entities)) {
				chunk.removeEntity(entity);
				entity.chunkX = Integer.MIN_VALUE;
			}
		}
	}
}
