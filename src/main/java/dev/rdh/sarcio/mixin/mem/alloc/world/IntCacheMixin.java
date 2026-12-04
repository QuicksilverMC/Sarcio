package dev.rdh.sarcio.mixin.mem.alloc.world;

import dev.rdh.sarcio.Feature;
import java.util.List;
import net.minecraft.world.biome.IntCache;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

@Feature("mem.alloc.int_cache_reuse")
@Mixin(IntCache.class)
abstract class IntCacheMixin {
	@Redirect(method = "pop", at = @At(value = "INVOKE", target = "Ljava/util/List;remove(I)Ljava/lang/Object;"))
	private static Object sarcio$keepArray(List<int[]> cache, int index) {
		return null;
	}
}
