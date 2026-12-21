package server.samurai.mixin;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.puffish.skillsmod.config.skill.SkillDefinitionConfig;
import org.spongepowered.asm.mixin.*;
import org.spongepowered.asm.mixin.injection.*;
/** Fill description arguments on the authoritative server, using the category's loaded rewards. */
@Pseudo
@Mixin(targets="net.puffish.skillsmod.server.network.packets.out.ShowCategoryOutPacket",remap=false)
public abstract class TreeDescriptionMixin {
 @Redirect(method="write(Lnet/minecraft/network/FriendlyByteBuf;Lnet/puffish/skillsmod/config/skill/SkillDefinitionConfig;)V",
  at=@At(value="INVOKE",target="Lnet/puffish/skillsmod/config/skill/SkillDefinitionConfig;description()Lnet/minecraft/network/chat/Component;"))
 private Component samurai$description(SkillDefinitionConfig definition,FriendlyByteBuf buf,SkillDefinitionConfig ignored){
  var current=net.minecraftforge.server.ServerLifecycleHooks.getCurrentServer();
  return current==null?definition.description():server.samurai.TreeDescriptions.render(definition,current.registryAccess());
 }
}
