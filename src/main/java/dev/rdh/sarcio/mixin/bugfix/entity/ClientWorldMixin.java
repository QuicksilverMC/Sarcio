package dev.rdh.sarcio.mixin.bugfix.entity;

import dev.rdh.sarcio.Feature;
import net.minecraft.client.world.ClientWorld;
import net.minecraft.entity.Entity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Feature("bugfix.entity.missing_from_chunk")
@Mixin(ClientWorld.class)
abstract class ClientWorldMixin {
	// entities from unloaded chunks are removed by ID on the next tick, which would also remove a new one with that ID
	@Inject(method = "forceEntity", at = @At("HEAD"))
	private void sarcio$keepReplacement(int id, Entity entity, CallbackInfo ci) {
		((ClientWorld) (Object) this).entitiesToRemove.removeIf(old -> {
			if (old.getNetworkId() != id) return false;
			// keeps the old one from taking the new one out of the chunk when it's removed
			old.chunkX = Integer.MIN_VALUE;
			return true;
		});
	}
}
