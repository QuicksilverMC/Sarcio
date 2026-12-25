package dev.rdh.sarcio.mixin.bugfix.gui;

import dev.rdh.sarcio.Feature;
import dev.rdh.sarcio.util.UnicodeFont;
import net.minecraft.client.Minecraft;
import net.minecraft.client.options.GameOptions;
import net.minecraft.client.options.KeyBinding;
import com.google.common.util.concurrent.ListenableFuture;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyArg;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(GameOptions.class)
public class GameOptionsMixin {
    @Feature("bugfix.gui.ignore_unicode_keys")
    @Inject(method = "isPressed", at = @At("HEAD"), cancellable = true)
    private static void sarcio$ignoreUnicodeKeys(KeyBinding key, CallbackInfoReturnable<Boolean> cir) {
        if (key.getKeyCode() >= 256) {
            cir.setReturnValue(false);
        }
    }

    @Feature("bugfix.gui.deferred_mipmap_reload")
    @WrapOperation(method = "set(Lnet/minecraft/client/options/GameOptions$Option;F)V", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/Minecraft;submitResourceReload()Lcom/google/common/util/concurrent/ListenableFuture;"))
    private ListenableFuture<?> sarcio$deferResourceRefresh(Minecraft mc, Operation<ListenableFuture<?>> original) {
        return null;
    }

    @Feature("bugfix.gui.forced_unicode_font")
    @ModifyArg(method = "set(Lnet/minecraft/client/options/GameOptions$Option;I)V", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/render/TextRenderer;setUnicode(Z)V"))
    private boolean sarcio$keepDefaultFont(boolean unicode) {
        return UnicodeFont.shouldUse(unicode);
    }
}
