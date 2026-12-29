package dev.rdh.sarcio.mixin.mem.leak.world;

import dev.rdh.sarcio.Feature;
import net.minecraft.client.Minecraft;
import net.minecraft.client.ParticleManager;
import net.minecraft.client.render.GameRenderer;
import net.minecraft.client.render.block.entity.BlockEntityRenderDispatcher;
import net.minecraft.client.render.entity.EntityRenderDispatcher;
import net.minecraft.client.render.world.WorldRenderer;
import net.minecraft.client.world.ClientWorld;
import net.minecraft.entity.Entity;
import net.minecraft.world.HitResult;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Feature("mem.leak.client_world")
@Mixin(Minecraft.class)
abstract class MinecraftMixin {
	@Shadow public WorldRenderer worldRenderer;
	@Shadow public ParticleManager particleManager;
	@Shadow public GameRenderer gameRenderer;
	@Shadow private EntityRenderDispatcher entityRenderDispatcher;
	@Shadow public Entity targetEntity;
	@Shadow public HitResult crosshairTarget;
	@Shadow private boolean crashed;

	// vanilla only passes the new world on when there is one;
	// after a crash, waiting for a chunk builder that died would hang the game before it can show the crash report
	@Inject(method = "setWorld(Lnet/minecraft/client/world/ClientWorld;Ljava/lang/String;)V", at = @At(value = "INVOKE", target = "Ljava/lang/System;gc()V"))
	private void releaseClientWorld(ClientWorld world, String message, CallbackInfo ci) {
		if (world != null || this.crashed) return;

		if (this.worldRenderer != null) this.worldRenderer.setWorld(null);
		if (this.particleManager != null) this.particleManager.setWorld(null);
		if (this.gameRenderer != null) this.gameRenderer.targetEntity = null;
		if (this.entityRenderDispatcher != null) {
			this.entityRenderDispatcher.camera = null;
			this.entityRenderDispatcher.targetEntity = null;
		}
		BlockEntityRenderDispatcher.INSTANCE.setWorld(null);
		BlockEntityRenderDispatcher.INSTANCE.camera = null;
		this.targetEntity = null;
		this.crosshairTarget = null;
	}
}
