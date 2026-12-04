package dev.rdh.sarcio.mixin.mem.alloc.entity;

import dev.rdh.sarcio.Feature;
import net.minecraft.entity.ai.pathing.BinaryHeap;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.Constant;
import org.spongepowered.asm.mixin.injection.ModifyConstant;

@Feature("mem.alloc.small_path_heap")
@Mixin(BinaryHeap.class)
abstract class BinaryHeapMixin {
	@ModifyConstant(method = "<init>", constant = @Constant(intValue = 1024))
	private int sarcio$smallHeap(int size) {
		return 16;
	}
}
