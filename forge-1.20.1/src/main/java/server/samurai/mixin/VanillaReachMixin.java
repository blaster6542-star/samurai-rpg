package server.samurai.mixin;

import net.minecraft.world.entity.player.Player;
import net.minecraftforge.common.ForgeMod;
import net.minecraftforge.common.extensions.IForgePlayer;
import org.spongepowered.asm.mixin.Mixin;
import server.samurai.TreeCombat;

@Mixin(Player.class)
public abstract class VanillaReachMixin implements IForgePlayer {
    @Override
    public double getEntityReach() {
        Player player = (Player) (Object) this;
        // Preserve Forge's base reach without a default-interface super call in the mixin.
        double baseReach = player.getAttributeValue(ForgeMod.ENTITY_REACH.get());
        if (baseReach != 0 && player.isCreative()) {
            baseReach += 3;
        }
        return baseReach + TreeCombat.reach(player, player.getMainHandItem());
    }
}
