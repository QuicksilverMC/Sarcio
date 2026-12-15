package dev.rdh.sarcio.mixin.bugfix.entity;

import com.llamalad7.mixinextras.injector.v2.WrapWithCondition;
import dev.rdh.sarcio.Feature;
import net.minecraft.entity.Entity;
import net.minecraft.entity.ItemEntity;
import net.minecraft.world.World;
import org.apache.logging.log4j.Logger;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Feature("bugfix.entity.unsynced_items")
@Mixin(ItemEntity.class)
abstract class ItemEntityMixin extends Entity {
	ItemEntityMixin(World world) {
		super(world);
	}

	@WrapWithCondition(method = "getItem", at = @At(value = "INVOKE", target = "Lorg/apache/logging/log4j/Logger;error(Ljava/lang/String;)V"))
	private boolean sarcio$logOnlyOnServer(Logger logger, String message) {
		return !world.isClient;
	}
}
