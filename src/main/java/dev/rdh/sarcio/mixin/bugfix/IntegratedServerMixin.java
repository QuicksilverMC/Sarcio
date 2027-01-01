package dev.rdh.sarcio.mixin.bugfix;

import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import dev.rdh.sarcio.Feature;
import net.minecraft.client.Minecraft;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.integrated.IntegratedServer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.util.Queue;

@Feature("bugfix.singleplayer_quit")
@Mixin(IntegratedServer.class)
abstract class IntegratedServerMixin {
	@Unique private volatile boolean sarcio$stopRequested;

	// the server may already be stopping because the player left, and then it saves but never runs more tasks,
	// so wait for its thread instead
	@Inject(method = "stop", at = @At("HEAD"), cancellable = true)
	private void sarcio$stopOnServerThread(CallbackInfo ci) {
		MinecraftServer server = (MinecraftServer) (Object) this;
		if (server.isOnSameThread()) return;

		this.sarcio$stopRequested = true;

		// a mod may leave the world from a client task, which holds this lock,
		// and the server can need it too before it stops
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

	@WrapMethod(method = "tick")
	private void sarcio$stopIfRequested(Operation<Void> original) {
		// a tick that was already running may have missed tasks from before the request
		boolean stop = this.sarcio$stopRequested;
		original.call();
		if (stop) {
			((MinecraftServer) (Object) this).stop();
		}
	}
}
