package server.samurai.mixin;

import net.puffish.skillsmod.client.config.skill.ClientSkillConnectionConfig;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

/** Only the renderer sees a plain line; directed progression data stays intact. */
@Pseudo
@Mixin(targets="net.puffish.skillsmod.client.gui.SkillsScreen", remap=false)
public abstract class TreeConnectionVisualMixin {
    @Redirect(
        method={"lambda$drawContentWithCategory$17", "lambda$drawContentWithCategory$20"},
        at=@At(value="INVOKE", target="Lnet/puffish/skillsmod/client/config/skill/ClientSkillConnectionConfig;bidirectional()Z"),
        require=2
    )
    private static boolean samurai$plainConnection(ClientSkillConnectionConfig connection) {
        return connection.bidirectional()
            || (connection.skillAId().startsWith("samurai_rpg:tree_")
                && connection.skillBId().startsWith("samurai_rpg:tree_"));
    }
}
