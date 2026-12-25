package dev.rdh.sarcio.mixin.bugfix;

import com.llamalad7.mixinextras.injector.ModifyReturnValue;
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

@Feature("bugfix.sound.id_case")
@Mixin(SoundManager.class)
public class SoundManagerMixin {
    @Shadow @Final private SoundRegistry registry;

    @Unique
    private Map<String, Identifier> sarcio$lowercaseIds;

    @Inject(method = "reload", at = @At("TAIL"))
    private void sarcio$clearLowercaseIds(ResourceManager resourceManager, CallbackInfo ci) {
        this.sarcio$lowercaseIds = null;
    }

    @ModifyReturnValue(method = "get", at = @At("RETURN"))
    private SoundPool sarcio$getIgnoringCase(SoundPool original, Identifier id) {
        if (original != null || id == null) return original;
        if (this.sarcio$lowercaseIds == null) {
            this.sarcio$lowercaseIds = new HashMap<>();
            for (Identifier known : this.registry.keySet()) {
                // ids that differ only in case are ambiguous, so neither is used as a fallback
                String key = known.toString().toLowerCase(Locale.ROOT);
                this.sarcio$lowercaseIds.put(key, this.sarcio$lowercaseIds.containsKey(key) ? null : known);
            }
        }
        Identifier match = this.sarcio$lowercaseIds.get(id.toString().toLowerCase(Locale.ROOT));
        return match == null ? null : this.registry.get(match);
    }
}
