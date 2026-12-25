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
	// the entity isn't stored here, so forget its last section or it won't be added again when it's back in that one
	@Inject(method = "addEntity", at = @At("HEAD"))
	private void sarcio$forgetSection(Entity entity, CallbackInfo ci) {
		entity.chunkY = Integer.MIN_VALUE;
	}
}
