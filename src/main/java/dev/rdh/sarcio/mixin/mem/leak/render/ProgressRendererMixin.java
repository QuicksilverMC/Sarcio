package dev.rdh.sarcio.mixin.mem.leak.render;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;
import dev.rdh.sarcio.Feature;
import net.minecraft.client.Minecraft;
import net.minecraft.client.render.ProgressRenderer;
import net.minecraft.client.render.pipeline.RenderTarget;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Feature("mem.leak.loading_screen_framebuffer")
@Mixin(ProgressRenderer.class)
abstract class ProgressRendererMixin {
	@WrapOperation(method = "<init>", at = @At(value = "NEW", target = "(IIZ)Lnet/minecraft/client/render/pipeline/RenderTarget;"))
	private RenderTarget useMainTarget(int width, int height, boolean useDepth, Operation<RenderTarget> original, @Local(argsOnly = true) Minecraft minecraft) {
		return minecraft.getRenderTarget();
	}
}
