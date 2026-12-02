package dev.rdh.sarcio.mixin.bugfix;

import dev.rdh.sarcio.Feature;
import java.util.HashMap;
import java.util.Locale;
import java.util.Map;
import net.minecraft.client.resource.manager.ResourceManager;
import net.minecraft.client.sound.SoundPool;
import net.minecraft.client.sound.system.SoundManager;
import net.minecraft.client.sound.system.SoundRegistry;
import net.minecraft.resource.Identifier;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Feature("bugfix.sound.id_case")
@Mixin(SoundManager.class)
public class SoundManagerMixin {
    @Shadow @Final private SoundRegistry registry;

    @Unique
    private final Map<String, Identifier> sarcio$lowercaseIds = new HashMap<>();

    @Inject(method = "reload", at = @At("TAIL"))
    private void sarcio$indexLowercaseIds(ResourceManager resourceManager, CallbackInfo ci) {
        this.sarcio$lowercaseIds.clear();
        for (Identifier id : this.registry.keySet()) {
            this.sarcio$lowercaseIds.putIfAbsent(id.toString().toLowerCase(Locale.ROOT), id);
        }
    }

    @Inject(method = "get", at = @At("RETURN"), cancellable = true)
    private void sarcio$getIgnoringCase(Identifier id, CallbackInfoReturnable<SoundPool> cir) {
        if (cir.getReturnValue() != null || id == null) return;
        Identifier match = this.sarcio$lowercaseIds.get(id.toString().toLowerCase(Locale.ROOT));
        if (match != null) {
            cir.setReturnValue(this.registry.get(match));
        }
    }
}
