package dev.rdh.sarcio.mixin.bugfix.gui;

import dev.rdh.sarcio.Feature;
import dev.rdh.sarcio.util.UnicodeFont;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screen.menu.options.LanguageOptionsScreen;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyArg;

@Mixin(LanguageOptionsScreen.LanguageSelectionListWidget.class)
public class LanguageSelectionListWidgetMixin {
    @Feature("bugfix.gui.language_only_reload")
    @WrapOperation(method = "entryClicked", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/Minecraft;reloadResources()V"))
    private void sarcio$fixReload(Minecraft instance, Operation<Void> original) {
        instance.getLanguageManager().reload(instance.getResourceManager());
    }

    @Feature("bugfix.gui.forced_unicode_font")
    @ModifyArg(method = "entryClicked", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/render/TextRenderer;setUnicode(Z)V"))
    private boolean sarcio$keepDefaultFont(boolean unicode) {
        return UnicodeFont.shouldUse(unicode);
    }
}
