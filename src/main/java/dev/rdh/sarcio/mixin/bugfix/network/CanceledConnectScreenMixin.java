package dev.rdh.sarcio.mixin.bugfix.network;

import dev.rdh.sarcio.Feature;
import net.minecraft.client.gui.screen.menu.multiplayer.ConnectScreen;
import net.minecraft.client.gui.widget.ButtonWidget;
import org.objectweb.asm.Opcodes;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.lang.invoke.VarHandle;

@Feature("bugfix.network.connecting")
@Mixin(ConnectScreen.class)
abstract class CanceledConnectScreenMixin {
	// with the fence in ServerConnectorMixin, either this sees the connection or the connector sees that it's canceled
	@Inject(method = "buttonClicked", at = @At(value = "FIELD", target = "Lnet/minecraft/client/gui/screen/menu/multiplayer/ConnectScreen;aborted:Z", opcode = Opcodes.PUTFIELD, shift = At.Shift.AFTER))
	private void sarcio$publishCancel(ButtonWidget button, CallbackInfo ci) {
		VarHandle.fullFence();
	}
}
