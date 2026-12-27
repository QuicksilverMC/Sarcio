package dev.rdh.sarcio.mixin.bugfix.entity;

import dev.rdh.sarcio.Feature;
import net.minecraft.entity.Entity;
import net.minecraft.world.chunk.EmptyChunk;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Feature("bugfix.entity.missing_from_chunk")
@Mixin(EmptyChunk.class)
abstract class EmptyChunkMixin {
	@Inject(method = "addEntity", at = @At("HEAD"))
	private void sarcio$forgetChunk(Entity entity, CallbackInfo ci) {
		entity.chunkX = Integer.MIN_VALUE;
	}
}
