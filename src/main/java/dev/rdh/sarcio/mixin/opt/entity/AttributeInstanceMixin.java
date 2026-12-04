package dev.rdh.sarcio.mixin.opt.entity;

import dev.rdh.sarcio.Feature;
import it.unimi.dsi.fastutil.ints.Int2ObjectArrayMap;
import java.util.Map;
import java.util.Set;
import net.minecraft.entity.living.attribute.AttributeModifier;
import net.minecraft.entity.living.attribute.ModifiableEntityAttributeInstance;

import org.objectweb.asm.Opcodes;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Mutable;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

@Feature("opt.attribute_operation_map")
@Mixin(ModifiableEntityAttributeInstance.class)
abstract class AttributeInstanceMixin {
	@Shadow @Final @Mutable private Map<Integer, Set<AttributeModifier>> modifiersByOperation;

	// an array map iterates the same as the hashmap did
	@Redirect(method = "<init>", at = @At(value = "FIELD", target = "Lnet/minecraft/entity/living/attribute/ModifiableEntityAttributeInstance;modifiersByOperation:Ljava/util/Map;", opcode = Opcodes.PUTFIELD))
	private void sarcio$operationMap(ModifiableEntityAttributeInstance self, Map<Integer, Set<AttributeModifier>> map) {
		this.modifiersByOperation = new Int2ObjectArrayMap<>(3);
	}
}
