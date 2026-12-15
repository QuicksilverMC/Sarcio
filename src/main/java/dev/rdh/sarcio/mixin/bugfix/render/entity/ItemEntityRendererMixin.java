package dev.rdh.sarcio.mixin.bugfix.render.entity;

import dev.rdh.sarcio.Feature;
import net.minecraft.client.render.entity.ItemEntityRenderer;
import net.minecraft.entity.ItemEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Feature("bugfix.entity.unsynced_items")
@Mixin(ItemEntityRenderer.class)
public class ItemEntityRendererMixin {
	// getItem() would hand back a placeholder stone until the item arrives
	@Inject(method = "render(Lnet/minecraft/entity/ItemEntity;DDDFF)V", at = @At("HEAD"), cancellable = true)
	private void sarcio$skipUnsyncedItem(ItemEntity entity, double dx, double dy, double dz, float yaw, float tickDelta, CallbackInfo ci) {
		if (entity.getSyncedData().getItem(10) == null) ci.cancel();
	}
}
