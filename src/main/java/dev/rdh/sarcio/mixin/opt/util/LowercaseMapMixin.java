package dev.rdh.sarcio.mixin.opt.util;

import dev.rdh.sarcio.Feature;
import java.util.concurrent.ConcurrentHashMap;
import net.minecraft.util.LowercaseMap;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;

@Feature("opt.attribute_name_cache")
@Mixin(LowercaseMap.class)
abstract class LowercaseMapMixin {
	@Unique private static final ConcurrentHashMap<String, String> sarcio$lower = new ConcurrentHashMap<>();

	@Unique private static final int sarcio$maxSize = 1024;

	@WrapOperation(method = {"containsKey", "get", "put", "remove"}, at = @At(value = "INVOKE", target = "Ljava/lang/String;toLowerCase()Ljava/lang/String;"))
	private String sarcio$cachedLower(String key, Operation<String> original) {
		String lower = sarcio$lower.get(key);
		if (lower == null) {
			lower = original.call(key);
			if (sarcio$lower.size() < sarcio$maxSize) {
				sarcio$lower.put(key, lower);
			}
		}

		return lower;
	}
}
