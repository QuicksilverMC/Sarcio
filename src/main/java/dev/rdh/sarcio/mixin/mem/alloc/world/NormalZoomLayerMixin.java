package dev.rdh.sarcio.mixin.mem.alloc.world;

import dev.rdh.sarcio.Feature;
import net.minecraft.world.biome.layer.Layer;
import net.minecraft.world.biome.layer.NormalZoomLayer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

@Feature("mem.alloc.zoom_layer_varargs")
@Mixin(NormalZoomLayer.class)
abstract class NormalZoomLayerMixin extends Layer {
	private NormalZoomLayerMixin() {
		super(0);
	}

	// jit can eat these allocations
	@Redirect(method = "getArea", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/biome/layer/NormalZoomLayer;pickInt([I)I"))
	private int sarcio$pickOfTwo(NormalZoomLayer layer, int[] ints) {
		return this.nextInt(2) == 0 ? ints[0] : ints[1];
	}
}
