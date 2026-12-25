package dev.rdh.sarcio.mixin.bugfix.gui;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import dev.rdh.sarcio.Feature;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screen.game.inventory.AnvilScreen;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Feature("bugfix.gui.forced_unicode_font")
@Mixin(AnvilScreen.class)
public class AnvilScreenMixin {
    @ModifyExpressionValue(method = "renderLabels", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/render/TextRenderer;getUnicode()Z"))
    private boolean sarcio$keepCostBackdrop(boolean original) {
        return Minecraft.getInstance().isUnicode();
    }
}
