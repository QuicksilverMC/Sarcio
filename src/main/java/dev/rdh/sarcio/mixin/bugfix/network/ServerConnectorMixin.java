package dev.rdh.sarcio.mixin.bugfix.network;

import dev.rdh.sarcio.Feature;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screen.menu.multiplayer.ConnectScreen;
import net.minecraft.text.LiteralText;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Feature("bugfix.network.connecting")
@Mixin(targets = "net.minecraft.client.gui.screen.menu.multiplayer.ConnectScreen$04471202")
abstract class ServerConnectorMixin {
	@Shadow(remap = false) @Final private ConnectScreen f_42681527; // the screen, unnamed in feather

	// Cancel only closes a connection that's already there, so close one that came later before it logs in
	@Inject(method = "run", at = @At(value = "INVOKE", target = "Lnet/minecraft/network/Connection;setListener(Lnet/minecraft/network/handler/PacketHandler;)V"), cancellable = true)
	private void sarcio$closeCanceled(CallbackInfo ci) {
		if (this.sarcio$closeIfCanceled()) {
			ci.cancel();
		} else {
			// Cancel may be running right now and miss the connection, so check again when it's done
			Minecraft.getInstance().executeTask((Runnable) this::sarcio$closeIfCanceled);
		}
	}

	@Unique
	private boolean sarcio$closeIfCanceled() {
		if (this.f_42681527.aborted) this.f_42681527.connection.disconnect(new LiteralText("Aborted"));
		return this.f_42681527.aborted;
	}
}
