package dev.rdh.sarcio.mixin.bugfix.network;

import com.llamalad7.mixinextras.injector.v2.WrapWithCondition;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;
import dev.rdh.sarcio.Feature;
import io.netty.channel.Channel;
import net.minecraft.network.Connection;
import net.minecraft.text.Text;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Feature("bugfix.network.missing_channel")
@Mixin(Connection.class)
abstract class ConnectionMixin {
	@Unique private volatile Text sarcio$delayedDisconnect;

	@Shadow public abstract boolean isConnected();
	@Shadow public abstract void disconnect(Text reason);

	@WrapWithCondition(method = "tick", at = @At(value = "INVOKE", target = "Lio/netty/channel/Channel;flush()Lio/netty/channel/Channel;"))
	private boolean sarcio$dontFlushWithoutChannel(Channel channel) {
		return channel != null;
	}

	@WrapOperation(method = "disconnect", at = @At(value = "INVOKE", target = "Lio/netty/channel/Channel;isOpen()Z"))
	private boolean sarcio$delayDisconnect(Channel channel, Operation<Boolean> original, @Local(argsOnly = true) Text reason) {
		if (channel == null) {
			this.sarcio$delayedDisconnect = reason;
			return this.isConnected();
		}
		return original.call(channel);
	}

	@Inject(method = "channelActive", at = @At("TAIL"))
	private void sarcio$runDelayedDisconnect(CallbackInfo ci) {
		if (this.sarcio$delayedDisconnect != null) {
			this.disconnect(this.sarcio$delayedDisconnect);
		}
	}
}
