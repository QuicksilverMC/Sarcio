package dev.rdh.sarcio.mixin.bugfix;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import dev.rdh.sarcio.Feature;
import dev.rdh.sarcio.SarcioMod;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Screenshot;
import net.minecraft.client.entity.living.player.LocalClientPlayerEntity;
import net.minecraft.client.gui.GameGui;
import net.minecraft.client.gui.screen.ProgressScreen;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.options.GameOptions;
import net.minecraft.client.options.KeyBinding;
import net.minecraft.client.render.pipeline.RenderTarget;
import net.minecraft.client.world.ClientWorld;
import org.lwjgl.input.Keyboard;
import org.lwjgl.opengl.GL11;
import org.objectweb.asm.Opcodes;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Constant;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyArg;
import org.spongepowered.asm.mixin.injection.ModifyConstant;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(Minecraft.class)
public class MinecraftMixin {
    @Shadow
    public GameOptions options;

    @Shadow
    private RenderTarget renderTarget;

    @Shadow
    public GameGui gui;

    @Feature("bugfix.render.max_texture_size")
    @ModifyConstant(method = "getMaxTextureSize", constant = @Constant(intValue = 16384))
    private static int sarcio$probeFromDriverLimit(int size) {
        return Math.max(size, GL11.glGetInteger(GL11.GL_MAX_TEXTURE_SIZE));
    }

    @Feature("bugfix.persistent_keybinds")
    @Inject(method = "openScreen", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/Minecraft;lockMouse()V"))
    private void sarcio$reapplyKeybinds(Screen guiScreenIn, CallbackInfo ci) {
        if (!SarcioMod.CONFIG.persistentKeybindings) return;

        for (KeyBinding keyBinding : KeyBinding.ALL) {
            int keyCode = keyBinding.getKeyCode();
            if (keyCode > 0 && keyCode < Keyboard.KEYBOARD_SIZE) {
                KeyBinding.set(keyCode, Keyboard.isKeyDown(keyCode));
            }
        }
    }

    @Feature("bugfix.mouse_bound_keys")
    @Inject(method = "tick", at = @At(value = "FIELD", target = "Lnet/minecraft/client/options/GameOptions;inventoryKey:Lnet/minecraft/client/options/KeyBinding;", ordinal = 0, opcode = Opcodes.GETFIELD))
    private void sarcio$handleMouseBoundKeys(CallbackInfo ci) {
        Minecraft mc = (Minecraft) (Object) this;
        if (mc.screen == null) {
            if (this.options.togglePerspectiveKey.consumeClick()) {
                this.options.perspective = (this.options.perspective + 1) % 3;
                if (this.options.perspective < 2) {
                    mc.gameRenderer.updateShader(this.options.perspective == 0 ? mc.getCamera() : null);
                }
                mc.worldRenderer.onViewChanged();
            }
            if (this.options.smoothCameraKey.consumeClick()) {
                this.options.smoothCamera = !this.options.smoothCamera;
            }
        }

        if (this.options.fullscreenKey.getKeyCode() < 0 && this.options.fullscreenKey.consumeClick()) {
            mc.toggleFullscreen();
        }
        if (this.options.screenshotKey.getKeyCode() < 0 && this.options.screenshotKey.consumeClick()) {
            mc.gui.getChat().addMessage(Screenshot.take(mc.gameDir, mc.width, mc.height, this.renderTarget));
        }
    }

    @Feature("bugfix.render.keep_perspective_in_blocks")
    @WrapOperation(method = "runGame", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/entity/living/player/LocalClientPlayerEntity;isInWall()Z"))
    private boolean sarcio$keepPerspectiveInBlocks(LocalClientPlayerEntity player, Operation<Boolean> original) {
        return false;
    }

    @Feature("bugfix.startup_progress_screen")
    @ModifyArg(method = "startGame", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/Minecraft;openScreen(Lnet/minecraft/client/gui/screen/Screen;)V"))
    private Screen sarcio$showWorkingScreen(Screen guiScreenIn) {
        return new ProgressScreen();
    }

    @Feature("bugfix.save_fullscreen")
    @Inject(method = "toggleFullscreen", at = @At(value = "FIELD", target = "Lnet/minecraft/client/options/GameOptions;fullscreen:Z", opcode = Opcodes.PUTFIELD, shift = At.Shift.AFTER))
    private void sarcio$saveFullscreen(CallbackInfo ci) {
        this.options.save();
    }

    @Feature("bugfix.network.clear_titles_on_disconnect")
    @Inject(method = "setWorld(Lnet/minecraft/client/world/ClientWorld;Ljava/lang/String;)V", at = @At("TAIL"))
    private void sarcio$clearTitles(ClientWorld world, String message, CallbackInfo ci) {
        if (world == null) {
            this.gui.setTitles(null, null, -1, -1, -1);
            this.gui.resetTitleTimes();
        }
    }
}
