package dev.rdh.sarcio.mixin.opt.world;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import dev.rdh.sarcio.Feature;
import java.util.Set;
import net.minecraft.block.state.BlockState;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.MathHelper;
import net.minecraft.world.World;
import net.minecraft.world.explosion.Explosion;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

@Feature("opt.explosion_rays")
@Mixin(Explosion.class)
abstract class ExplosionMixin {
	@Unique private BlockPos sarcio$pos;
	@Unique private BlockPos sarcio$statePos;
	@Unique private BlockState sarcio$state;
	@Unique private BlockPos sarcio$added;

	@Redirect(method = "damageEntities", at = @At(value = "NEW", target = "(DDD)Lnet/minecraft/util/math/BlockPos;"))
	private BlockPos sarcio$samePos(double x, double y, double z) {
		int bx = MathHelper.floor(x);
		int by = MathHelper.floor(y);
		int bz = MathHelper.floor(z);
		BlockPos pos = this.sarcio$pos;
		if (pos == null || pos.getX() != bx || pos.getY() != by || pos.getZ() != bz) {
			pos = this.sarcio$pos = new BlockPos(bx, by, bz);
		}

		return pos;
	}

	@WrapOperation(method = "damageEntities", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/World;getBlockState(Lnet/minecraft/util/math/BlockPos;)Lnet/minecraft/block/state/BlockState;"))
	private BlockState sarcio$sameState(World world, BlockPos pos, Operation<BlockState> original) {
		if (pos != this.sarcio$statePos) {
			this.sarcio$state = original.call(world, pos);
			this.sarcio$statePos = pos;
		}

		return this.sarcio$state;
	}

	@WrapOperation(method = "damageEntities", at = @At(value = "INVOKE", target = "Ljava/util/Set;add(Ljava/lang/Object;)Z"))
	private boolean sarcio$addOnce(Set<Object> set, Object pos, Operation<Boolean> original) {
		if (pos == this.sarcio$added) {
			return false;
		}

		this.sarcio$added = (BlockPos) pos;
		return original.call(set, pos);
	}
}
