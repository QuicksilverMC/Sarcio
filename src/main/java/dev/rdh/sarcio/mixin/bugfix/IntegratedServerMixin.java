package dev.rdh.sarcio.mixin.bugfix;

import com.google.common.util.concurrent.Uninterruptibles;
import dev.rdh.sarcio.Feature;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.integrated.IntegratedServer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Feature("bugfix.singleplayer_quit")
@Mixin(IntegratedServer.class)
abstract class IntegratedServerMixin {
	// the server may already be stopping because the player left, and then it saves but never runs the task,
	// so wait for its thread instead
	@Inject(method = "stop", at = @At("HEAD"), cancellable = true)
	private void sarcio$stopOnServerThread(CallbackInfo ci) {
		MinecraftServer server = (MinecraftServer) (Object) this;
		if (server.isOnSameThread()) return;

		if (!server.hasStopped()) {
			server.executeTask(() -> {
				try {
					server.stop();
				} finally {
					server.running = false;
				}
			});
		}
		Uninterruptibles.joinUninterruptibly(server.thread);
		ci.cancel();
	}
}
