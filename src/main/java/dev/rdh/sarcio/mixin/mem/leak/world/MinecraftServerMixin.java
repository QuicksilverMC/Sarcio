package dev.rdh.sarcio.mixin.mem.leak.world;

import dev.rdh.sarcio.Feature;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.network.ConnectionListener;
import net.minecraft.server.world.ServerWorld;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Feature("mem.leak.server_worlds")
@Mixin(MinecraftServer.class)
abstract class MinecraftServerMixin {
	@Shadow public ServerWorld[] worlds;

	@Shadow
	public abstract ConnectionListener getConnection();

	// the client keeps the stopped server around for profile lookups, so only its worlds can go;
	// connections that closed after the last tick still hold their player, and through it the world
	@Inject(method = "exit", at = @At("HEAD"))
	private void releaseWorlds(CallbackInfo ci) {
		this.worlds = null;
		this.getConnection().connections.clear();
	}
}
