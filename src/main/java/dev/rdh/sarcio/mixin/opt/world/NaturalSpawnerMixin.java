package dev.rdh.sarcio.mixin.opt.world;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import dev.rdh.sarcio.Feature;
import dev.rdh.sarcio.util.EntityConstructors;
import java.lang.reflect.Constructor;
import net.minecraft.world.NaturalSpawner;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Feature("opt.entity_constructor_cache")
@Mixin(NaturalSpawner.class)
abstract class NaturalSpawnerMixin {
	@WrapOperation(
		method = "tick",
		at = @At(value = "INVOKE", target = "Ljava/lang/Class;getConstructor([Ljava/lang/Class;)Ljava/lang/reflect/Constructor;")
	)
	private Constructor<?> sarcio$cacheTickConstructor(Class<?> type, Class<?>[] parameterTypes, Operation<Constructor<?>> original) {
		Constructor<?> constructor = EntityConstructors.get(type, parameterTypes);
		return constructor != null ? constructor : original.call(type, parameterTypes);
	}

	@WrapOperation(
		method = "populateChunk",
		at = @At(value = "INVOKE", target = "Ljava/lang/Class;getConstructor([Ljava/lang/Class;)Ljava/lang/reflect/Constructor;")
	)
	private static Constructor<?> sarcio$cachePopulateConstructor(Class<?> type, Class<?>[] parameterTypes, Operation<Constructor<?>> original) {
		Constructor<?> constructor = EntityConstructors.get(type, parameterTypes);
		return constructor != null ? constructor : original.call(type, parameterTypes);
	}
}
