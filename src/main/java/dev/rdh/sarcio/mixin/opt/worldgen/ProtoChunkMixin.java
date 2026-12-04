package dev.rdh.sarcio.mixin.opt.worldgen;

import dev.rdh.sarcio.Feature;
import dev.rdh.sarcio.util.ProtoChunkStates;
import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import net.minecraft.block.state.BlockState;
import net.minecraft.world.gen.chunk.ProtoChunk;
import org.spongepowered.asm.mixin.Final;
import java.util.Arrays;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Overwrite;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;

@Feature("opt.worldgen.proto_chunk_states")
@Mixin(ProtoChunk.class)
abstract class ProtoChunkMixin implements ProtoChunkStates {
	@Unique private static final ThreadLocal<BlockState[]> sarcio$free = new ThreadLocal<>();

	@Shadow @Final private BlockState defaultBlockState;
	@Unique private BlockState[] sarcio$states = sarcio$newStates();

	// in its own method so the constant below doesn't shrink it too
	@Unique
	private static BlockState[] sarcio$newStates() {
		BlockState[] states = sarcio$free.get();
		if (states == null) {
			return new BlockState[65536];
		}

		sarcio$free.remove();
		Arrays.fill(states, null);
		return states;
	}

	@Override
	public void sarcio$release() {
		if (this.sarcio$states != null) {
			sarcio$free.set(this.sarcio$states);
			this.sarcio$states = null;
		}
	}

	@ModifyExpressionValue(method = "<init>", at = @At(value = "CONSTANT", args = "intValue=65536"))
	private int sarcio$skipIdArray(int size) {
		return 0;
	}

	/**
	 * @author rdh
	 * @reason store states directly instead of round-tripping every access through the id registry
	 */
	@Overwrite
	public BlockState getBlockState(int index) {
		BlockState state = this.sarcio$states[index];
		return state != null ? state : this.defaultBlockState;
	}

	/**
	 * @author rdh
	 * @reason store states directly instead of round-tripping every access through the id registry
	 */
	@Overwrite
	public void setBlockState(int index, BlockState state) {
		this.sarcio$states[index] = state;
	}
}
