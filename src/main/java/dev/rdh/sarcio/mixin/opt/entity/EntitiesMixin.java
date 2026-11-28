package dev.rdh.sarcio.mixin.opt.entity;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import dev.rdh.sarcio.Feature;
import dev.rdh.sarcio.util.EntityConstructors;
import java.lang.reflect.Constructor;
import net.minecraft.entity.Entities;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Feature("opt.entity_constructor_cache")
@Mixin(Entities.class)
abstract class EntitiesMixin {
	@WrapOperation(
		method = {
			"createSilently(Ljava/lang/String;Lnet/minecraft/world/World;)Lnet/minecraft/entity/Entity;",
			"create(Lnet/minecraft/nbt/NbtCompound;Lnet/minecraft/world/World;)Lnet/minecraft/entity/Entity;",
			"create(ILnet/minecraft/world/World;)Lnet/minecraft/entity/Entity;"
		},
		at = @At(value = "INVOKE", target = "Ljava/lang/Class;getConstructor([Ljava/lang/Class;)Ljava/lang/reflect/Constructor;")
	)
	private static Constructor<?> sarcio$cacheConstructor(Class<?> type, Class<?>[] parameterTypes, Operation<Constructor<?>> original) {
		Constructor<?> constructor = EntityConstructors.get(type, parameterTypes);
		return constructor != null ? constructor : original.call(type, parameterTypes);
	}
}
