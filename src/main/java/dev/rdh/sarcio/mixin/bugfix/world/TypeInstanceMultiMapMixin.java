package dev.rdh.sarcio.mixin.bugfix.world;

import com.llamalad7.mixinextras.injector.v2.WrapWithCondition;
import dev.rdh.sarcio.Feature;
import java.util.Set;
import net.minecraft.util.TypeInstanceMultiMap;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Feature("bugfix.world.missing_chunks")
@Mixin(TypeInstanceMultiMap.class)
abstract class TypeInstanceMultiMapMixin {
	@WrapWithCondition(method = "addType", at = @At(value = "INVOKE", target = "Ljava/util/Set;add(Ljava/lang/Object;)Z", ordinal = 0))
	private boolean sarcio$dontShareTypes(Set<Class<?>> allTypes, Object type) {
		return false;
	}
}
