package dev.rdh.sarcio.mixin.mem.leak.textures;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import dev.rdh.sarcio.Feature;
import net.minecraft.client.gui.screen.menu.TitleScreen;
import net.minecraft.client.render.texture.DynamicTexture;
import net.minecraft.client.render.texture.TextureManager;
import net.minecraft.resource.Identifier;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;

@Feature("mem.leak.title_panorama")
@Mixin(TitleScreen.class)
abstract class TitleScreenMixin {
	@Unique private static DynamicTexture sarcio$background;
	@Unique private static Identifier sarcio$backgroundLocation;

	@WrapOperation(method = "init()V", at = @At(value = "NEW", target = "(II)Lnet/minecraft/client/render/texture/DynamicTexture;"))
	private DynamicTexture sarcio$reuseBackground(int width, int height, Operation<DynamicTexture> original) {
		if (sarcio$background == null) {
			sarcio$background = original.call(width, height);
		}
		return sarcio$background;
	}

	@WrapOperation(method = "init()V", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/render/texture/TextureManager;register(Ljava/lang/String;Lnet/minecraft/client/render/texture/DynamicTexture;)Lnet/minecraft/resource/Identifier;"))
	private Identifier sarcio$reuseBackgroundLocation(TextureManager textureManager, String path, DynamicTexture texture, Operation<Identifier> original) {
		if (sarcio$backgroundLocation == null) {
			sarcio$backgroundLocation = original.call(textureManager, path, texture);
		}
		return sarcio$backgroundLocation;
	}
}
