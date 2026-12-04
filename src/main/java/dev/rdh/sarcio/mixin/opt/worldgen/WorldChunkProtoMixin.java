package dev.rdh.sarcio.mixin.opt.worldgen;

import dev.rdh.sarcio.Feature;
import dev.rdh.sarcio.util.ProtoChunkStates;
import net.minecraft.world.World;
import net.minecraft.world.chunk.WorldChunk;
import net.minecraft.world.gen.chunk.ProtoChunk;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Feature("opt.worldgen.proto_chunk_states")
@Mixin(WorldChunk.class)
abstract class WorldChunkProtoMixin {
	@Inject(method = "<init>(Lnet/minecraft/world/World;Lnet/minecraft/world/gen/chunk/ProtoChunk;II)V", at = @At("TAIL"))
	private void sarcio$releaseProtoStates(World world, ProtoChunk blocks, int chunkX, int chunkZ, CallbackInfo ci) {
		((ProtoChunkStates) blocks).sarcio$release();
	}
}
