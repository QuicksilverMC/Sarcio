package dev.rdh.sarcio.mixin.bugfix.gui;

import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import dev.rdh.sarcio.Feature;
import net.minecraft.client.resource.language.Locale;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Feature("bugfix.gui.forced_unicode_font")
@Mixin(Locale.class)
public class LocaleMixin {
    @ModifyReturnValue(method = "isUnicode", at = @At("RETURN"))
    private boolean sarcio$ignoreLanguage(boolean original) {
        return false;
    }
}
