package dev.rdh.sarcio.mixin.mem.leak.world;

import dev.rdh.sarcio.Feature;
import java.util.List;
import java.util.Set;
import net.minecraft.block.entity.BlockEntity;
import net.minecraft.client.render.world.RenderChunkStorage;
import net.minecraft.client.render.world.WorldRenderer;
import net.minecraft.client.world.ClientWorld;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Feature("mem.leak.client_world")
@Mixin(WorldRenderer.class)
abstract class WorldRendererMixin {
	@Shadow private RenderChunkStorage chunkStorage;
	@Shadow private Set<?> dirtyChunks;
	@Shadow private List<?> compiledChunks;
	@Shadow @Final private Set<BlockEntity> globalBlockEntities;

	@Inject(method = "setWorld", at = @At("TAIL"))
	private void releaseChunks(ClientWorld world, CallbackInfo ci) {
		if (world != null || this.chunkStorage == null) return;

		// also cancels all chunk builds; don't wait for them to finish, a crashed chunk builder never does
		this.chunkStorage.releaseBuffers();
		this.chunkStorage = null;
		this.dirtyChunks.clear();
		this.compiledChunks.clear();
		synchronized (this.globalBlockEntities) {
			this.globalBlockEntities.clear();
		}
	}
}
