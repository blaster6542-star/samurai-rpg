package server.samurai.mixin;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.ItemAttributeModifiers;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import server.samurai.ArmorData;
import server.samurai.KatanaVariants;
import server.samurai.SamuraiArmor;
import server.samurai.WeaponData;

@Mixin(ItemStack.class)
abstract class SamuraiItemStackMixin {
    @ModifyExpressionValue(method = {
            "forEachModifier(Lnet/minecraft/world/entity/EquipmentSlot;Ljava/util/function/BiConsumer;)V",
            "forEachModifier(Lnet/minecraft/world/entity/EquipmentSlotGroup;Ljava/util/function/BiConsumer;)V"
    }, at = @At(value = "INVOKE",
            target = "Lnet/minecraft/world/item/ItemStack;getOrDefault(Lnet/minecraft/core/component/DataComponentType;Ljava/lang/Object;)Ljava/lang/Object;"),
            require = 2)
    private Object samurai$attributes(Object value) {
        var stack = (ItemStack) (Object) this;
        var original = (ItemAttributeModifiers) value;
        if (stack.getItem() instanceof SamuraiArmor.Piece piece) {
            return ArmorData.attributesForStack(piece, original);
        }
        if (stack.getItem() instanceof KatanaVariants.MaterialKatana katana) {
            for (var entry : WeaponData.attributes(katana.key).modifiers()) {
                original = original.withModifierAdded(entry.attribute(), entry.modifier(), entry.slot());
            }
        }
        return original;
    }

    @ModifyReturnValue(method = "getMaxDamage", at = @At("RETURN"))
    private int samurai$durability(int durability) {
        var stack = (ItemStack) (Object) this;
        if (stack.getItem() instanceof SamuraiArmor.Piece piece) {
            return piece.getType().getDurability(ArmorData.stats(piece.key).durability());
        }
        if (stack.getItem() instanceof KatanaVariants.MaterialKatana katana) {
            return WeaponData.stats(katana.key).durability();
        }
        return durability;
    }
}
