package dev.rdh.sarcio.mixin.bugfix.network;

import dev.rdh.sarcio.Feature;
import io.netty.channel.Channel;
import net.minecraft.network.Connection;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Feature("bugfix.network.tick_before_connected")
@Mixin(Connection.class)
abstract class ConnectionMixin {
	@Shadow private Channel channel;

	// Netty reports the connection as done right before channelActive sets the channel, so a tick can come in between
	@Inject(method = "tick", at = @At("HEAD"), cancellable = true)
	private void sarcio$waitForChannel(CallbackInfo ci) {
		if (this.channel == null) ci.cancel();
	}
}
