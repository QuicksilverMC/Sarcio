package dev.rdh.sarcio.mixin.mem.leak.world;

import dev.rdh.sarcio.Feature;
import net.minecraft.client.Minecraft;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.integrated.IntegratedServer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Feature("mem.leak.server_worlds")
@Mixin(MinecraftServer.class)
abstract class MinecraftServerMixin {
	@Shadow private static MinecraftServer instance;

	// vanilla looks up player heads through this server even in multiplayer, so it needs a placeholder like at startup;
	// the next world sets its own server on the client thread, so only replace this one from there
	@Inject(method = "exit", at = @At("HEAD"))
	private void releaseServer(CallbackInfo ci) {
		Minecraft minecraft = Minecraft.getInstance();
		minecraft.executeTask(() -> {
			if (instance == (Object) this) instance = new IntegratedServer(minecraft);
		});
	}
}
