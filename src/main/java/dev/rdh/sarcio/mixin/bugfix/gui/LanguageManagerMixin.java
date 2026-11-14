package dev.rdh.sarcio.mixin.bugfix.gui;

import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import dev.rdh.sarcio.Feature;
import java.util.Arrays;
import java.util.List;
import net.minecraft.client.resource.language.LanguageManager;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;

@Feature("bugfix.gui.forced_unicode_font")
@Mixin(LanguageManager.class)
public class LanguageManagerMixin {
    // the default font only has some of these alphabets' letters, so words would mix both fonts
    @Unique
    private static final List<String> sarcio$PARTIAL_ALPHABETS = Arrays.asList("el_GR", "vi_VN");

    @Shadow private String currentCode;

    @ModifyReturnValue(method = "isUnicode", at = @At("RETURN"))
    private boolean sarcio$keepDefaultFont(boolean original) {
        return original && sarcio$PARTIAL_ALPHABETS.contains(this.currentCode);
    }
}
