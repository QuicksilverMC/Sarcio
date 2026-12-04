package dev.rdh.sarcio.mixin.opt.worldgen;

import dev.rdh.sarcio.Feature;
import dev.rdh.sarcio.util.ChunkLoadQueue;
import java.util.List;
import net.minecraft.server.ChunkMap;
import net.minecraft.server.entity.living.player.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Feature("opt.worldgen.deferred_chunk_loading")
@Mixin(ChunkMap.class)
abstract class DeferredChunkMapMixin implements ChunkLoadQueue.Holder {
	@Shadow @Final private ServerWorld world;
	@Shadow @Final private List<ServerPlayerEntity> players;

	@Unique private ChunkLoadQueue sarcio$loadQueue;

	@Inject(method = "tick", at = @At("HEAD"))
	private void sarcio$loadQueued(CallbackInfo ci) {
		this.sarcio$loadQueue().tick(this.players);
	}

	@Inject(method = "movePlayer", at = @At(value = "INVOKE", target = "Lnet/minecraft/server/ChunkMap;trackNewLoadedChunks(Lnet/minecraft/server/entity/living/player/ServerPlayerEntity;)V"))
	private void sarcio$loadAround(ServerPlayerEntity player, CallbackInfo ci) {
		this.sarcio$loadQueue().onPlayerMoved(player);
	}

	@Override
	public ChunkLoadQueue sarcio$loadQueue() {
		if (this.sarcio$loadQueue == null) {
			this.sarcio$loadQueue = new ChunkLoadQueue((ChunkMap) (Object) this, this.world);
		}

		return this.sarcio$loadQueue;
	}
}
