package server.samurai.mixin;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.puffish.skillsmod.config.skill.SkillDefinitionConfig;
import org.spongepowered.asm.mixin.*;
import org.spongepowered.asm.mixin.injection.*;
/** Fill description arguments on the authoritative server, using the category's loaded rewards. */
@Pseudo
@Mixin(targets="net.puffish.skillsmod.server.network.packets.out.ShowCategoryOutPacket",remap=false)
public abstract class TreeDescriptionMixin {
 @Redirect(target=@Desc(value="write",args={RegistryFriendlyByteBuf.class,SkillDefinitionConfig.class}),
  at=@At(value="INVOKE",desc=@Desc(owner=SkillDefinitionConfig.class,value="description",ret=Component.class)))
 private Component samurai$description(SkillDefinitionConfig definition,RegistryFriendlyByteBuf buf,SkillDefinitionConfig ignored){
  return server.samurai.TreeDescriptions.render(definition,buf.registryAccess());
 }
}
