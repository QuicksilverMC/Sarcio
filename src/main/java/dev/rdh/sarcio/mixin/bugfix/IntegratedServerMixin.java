package dev.rdh.sarcio.mixin.bugfix;

import dev.rdh.sarcio.Feature;
import net.minecraft.client.Minecraft;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.integrated.IntegratedServer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.util.Queue;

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

		// a mod may leave the world from a client task, which holds this lock,
		// and the stopping server would wait for it to add a client task of its own
		Queue<?> clientTasks = Minecraft.getInstance().tasks;
		synchronized (clientTasks) {
			while (server.thread.isAlive()) {
				try {
					clientTasks.wait(1);
				} catch (InterruptedException ignored) {
					// the world still has to be saved
				}
			}
		}
		ci.cancel();
	}
}
