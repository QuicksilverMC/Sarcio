package dev.rdh.sarcio.mixin.bugfix.entity;

import dev.rdh.sarcio.Feature;
import net.minecraft.client.Minecraft;
import net.minecraft.entity.Entity;
import net.minecraft.world.World;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.util.Collection;
import java.util.List;

@Feature("bugfix.entity.keep_player_on_chunk_unload")
@Mixin(World.class)
abstract class WorldUnloadPlayerMixin {
	@Shadow @Final public boolean isClient;
	@Shadow @Final protected List<Entity> entitiesToRemove;

	// a teleported player is still in its old chunk until the next tick, so don't let that chunk's unload remove it
	@Inject(method = "unloadEntities", at = @At("TAIL"))
	private void sarcio$keepPlayer(Collection<Entity> entities, CallbackInfo ci) {
		if (isClient) entitiesToRemove.removeIf(entity -> entity == Minecraft.getInstance().player);
	}
}
