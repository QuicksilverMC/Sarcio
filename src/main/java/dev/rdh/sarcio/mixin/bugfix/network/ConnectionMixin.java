package dev.rdh.sarcio.mixin.bugfix.network;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import dev.rdh.sarcio.Feature;
import dev.rdh.sarcio.util.AsyncServerPinger;
import io.netty.channel.ChannelFuture;
import net.minecraft.network.Connection;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Feature("bugfix.network.connecting")
@Mixin(Connection.class)
abstract class ConnectionMixin {
	// Netty reports the connection as done right before channelActive sets the channel, so wait for that to finish too
	@ModifyExpressionValue(method = {"connect", "connectLocal"}, at = @At(value = "INVOKE", target = "Lio/netty/channel/ChannelFuture;syncUninterruptibly()Lio/netty/channel/ChannelFuture;"))
	private static ChannelFuture sarcio$waitForChannel(ChannelFuture connected) {
		// async pings run on Netty's threads, which must not wait
		if (AsyncServerPinger.CURRENT.get() == null) {
			connected.channel().eventLoop().submit(() -> {}).syncUninterruptibly();
		}
		return connected;
	}
}
