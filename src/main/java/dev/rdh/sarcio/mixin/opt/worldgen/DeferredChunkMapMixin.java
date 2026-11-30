package dev.rdh.sarcio.mixin.opt.worldgen;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Share;
import com.llamalad7.mixinextras.sugar.ref.LocalRef;
import dev.rdh.sarcio.Feature;
import dev.rdh.sarcio.util.ChunkLoadQueue;
import it.unimi.dsi.fastutil.objects.ObjectOpenHashSet;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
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
	@Shadow private int chunkViewDistance;

	@Unique private ChunkLoadQueue sarcio$loadQueue;

	@Shadow
	public abstract void trackNewLoadedChunks(ServerPlayerEntity player);

	@Inject(method = "tick", at = @At("HEAD"))
	private void sarcio$loadQueued(CallbackInfo ci) {
		this.sarcio$loadQueue().tick(this.players);
	}

	@Inject(method = "movePlayer", at = @At(value = "INVOKE", target = "Lnet/minecraft/server/ChunkMap;trackNewLoadedChunks(Lnet/minecraft/server/entity/living/player/ServerPlayerEntity;)V"))
	private void sarcio$loadAround(ServerPlayerEntity player, CallbackInfo ci) {
		this.sarcio$loadQueue().onPlayerMoved(player);
	}

	@Inject(method = "updateViewDistance", at = @At(value = "FIELD", target = "Lnet/minecraft/server/ChunkMap;chunkViewDistance:I", opcode = 181, shift = At.Shift.AFTER))
	private void sarcio$sendNearestFirst(int viewDistance, CallbackInfo ci) {
		for (ServerPlayerEntity player : new ArrayList<>(this.players)) {
			this.trackNewLoadedChunks(player);
		}
	}

	@ModifyExpressionValue(method = "trackNewLoadedChunks", at = @At(value = "INVOKE", target = "Lcom/google/common/collect/Lists;newArrayList(Ljava/lang/Iterable;)Ljava/util/ArrayList;", remap = false))
	private ArrayList<?> sarcio$indexPending(ArrayList<?> pending, @Share("pending") LocalRef<Set<Object>> indexed) {
		indexed.set(new ObjectOpenHashSet<>(pending));
		return pending;
	}

	@WrapOperation(method = "trackNewLoadedChunks", at = @At(value = "INVOKE", target = "Ljava/util/List;contains(Ljava/lang/Object;)Z", remap = false))
	private boolean sarcio$isPending(List<?> pending, Object pos, Operation<Boolean> original, @Share("pending") LocalRef<Set<Object>> indexed) {
		return indexed.get().contains(pos);
	}

	@Override
	public ChunkLoadQueue sarcio$loadQueue() {
		if (this.sarcio$loadQueue == null) {
			this.sarcio$loadQueue = new ChunkLoadQueue((ChunkMap) (Object) this, this.world);
		}

		return this.sarcio$loadQueue;
	}

	@Override
	public int sarcio$viewDistance() {
		return this.chunkViewDistance;
	}
}
