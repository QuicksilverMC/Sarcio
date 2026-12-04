package dev.rdh.sarcio.mixin.bugfix.render;

import dev.rdh.sarcio.Feature;
import dev.rdh.sarcio.util.CameraRayEnd;

import net.minecraft.client.Minecraft;
import net.minecraft.client.render.GameRenderer;
import net.minecraft.resource.Identifier;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Vec3d;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.llamalad7.mixinextras.injector.v2.WrapWithCondition;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyArg;
import org.spongepowered.asm.mixin.injection.ModifyVariable;
import org.spongepowered.asm.mixin.injection.Slice;

@Mixin(GameRenderer.class)
public class GameRendererMixin {
    @Feature("bugfix.render.first_person_shaders")
    @WrapWithCondition(method = "updateShader", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/render/GameRenderer;loadShader(Lnet/minecraft/resource/Identifier;)V"))
    private boolean sarcio$onlyShadeFirstPerson(GameRenderer instance, Identifier shader) {
        return this.minecraft.options.perspective == 0;
    }

    @Shadow
    private Minecraft minecraft;

    @Feature("bugfix.render.sky_darkening")
    @ModifyArg(method = "tick", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/world/ClientWorld;getBrightness(Lnet/minecraft/util/math/BlockPos;)F"))
    private BlockPos sarcio$fixSkyDarkening(BlockPos original) {
        return new BlockPos(this.minecraft.getCamera().getEyePosition(1.0F));
    }

    @Feature("bugfix.render.night_vision_clamp")
    @ModifyVariable(method = "updateLightMap", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/entity/living/player/LocalClientPlayerEntity;hasStatusEffect(Lnet/minecraft/entity/living/effect/StatusEffect;)Z"), ordinal = 11)
    private float sarcio$clampRedBeforeNightVision(float red) {
        return Math.min(red, 1.0F);
    }

    @Feature("bugfix.render.night_vision_clamp")
    @ModifyVariable(method = "updateLightMap", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/entity/living/player/LocalClientPlayerEntity;hasStatusEffect(Lnet/minecraft/entity/living/effect/StatusEffect;)Z"), ordinal = 12)
    private float sarcio$clampGreenBeforeNightVision(float green) {
        return Math.min(green, 1.0F);
    }

    @Feature("bugfix.render.night_vision_clamp")
    @ModifyVariable(method = "updateLightMap", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/entity/living/player/LocalClientPlayerEntity;hasStatusEffect(Lnet/minecraft/entity/living/effect/StatusEffect;)Z"), ordinal = 13)
    private float sarcio$clampBlueBeforeNightVision(float blue) {
        return Math.min(blue, 1.0F);
    }

    @Shadow
    private float fogRed;

    @Shadow
    private float fogGreen;

    @Shadow
    private float fogBlue;

    // night vision scales fog by 1 / max(r, g, b), which turns all-black fog into NaN
    @Feature("bugfix.render.night_vision_black_fog")
    @ModifyExpressionValue(
        method = "setupClearColor",
        slice = @Slice(from = @At(value = "FIELD", target = "Lnet/minecraft/entity/living/effect/StatusEffect;NIGHTVISION:Lnet/minecraft/entity/living/effect/StatusEffect;")),
        at = @At(value = "INVOKE", target = "Lnet/minecraft/entity/living/LivingEntity;hasStatusEffect(Lnet/minecraft/entity/living/effect/StatusEffect;)Z")
    )
    private boolean sarcio$skipBlackFogNightVision(boolean hasNightVision) {
        return hasNightVision && (this.fogRed != 0.0F || this.fogGreen != 0.0F || this.fogBlue != 0.0F);
    }

    @Feature("bugfix.render.camera_ray")
    @ModifyArg(method = "transformCamera", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/world/ClientWorld;rayTrace(Lnet/minecraft/util/math/Vec3d;Lnet/minecraft/util/math/Vec3d;)Lnet/minecraft/world/HitResult;"), index = 1)
    private Vec3d sarcio$markCameraRay(Vec3d to) {
        return new CameraRayEnd(to);
    }
}
