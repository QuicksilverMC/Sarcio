package dev.rdh.sarcio.mixin.bugfix;

import com.google.common.util.concurrent.Uninterruptibles;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import dev.rdh.sarcio.Feature;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.integrated.IntegratedServer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;

@Feature("bugfix.singleplayer_quit")
@Mixin(IntegratedServer.class)
abstract class IntegratedServerMixin {
	// a server that's already stopping because the player left never runs the task
	@WrapOperation(method = "stop", at = @At(value = "INVOKE", target = "Lcom/google/common/util/concurrent/Futures;getUnchecked(Ljava/util/concurrent/Future;)Ljava/lang/Object;", remap = false))
	private Object sarcio$stopWaitingWithServer(Future<?> task, Operation<Object> original) {
		Thread thread = ((MinecraftServer) (Object) this).thread;
		while (!task.isDone() && thread.isAlive()) {
			Uninterruptibles.joinUninterruptibly(thread, 1, TimeUnit.MILLISECONDS);
		}
		return task.isDone() ? original.call(task) : null;
	}

	// the server saves after its last tick, and exiting the game or reopening the world would cut that short
	@Inject(method = "stop", at = @At("TAIL"))
	private void sarcio$waitForSave(CallbackInfo ci) {
		Thread thread = ((MinecraftServer) (Object) this).thread;
		if (Thread.currentThread() != thread) {
			Uninterruptibles.joinUninterruptibly(thread);
		}
	}
}
