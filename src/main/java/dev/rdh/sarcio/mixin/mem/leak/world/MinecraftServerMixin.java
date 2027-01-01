package dev.rdh.sarcio.mixin.mem.leak.world;

import dev.rdh.sarcio.Feature;
import net.minecraft.client.Minecraft;
import net.minecraft.server.GameProfileCache;
import net.minecraft.server.MinecraftServer;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Mutable;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Feature("mem.leak.server_worlds")
@Mixin(MinecraftServer.class)
abstract class MinecraftServerMixin {
	@Unique private static MinecraftServer sarcio$placeholder;

	@Shadow private static MinecraftServer instance;
	@Shadow private boolean stopped;
	@Shadow @Final @Mutable private GameProfileCache gameProfileCache;

	// the client creates a server without worlds at startup, because vanilla looks up player heads through it
	@Inject(method = "<init>(Ljava/net/Proxy;Ljava/io/File;)V", at = @At("TAIL"))
	private void keepPlaceholder(CallbackInfo ci) {
		sarcio$placeholder = (MinecraftServer) (Object) this;
	}

	// the next world sets its own server on the client thread, so only replace this one from there;
	// the placeholder's own profile cache is outdated by now, and would overwrite the file without the newer players
	@Inject(method = "exit", at = @At("HEAD"))
	private void restorePlaceholder(CallbackInfo ci) {
		Minecraft.getInstance().executeTask(() -> {
			if (instance != (Object) this) return;

			// otherwise failed profile lookups would cache an offline UUID
			sarcio$placeholder.setOnlineMode(instance.isOnlineMode());
			this.gameProfileCache.server = sarcio$placeholder;
			((MinecraftServerMixin) (Object) sarcio$placeholder).gameProfileCache = this.gameProfileCache;
			instance = sarcio$placeholder;
		});
	}

	// leaving sets the server again, even if it already stopped on its own
	@Inject(method = "setInstance", at = @At("HEAD"), cancellable = true)
	private void ignoreStoppedServer(CallbackInfo ci) {
		if (this.stopped) ci.cancel();
	}
}
